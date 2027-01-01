package com.example.book_network.book;

import com.example.book_network.feedback.FeedbackRepository;
import com.example.book_network.history.BookTransactionHistoryRepository;
import com.example.book_network.user.User;
import com.example.book_network.user.UserRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Business rules checked from the HTTP request down to the database. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BookRulesIntegrationTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private BookRepository bookRepository;
    @Autowired
    private BookTransactionHistoryRepository historyRepository;
    @Autowired
    private FeedbackRepository feedbackRepository;

    private User owner;
    private User reader;
    private User otherReader;
    private int dune;

    @BeforeEach
    void setUp() throws Exception {
        owner = save("Olga");
        reader = save("Rami");
        otherReader = save("Zoe");
        dune = createBook("Dune", "Frank Herbert", "978-0441013593");
    }

    @AfterEach
    void cleanUp() {
        feedbackRepository.deleteAll();
        historyRepository.deleteAll();
        bookRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void aBookOnLoanCannotBeBorrowedByAnotherReader() throws Exception {
        as(reader, post("/books/borrow/" + dune)).andExpect(status().isOk());

        as(otherReader, post("/books/borrow/" + dune))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("The requested book is already borrowed."));
    }

    @Test
    void aBookIsAvailableAgainOnceItsReturnIsApproved() throws Exception {
        as(reader, post("/books/borrow/" + dune));
        as(otherReader, get("/books")).andExpect(jsonPath("$.content[0].available").value(false));

        as(reader, patch("/books/borrow/return/" + dune)).andExpect(status().isOk());
        as(owner, patch("/books/borrow/return/approve/" + dune)).andExpect(status().isOk());

        as(otherReader, get("/books")).andExpect(jsonPath("$.content[0].available").value(true));
        as(otherReader, post("/books/borrow/" + dune)).andExpect(status().isOk());
    }

    @Test
    void aLentBookCanBeReturnedAfterItsOwnerWithdrewIt() throws Exception {
        as(reader, post("/books/borrow/" + dune));
        as(owner, patch("/books/shareable/" + dune));
        as(owner, patch("/books/archived/" + dune));

        as(reader, patch("/books/borrow/return/" + dune)).andExpect(status().isOk());
        as(owner, patch("/books/borrow/return/approve/" + dune)).andExpect(status().isOk());
    }

    @Test
    void aPrivateBookIsHiddenFromOtherReaders() throws Exception {
        as(owner, patch("/books/shareable/" + dune));

        as(reader, get("/books/" + dune)).andExpect(status().isNotFound());
        as(reader, get("/feedbacks/book/" + dune)).andExpect(status().isNotFound());
        as(owner, get("/books/" + dune)).andExpect(status().isOk());
    }

    @Test
    void aBorrowerCanStillOpenABookThatBecamePrivate() throws Exception {
        as(reader, post("/books/borrow/" + dune));
        as(owner, patch("/books/shareable/" + dune));

        as(reader, get("/books/" + dune)).andExpect(status().isOk());
    }

    @Test
    void onlyAReaderWhoBorrowedTheBookCanReviewIt() throws Exception {
        review(reader)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("You can only review a book you have borrowed."));

        as(reader, post("/books/borrow/" + dune));

        review(reader).andExpect(status().isOk());
        review(otherReader).andExpect(status().isBadRequest());
        review(owner).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("You cannot give a feedback for your own Book."));
    }

    @Test
    void aSecondReviewReplacesTheFirst() throws Exception {
        as(reader, post("/books/borrow/" + dune));
        review(reader, 1);
        review(reader, 5).andExpect(status().isOk());

        as(reader, get("/feedbacks/book/" + dune))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].note").value(5.0))
                .andExpect(jsonPath("$.content[0].ownFeedback").value(true));
        as(reader, get("/books/" + dune)).andExpect(jsonPath("$.rate").value(5.0));
    }

    @Test
    void aBorrowerCanReviewABookItsOwnerWithdrew() throws Exception {
        as(reader, post("/books/borrow/" + dune));
        as(owner, patch("/books/archived/" + dune));

        review(reader).andExpect(status().isOk());
        review(otherReader).andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {"dune", "HERBERT", " 0441013593 "})
    void searchesTitleAuthorAndIsbn(String query) throws Exception {
        createBook("Kindred", "Octavia E. Butler", "978-0807083697");

        as(reader, get("/books").param("query", query))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Dune"));
    }

    @Test
    void searchTreatsWildcardsAsPlainText() throws Exception {
        as(reader, get("/books").param("query", "%")).andExpect(jsonPath("$.totalElements").value(0));
        as(reader, get("/books").param("query", "")).andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void aCoverIsServedAsACacheableFile() throws Exception {
        as(owner, multipart("/books/cover/" + dune).file(new MockMultipartFile("file", "c.png", "image/png", PNG)))
                .andExpect(status().isAccepted());
        String json = as(reader, get("/books/" + dune))
                .andExpect(jsonPath("$.cover").doesNotExist())
                .andExpect(jsonPath("$.coverPath", startsWith("covers/")))
                .andReturn().getResponse().getContentAsString();

        // <img> tags cannot send a token, so this request has none
        mockMvc.perform(get("/" + JsonPath.<String>read(json, "$.coverPath")))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(header().string("Cache-Control", containsString("max-age=")))
                .andExpect(content().bytes(PNG));
    }

    @Test
    void aFileThatIsNotAnImageIsRejectedWhateverItsNameSays() throws Exception {
        var fake = new MockMultipartFile("file", "cover.png", "image/png", "<script>alert(1)</script>".getBytes());

        as(owner, multipart("/books/cover/" + dune).file(fake)).andExpect(status().isBadRequest());
        as(owner, get("/books/" + dune)).andExpect(jsonPath("$.coverPath").doesNotExist());
    }

    private ResultActions review(User user) throws Exception {
        return review(user, 4);
    }

    private ResultActions review(User user, int note) throws Exception {
        return as(user, post("/feedbacks").contentType(MediaType.APPLICATION_JSON)
                .content("{\"note\":" + note + ",\"comment\":\"Great\",\"bookId\":" + dune + "}"));
    }

    private ResultActions as(User user, MockHttpServletRequestBuilder request) throws Exception {
        return mockMvc.perform(request.with(user(user)));
    }

    private int createBook(String title, String author, String isbn) throws Exception {
        String body = """
                {"title":"%s","authorName":"%s","isbn":"%s","synopsis":"s","shareable":true}""".formatted(title, author, isbn);
        return Integer.parseInt(as(owner, post("/books").contentType(MediaType.APPLICATION_JSON).content(body))
                .andReturn().getResponse().getContentAsString());
    }

    private User save(String name) {
        return userRepository.save(User.builder().firstname(name).lastname("R").email(name + "@example.com")
                .enable(true).roles(List.of()).build());
    }
}
