package com.example.book_network.security;

import com.example.book_network.user.User;
import com.example.book_network.user.UserRepository;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.Date;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Runs the real filter chain, JWT service and database lookups. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class JwtAuthenticationTests {

    private static final String EMAIL = "reader@example.com";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private UserRepository userRepository;
    @Value("${application.security.jwt.secret-key}")
    private String secretKey;

    private User reader;

    @BeforeEach
    void createReader() {
        reader = userRepository.save(User.builder()
                .firstname("Ada").lastname("Reader").email(EMAIL).password("x").enable(true).roles(List.of()).build());
    }

    @AfterEach
    void deleteReader() {
        userRepository.deleteAll();
    }

    @Test
    void validTokenGivesAccess() throws Exception {
        mockMvc.perform(get("/books").header("Authorization", "Bearer " + jwtService.generateToken(reader)))
                .andExpect(status().isOk());
    }

    @Test
    void missingTokenReturns401() throws Exception {
        mockMvc.perform(get("/books")).andExpect(status().isUnauthorized());
    }

    @Test
    void expiredTokenReturns401() throws Exception {
        mockMvc.perform(get("/books").header("Authorization", "Bearer " + expiredToken()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Authentication is required or the token is invalid."));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "not-a-jwt", "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJhIn0.forged"})
    void malformedTokenReturns401(String token) throws Exception {
        mockMvc.perform(get("/books").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenOfDeletedUserReturns401() throws Exception {
        String token = jwtService.generateToken(reader);
        userRepository.deleteAll();

        mockMvc.perform(get("/books").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void authRoutesIgnoreAStaleToken() throws Exception {
        // 400 comes from bean validation: the request went past the filter and reached the controller
        mockMvc.perform(post("/api/v1/auth/authenticate").contextPath("/api/v1").servletPath("/auth/authenticate")
                        .header("Authorization", "Bearer " + expiredToken())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    private String expiredToken() {
        return Jwts.builder().subject(EMAIL)
                .expiration(Date.from(Instant.now().minusSeconds(60)))
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(secretKey)))
                .compact();
    }
}
