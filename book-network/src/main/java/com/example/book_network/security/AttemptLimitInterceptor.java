package com.example.book_network.security;

import com.example.book_network.exception.TooManyAttemptsException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/** Limits, per client address, how often a password or an activation code can be guessed. */
@Component
@RequiredArgsConstructor
public class AttemptLimitInterceptor implements HandlerInterceptor {

    private static final String ACQUIRED = AttemptLimitInterceptor.class.getName();

    private final AttemptLimiter limiter;

    @Override
    public boolean preHandle(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull Object handler
    ) {
        String key = request.getRequestURI() + " " + request.getRemoteAddr();
        if (!limiter.tryAcquire(key)) {
            throw new TooManyAttemptsException("Too many failed attempts. Try again in 15 minutes.");
        }
        request.setAttribute(ACQUIRED, key);
        return true;
    }

    @Override
    public void afterCompletion(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull Object handler,
            Exception ex
    ) {
        boolean failed = response.getStatus() == HttpServletResponse.SC_BAD_REQUEST
                || response.getStatus() == HttpServletResponse.SC_UNAUTHORIZED;
        if (!failed && request.getAttribute(ACQUIRED) instanceof String key) {
            limiter.release(key);
        }
    }
}
