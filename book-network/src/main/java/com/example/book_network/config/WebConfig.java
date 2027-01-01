package com.example.book_network.config;

import com.example.book_network.security.AttemptLimitInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.time.Duration;

@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {

    private final AttemptLimitInterceptor attemptLimitInterceptor;

    @Value("${application.file.upload.photos-output-path}")
    private String uploadPath;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(attemptLimitInterceptor)
                .addPathPatterns("/auth/authenticate", "/auth/activate-account");
    }

    /** A new cover always gets a new name, so browsers can keep the old ones. */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String folder = Path.of(uploadPath).toAbsolutePath().normalize().toUri().toString();
        registry.addResourceHandler("/covers/**")
                .addResourceLocations(folder.endsWith("/") ? folder : folder + "/")
                .setCacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable());
    }
}
