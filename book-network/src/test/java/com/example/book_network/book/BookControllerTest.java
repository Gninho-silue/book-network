package com.example.book_network.book;

import com.example.book_network.common.PageResponse;
import com.example.book_network.exception.OperationNotPermittedException;
import com.example.book_network.security.AttemptLimiter;
import com.example.book_network.security.JwtService;
import com.example.book_network.security.RestAuthenticationEntryPoint;
import com.example.book_network.security.SecurityConfig;
import com.example.book_network.config.BeansConfig;
import io.jsonwebtoken.ExpiredJwtException;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static com.example.book_network.TestUsers.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(BookController.class)
@Import({SecurityConfig.class, BeansConfig.class, RestAuthenticationEntryPoint.class, AttemptLimiter.class})
@ActiveProfiles("test")
@ExtendWith(OutputCaptureExtension.class)
class BookControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private BookService service;
    @MockitoBean
    private JwtService jwtService;
    @MockitoBean
    private UserDetailsService userDetailsService;

    @Test
    void returnsABook() throws Exception {
        when(service.findById(eq(1), any())).thenReturn(BookResponse.builder().id(1).title("Dune").owner("Ada Reader").build());

        mockMvc.perform(get("/books/1").with(user(user(7, "Ada"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Dune"))
                .andExpect(jsonPath("$.owner").value("Ada Reader"));
    }

    @Test
    void usesDefaultPaging() throws Exception {
        when(service.findAllBooks(eq(""), eq(0), eq(10), any()))
                .thenReturn(new PageResponse<>(List.of(), 0, 10, 0, 0, true, true));

        mockMvc.perform(get("/books").with(user(user(7, "Ada"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPages").value(0));
    }

    @Test
    void unknownBookReturns404() throws Exception {
        when(service.findById(eq(99), any())).thenThrow(new EntityNotFoundException("No book found with the ID: 99"));

        mockMvc.perform(get("/books/99").with(user(user(7, "Ada"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("No book found with the ID: 99"));
    }

    @Test
    void anonymousRequestReturns401() throws Exception {
        mockMvc.perform(get("/books")).andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }

    @Test
    void expiredTokenReturns401() throws Exception {
        when(jwtService.extractUsername("expired")).thenThrow(new ExpiredJwtException(null, null, "expired"));

        mockMvc.perform(get("/books").header("Authorization", "Bearer expired"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }

    @Test
    void invalidBookReturns400WithFieldCodes() throws Exception {
        mockMvc.perform(post("/books").with(user(user(7, "Ada")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"\",\"authorName\":\"\",\"isbn\":\"1\",\"synopsis\":\"s\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors", containsInAnyOrder("100", "101")));
        verifyNoInteractions(service);
    }

    @Test
    void forbiddenOperationReturns400WithItsReason() throws Exception {
        when(service.borrowBook(eq(1), any()))
                .thenThrow(new OperationNotPermittedException("You cannot borrow your own Book."));

        mockMvc.perform(post("/books/borrow/1").with(user(user(7, "Ada"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("You cannot borrow your own Book."));
    }

    @Test
    void unexpectedErrorIsLoggedButNotSentToTheClient(CapturedOutput output) throws Exception {
        when(service.findById(eq(1), any())).thenThrow(new IllegalStateException("jdbc:postgresql://db secret detail"));

        mockMvc.perform(get("/books/1").with(user(user(7, "Ada"))))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.businessErrorMessage").value("Internal error, please contact the admin"))
                .andExpect(jsonPath("$.error").doesNotExist());
        assertThat(output).contains("secret detail");
    }

    @Test
    void uploadsACover() throws Exception {
        var file = new MockMultipartFile("file", "cover.png", "image/png", new byte[]{1});

        mockMvc.perform(multipart("/books/cover/1").file(file).with(user(user(7, "Ada"))))
                .andExpect(status().isAccepted());
        verify(service).uploadBookCoverPicture(any(), any(), eq(1));
    }
}
