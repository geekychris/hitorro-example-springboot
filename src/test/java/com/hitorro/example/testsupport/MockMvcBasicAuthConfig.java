package com.hitorro.example.testsupport;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/**
 * Test-only (lives in src/test, so it is never packaged): the API requires HTTP basic auth
 * (HITORRO-22), so every MockMvc built by @AutoConfigureMockMvc sends these test credentials.
 * The credentials are also what spring.security.user.* is set to in src/test/resources.
 */
@Configuration
public class MockMvcBasicAuthConfig {

    public static final String USER = "test-user";
    public static final String PASSWORD = "test-password";

    public static String basicHeader() {
        return "Basic " + Base64.getEncoder()
                .encodeToString((USER + ":" + PASSWORD).getBytes(StandardCharsets.UTF_8));
    }

    @Bean
    MockMvcBuilderCustomizer basicAuthCustomizer() {
        return builder -> builder
                .defaultRequest(MockMvcRequestBuilders.get("/").header("Authorization", basicHeader()));
    }
}
