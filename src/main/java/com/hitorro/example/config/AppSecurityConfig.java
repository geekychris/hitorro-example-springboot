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

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Default-deny security for everything except the DMS REST API.
 *
 * <ul>
 *   <li>{@code /api/v1/**} is secured by hitorro-dms-api's own filter chain (hdms_ API tokens, or OIDC
 *       JWTs when spring.security.oauth2.resourceserver.jwt.* is set). That chain is ordered ahead of this one
 *       and answers 401 without a token.</li>
 *   <li>This chain covers the example app (UI, /api/**, swagger): HTTP basic, user from
 *       {@code spring.security.user.*} (env APP_USER / APP_PASSWORD, see application.yml). If no password is
 *       configured Spring Boot generates one and logs it at startup.</li>
 *   <li>Only {@code /actuator/health} and the static UI shell are public. There is no
 *       catch-all {@code permitAll()}.</li>
 *   <li>The H2 console, telnet/SSH shell and filesystem-touching controllers exist only under the
 *       {@code local} profile (bound to 127.0.0.1); see application-local.yml.</li>
 * </ul>
 */
@Configuration
@EnableWebSecurity
public class AppSecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, Environment env) throws Exception {
        boolean local = env.acceptsProfiles(Profiles.of("local"));
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/actuator/health", "/actuator/health/**",
                        "/", "/index.html", "/assets/**", "/*.js", "/*.css", "/*.ico", "/favicon*").permitAll()
                .anyRequest().authenticated()
            )
            .httpBasic(Customizer.withDefaults());
        if (local) {
            // H2 console (local profile only) uses iframes and posts forms without CSRF tokens.
            http.csrf(csrf -> csrf.ignoringRequestMatchers("/h2-console/**", "/api/**"))
                .headers(h -> h.frameOptions(f -> f.sameOrigin()));
        } else {
            // Stateless basic-auth API: CSRF is not needed for /api/**; frames stay denied.
            http.csrf(csrf -> csrf.ignoringRequestMatchers("/api/**"));
        }
        return http.build();
    }
}
