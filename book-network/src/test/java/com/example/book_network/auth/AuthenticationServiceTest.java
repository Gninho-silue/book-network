package com.example.book_network.auth;

import com.example.book_network.exception.OperationNotPermittedException;
import com.example.book_network.user.Token;
import com.example.book_network.user.TokenRepository;
import com.example.book_network.user.User;
import com.example.book_network.user.UserRepository;
import com.example.book_network.email.EmailService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class AuthenticationServiceTest {

    @Autowired
    private AuthenticationService service;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private TokenRepository tokenRepository;
    @MockitoBean
    private EmailService emailService;

    @AfterEach
    void cleanUp() {
        tokenRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void explainsThatTheEmailIsAlreadyUsed() {
        saveUser();
        var request = RegistrationRequest.builder()
                .firstName("Ada").lastName("R").email("ada@example.com").password("password1").build();

        assertThatThrownBy(() -> service.register(request))
                .isInstanceOf(OperationNotPermittedException.class)
                .hasMessage("User with this email already exists.");
    }

    @Test
    void explainsThatTheActivationCodeIsUnknown() {
        assertThatThrownBy(() -> service.activateAccount("000000"))
                .isInstanceOf(OperationNotPermittedException.class);
    }

    @Test
    void expiredCodeIsReplacedByANewOneThatIsKept() {
        tokenRepository.save(Token.builder().token("111111").user(saveUser())
                .createAt(LocalDateTime.now().minusHours(1)).expiredAt(LocalDateTime.now().minusMinutes(45)).build());

        assertThatThrownBy(() -> service.activateAccount("111111"))
                .isInstanceOf(OperationNotPermittedException.class);
        assertThat(tokenRepository.count()).isEqualTo(2);
    }

    @Test
    void aCodeWorksOnlyOnce() {
        tokenRepository.save(Token.builder().token("222222").user(saveUser())
                .createAt(LocalDateTime.now()).expiredAt(LocalDateTime.now().plusMinutes(15)).build());

        assertThatCode(() -> service.activateAccount("222222")).doesNotThrowAnyException();
        assertThatThrownBy(() -> service.activateAccount("222222"))
                .isInstanceOf(OperationNotPermittedException.class);
    }

    private User saveUser() {
        return userRepository.save(User.builder().firstname("Ada").lastname("R").email("ada@example.com")
                .password("x").roles(List.of()).build());
    }
}
