/*
 * Copyright (c) 2006-2025 Chris Collins
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package com.hitorro.example.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Security configuration to enable H2 Console in Spring Boot 3.x.
 * 
 * In Spring Boot 3.x, the H2 console is blocked by default due to:
 * - CSRF protection (H2 console uses frames and doesn't send CSRF tokens)
 * - Frame options (H2 console runs in an iframe)
 * 
 * This configuration creates a SecurityFilterChain that allows the H2 console
 * to function properly while maintaining security for the rest of the application.
 * 
 * Everything except health and static assets requires HTTP basic authentication. Set
 * spring.security.user.name/password (otherwise Spring Boot generates a password at startup).
 * The H2 console is disabled unless the "dev" profile is active.
 */
@Configuration
@EnableWebSecurity
public class H2ConsoleConfig {

    private static final Logger log = LoggerFactory.getLogger(H2ConsoleConfig.class);

    H2ConsoleConfig(@Value("${spring.security.user.password:}") String password) {
        if (password.isBlank()) {
            log.warn("No spring.security.user.password (SPRING_SECURITY_USER_PASSWORD) configured: "
                    + "Spring generates a random password at startup, so API/actuator clients "
                    + "(UI, scripts) get 401 until credentials are set.");
        }
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
            // Only health and the static UI are public; everything else (API, actuator,
            // H2 console, swagger) requires authentication.
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/actuator/health", "/actuator/health/**",
                        "/", "/index.html", "/assets/**", "/*.js", "/*.css").permitAll()
                .anyRequest().authenticated()
            )
            .httpBasic(Customizer.withDefaults())
            // CSRF is ignored for the (basic-auth, stateless) API and the H2 console only
            .csrf(csrf -> csrf
                .ignoringRequestMatchers("/h2-console/**", "/api/**")
            )
            // Allow frames for H2 console (it uses iframes)
            .headers(headers -> headers
                .frameOptions(frameOptions -> frameOptions.sameOrigin())
            )
            .build();
    }
}
