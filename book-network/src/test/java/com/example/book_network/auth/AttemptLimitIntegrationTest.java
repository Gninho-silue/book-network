package com.example.book_network.auth;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AttemptLimitIntegrationTest {

    private static final int ALLOWED_FAILURES = 10;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void guessingActivationCodesIsBlockedForThatAddressOnly() throws Exception {
        for (int i = 0; i < ALLOWED_FAILURES; i++) {
            activate("10.0.0.1").andExpect(status().isBadRequest());
        }
        activate("10.0.0.1").andExpect(status().isTooManyRequests());
        activate("10.0.0.2").andExpect(status().isBadRequest());
    }

    @Test
    void guessingPasswordsIsBlocked() throws Exception {
        for (int i = 0; i < ALLOWED_FAILURES; i++) {
            login("10.0.0.3").andExpect(status().isUnauthorized());
        }
        login("10.0.0.3").andExpect(status().isTooManyRequests());
    }

    private ResultActions activate(String address) throws Exception {
        return mockMvc.perform(get("/auth/activate-account").param("token", "wrong").with(from(address)));
    }

    private ResultActions login(String address) throws Exception {
        return mockMvc.perform(post("/auth/authenticate").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"nobody@example.com\",\"password\":\"password1\"}").with(from(address)));
    }

    private static org.springframework.test.web.servlet.request.RequestPostProcessor from(String address) {
        return request -> {
            request.setRemoteAddr(address);
            return request;
        };
    }
}
