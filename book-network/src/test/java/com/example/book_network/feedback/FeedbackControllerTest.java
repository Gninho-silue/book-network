package com.example.book_network.feedback;

import com.example.book_network.config.BeansConfig;
import com.example.book_network.security.AttemptLimiter;
import com.example.book_network.security.JwtService;
import com.example.book_network.security.RestAuthenticationEntryPoint;
import com.example.book_network.security.SecurityConfig;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static com.example.book_network.TestUsers.user;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(FeedbackController.class)
@Import({SecurityConfig.class, BeansConfig.class, RestAuthenticationEntryPoint.class, AttemptLimiter.class})
@ActiveProfiles("test")
class FeedbackControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private FeedbackService service;
    @MockitoBean
    private JwtService jwtService;
    @MockitoBean
    private UserDetailsService userDetailsService;

    @Test
    void savesAFeedback() throws Exception {
        when(service.save(any(), any())).thenReturn(5);

        mockMvc.perform(post("/feedbacks").with(user(user(7, "Ada")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"note\":4.5,\"comment\":\"Great\",\"bookId\":1}"))
                .andExpect(status().isOk())
                .andExpect(content().string("5"));
    }

    @Test
    void invalidFeedbackReturns400() throws Exception {
        mockMvc.perform(post("/feedbacks").with(user(user(7, "Ada")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"note\":6,\"comment\":\" \",\"bookId\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors", containsInAnyOrder("202", "203")));
    }

    @Test
    void unknownBookReturns404() throws Exception {
        when(service.save(any(), any())).thenThrow(new EntityNotFoundException("No book found with the ID: 99"));

        mockMvc.perform(post("/feedbacks").with(user(user(7, "Ada")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"note\":4,\"comment\":\"Great\",\"bookId\":99}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void anonymousRequestReturns401() throws Exception {
        mockMvc.perform(get("/feedbacks/book/1")).andExpect(status().isUnauthorized());
    }
}
