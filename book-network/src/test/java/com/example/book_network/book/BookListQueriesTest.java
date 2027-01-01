package com.example.book_network.book;

import com.example.book_network.feedback.Feedback;
import com.example.book_network.feedback.FeedbackRepository;
import com.example.book_network.history.BookTransactionHistory;
import com.example.book_network.history.BookTransactionHistoryRepository;
import com.example.book_network.role.Role;
import com.example.book_network.role.RoleRepository;
import com.example.book_network.user.User;
import com.example.book_network.user.UserRepository;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** A page of books must cost the same number of SQL queries whatever its length. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BookListQueriesTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private BookRepository bookRepository;
    @Autowired
    private FeedbackRepository feedbackRepository;
    @Autowired
    private BookTransactionHistoryRepository historyRepository;
    @Autowired
    private EntityManagerFactory entityManagerFactory;

    private Role role;
    private User connected;
    private Statistics statistics;

    @BeforeEach
    void setUp() {
        role = roleRepository.findByName("USER").orElseThrow();
        connected = saveUser("connected");
        authenticate(connected);
        statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
    }

    @AfterEach
    void cleanUp() {
        statistics.setStatisticsEnabled(false);
        SecurityContextHolder.clearContext();
        feedbackRepository.deleteAll();
        historyRepository.deleteAll();
        bookRepository.deleteAll();
        userRepository.deleteAll();
    }

    @ParameterizedTest
    @ValueSource(strings = {"/books", "/books/owner", "/books/borrowed", "/books/returned"})
    void moreBooksDoNotMeanMoreQueries(String url) throws Exception {
        addOneBookToEveryList(1);
        long forOneBook = countQueries(url, 1);
        for (int i = 2; i <= 5; i++) {
            addOneBookToEveryList(i);
        }

        assertThat(countQueries(url, 5)).isEqualTo(forOneBook);
    }

    @Test
    void theRatingIsTheAverageRoundedToOneDecimal() throws Exception {
        Book book = saveBook("Dune", saveUser("owner"));
        mockMvc.perform(get("/books").with(user(connected))).andExpect(jsonPath("$.content[0].rate").value(0.0));

        int reviewer = 0;
        for (int note : new int[]{4, 5, 4}) {
            authenticate(saveUser("reviewer" + reviewer++));
            review(book, note);
        }

        mockMvc.perform(get("/books").with(user(connected))).andExpect(jsonPath("$.content[0].rate").value(4.3));
        mockMvc.perform(get("/books/" + book.getId()).with(user(connected))).andExpect(jsonPath("$.rate").value(4.3));
    }

    /** One book of another owner, borrowed by the connected user, and one of theirs, lent to another reader. */
    private void addOneBookToEveryList(int i) {
        authenticate(connected);
        User other = saveUser("other" + i);
        Book borrowed = saveBook("Borrowed " + i, other);
        Book lent = saveBook("Lent " + i, connected);
        review(borrowed, 4);
        review(lent, 3);
        historyRepository.save(BookTransactionHistory.builder().book(borrowed).user(connected).build());
        historyRepository.save(BookTransactionHistory.builder().book(lent).user(other).returned(true).build());
    }

    /** Auditing needs a user to save entities, and MockMvc clears the context after each request. */
    private void authenticate(User user) {
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(user, null, List.of()));
    }

    private long countQueries(String url, int expectedBooks) throws Exception {
        statistics.clear();
        mockMvc.perform(get(url).with(user(connected)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(expectedBooks));
        return statistics.getPrepareStatementCount();
    }

    private Book saveBook(String title, User owner) {
        return bookRepository.save(Book.builder().title(title).authorName("A").isbn("1").shareable(true).owner(owner).build());
    }

    private void review(Book book, double note) {
        feedbackRepository.save(Feedback.builder().book(book).note(note).comment("c").build());
    }

    private User saveUser(String name) {
        return userRepository.save(User.builder().firstname(name).lastname("R").email(name + "@example.com")
                .enable(true).roles(List.of(role)).build());
    }
}
