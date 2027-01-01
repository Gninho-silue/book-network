package com.example.book_network;

import com.example.book_network.book.Book;
import com.example.book_network.book.BookRepository;
import com.example.book_network.book.BookService;
import com.example.book_network.exception.OperationNotPermittedException;
import com.example.book_network.history.BookTransactionHistoryRepository;
import com.example.book_network.user.User;
import com.example.book_network.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Runs the Flyway migrations on a real PostgreSQL; Hibernate then checks that they match the entities.
 * Skipped where Docker is not available, such as inside the Docker image build.
 */
@SpringBootTest(properties = {"spring.flyway.enabled=true", "spring.jpa.hibernate.ddl-auto=validate"})
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
class PostgresIntegrationTest {

    private static final int READERS = 8;

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:15");

    @Autowired
    private UserRepository userRepository;
    @Autowired
    private BookRepository bookRepository;
    @Autowired
    private BookTransactionHistoryRepository historyRepository;
    @Autowired
    private BookService bookService;

    @Test
    void onlyOneOfManySimultaneousReadersGetsTheBook() throws Exception {
        User owner = saveUser("owner");
        Integer bookId = as(owner, () -> bookRepository.save(
                Book.builder().title("Dune").authorName("Frank Herbert").isbn("1").shareable(true).owner(owner).build()).getId());

        var start = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();
        try (var executor = Executors.newFixedThreadPool(READERS)) {
            for (int i = 0; i < READERS; i++) {
                User reader = saveUser("reader" + i);
                results.add(executor.submit(() -> {
                    start.await();
                    return as(reader, () -> borrow(bookId));
                }));
            }
            start.countDown();
        }

        int successes = 0;
        for (Future<Boolean> result : results) {
            successes += result.get() ? 1 : 0;
        }
        assertThat(successes).isEqualTo(1);
        assertThat(historyRepository.count()).isEqualTo(1);
    }

    @Test
    void searchIgnoresCaseOnAccentedLettersToo() throws Exception {
        User owner = saveUser("lender");
        User reader = saveUser("searcher");
        as(owner, () -> bookRepository.save(
                Book.builder().title("L'Étranger").authorName("Albert Camus").isbn("2").shareable(true).owner(owner).build()));

        var page = bookRepository.findAllDisplayableBooks(PageRequest.of(0, 10), reader.getId(), "étranger");

        assertThat(page.getContent()).extracting("title").containsExactly("L'Étranger");
    }

    private boolean borrow(Integer bookId) {
        try {
            bookService.borrowBook(bookId, SecurityContextHolder.getContext().getAuthentication());
            return true;
        } catch (OperationNotPermittedException e) {
            return false;
        }
    }

    private User saveUser(String name) {
        return userRepository.save(User.builder().firstname(name).lastname("R").email(name + "@example.com")
                .roles(List.of()).build());
    }

    private static Authentication authentication(User user) {
        return new TestingAuthenticationToken(user, null, List.of());
    }

    private static <T> T as(User user, Callable<T> action) throws Exception {
        SecurityContextHolder.getContext().setAuthentication(authentication(user));
        try {
            return action.call();
        } finally {
            SecurityContextHolder.clearContext();
        }
    }
}
