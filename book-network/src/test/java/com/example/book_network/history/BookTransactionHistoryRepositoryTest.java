package com.example.book_network.history;

import com.example.book_network.book.Book;
import com.example.book_network.config.JpaConfig;
import com.example.book_network.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.AuditorAware;
import org.springframework.test.context.ActiveProfiles;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import(JpaConfig.class)
@ActiveProfiles("test")
class BookTransactionHistoryRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;
    @Autowired
    private BookTransactionHistoryRepository repository;

    private User owner;
    private User reader;
    private Book book;

    @BeforeEach
    void setUp() {
        owner = entityManager.persist(User.builder().firstname("Olga").email("olga@example.com").build());
        reader = entityManager.persist(User.builder().firstname("Rami").email("rami@example.com").build());
        book = entityManager.persist(Book.builder().title("Dune").owner(owner).shareable(true).build());
    }

    @Test
    void findsTheLoanTheBorrowerCanReturn() {
        BookTransactionHistory loan = loan(false);

        assertThat(repository.findByBookIdAndUserId(book.getId(), reader.getId())).contains(loan);
        assertThat(repository.findByBookIdAndUserId(book.getId(), owner.getId())).isEmpty();
    }

    @Test
    void findsTheReturnTheOwnerCanApprove() {
        BookTransactionHistory loan = loan(true);

        assertThat(repository.findByBookIdAndOwnerId(book.getId(), owner.getId())).contains(loan);
        assertThat(repository.findByBookIdAndOwnerId(book.getId(), reader.getId())).isEmpty();
    }

    private BookTransactionHistory loan(boolean returned) {
        return entityManager.persistAndFlush(
                BookTransactionHistory.builder().book(book).user(reader).returned(returned).build());
    }

    @TestConfiguration
    static class Auditor {
        @Bean
        AuditorAware<Integer> auditorAware() {
            return () -> Optional.of(1);
        }
    }
}
