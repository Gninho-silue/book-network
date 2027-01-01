package com.example.book_network.auth;

import com.example.book_network.config.BeansConfig;
import com.example.book_network.security.AttemptLimiter;
import com.example.book_network.security.JwtService;
import com.example.book_network.security.RestAuthenticationEntryPoint;
import com.example.book_network.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasItem;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** These routes are public: no request here carries a user or a token. */
@WebMvcTest(AuthenticationController.class)
@Import({SecurityConfig.class, BeansConfig.class, RestAuthenticationEntryPoint.class, AttemptLimiter.class})
@ActiveProfiles("test")
class AuthenticationControllerTest {

    private static final String CREDENTIALS = "{\"email\":\"ada@example.com\",\"password\":\"password1\"}";

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private AuthenticationService service;
    @MockitoBean
    private JwtService jwtService;
    @MockitoBean
    private UserDetailsService userDetailsService;

    @Test
    void loginReturnsAToken() throws Exception {
        when(service.authenticate(any())).thenReturn(AuthenticationResponse.builder().token("jwt").build());

        mockMvc.perform(post("/auth/authenticate").contentType(MediaType.APPLICATION_JSON).content(CREDENTIALS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt"));
    }

    @Test
    void wrongPasswordReturns401() throws Exception {
        when(service.authenticate(any())).thenThrow(new BadCredentialsException("internal"));

        mockMvc.perform(post("/auth/authenticate").contentType(MediaType.APPLICATION_JSON).content(CREDENTIALS))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Login and / or password is incorrect"));
    }

    @Test
    void registrationWithShortPasswordReturns400() throws Exception {
        mockMvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Ada\",\"lastName\":\"R\",\"email\":\"ada@example.com\",\"password\":\"abc\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors",
                        hasItem("Password should be at least 8 characters long")));
        verifyNoInteractions(service);
    }

    @Test
    void activatesAnAccount() throws Exception {
        mockMvc.perform(get("/auth/activate-account").param("token", "123456")).andExpect(status().isOk());
        verify(service).activateAccount("123456");
    }
}
