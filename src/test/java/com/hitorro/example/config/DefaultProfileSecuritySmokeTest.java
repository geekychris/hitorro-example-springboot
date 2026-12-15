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

import static org.assertj.core.api.Assertions.assertThat;

import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * End to end proof of the default (non-local) security posture on a real servlet container:
 * the DMS API refuses anonymous callers, and the H2 console, telnet shell, crawler, filesystem and git
 * endpoints are unreachable. Uses only the "test" profile for the database; "local" is NOT active.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class DefaultProfileSecuritySmokeTest {

    private static final String USER = "smoke";
    private static final String PASSWORD = UUID.randomUUID().toString();

    @DynamicPropertySource
    static void credentials(DynamicPropertyRegistry r) {
        r.add("spring.security.user.name", () -> USER);
        r.add("spring.security.user.password", () -> PASSWORD);
    }

    @LocalServerPort int port;
    @Value("${hitorro.cli.telnet-port:5050}") int telnetPort;

    private final HttpClient http = HttpClient.newHttpClient();

    private int status(String path, String authorization) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path));
        if (authorization != null) {
            b.header("Authorization", authorization);
        }
        return http.send(b.GET().build(), HttpResponse.BodyHandlers.discarding()).statusCode();
    }

    private String body(String path) throws Exception {
        return http.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path)).GET().build(),
                HttpResponse.BodyHandlers.ofString()).body();
    }

    private static String basic() {
        return "Basic " + Base64.getEncoder().encodeToString((USER + ":" + PASSWORD).getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void dmsApiRefusesRequestsWithoutAValidToken() throws Exception {
        assertThat(status("/api/v1/documents", null)).isEqualTo(401);
        assertThat(status("/api/v1/documents", "Bearer hdms_notarealtoken")).isEqualTo(401);
        // the app's own basic credentials are not a DMS API credential
        assertThat(status("/api/v1/documents", basic())).isEqualTo(401);
    }

    @Test
    void h2ConsoleIsNotReachable() throws Exception {
        assertThat(status("/h2-console/", null)).isIn(401, 404);
        assertThat(status("/h2-console/", basic())).isEqualTo(404);
    }

    @Test
    void actuatorExposesOnlyHealthWithoutDetails() throws Exception {
        assertThat(status("/actuator/health", null)).isEqualTo(200);
        assertThat(body("/actuator/health")).doesNotContain("components").doesNotContain("details");
        for (String p : new String[] {"/actuator/env", "/actuator/metrics", "/actuator/hitorro", "/actuator/beans"}) {
            assertThat(status(p, null)).as(p).isIn(401, 404);
            assertThat(status(p, basic())).as(p + " (authenticated)").isEqualTo(404);
        }
    }

    @Test
    void filesystemTouchingEndpointsDoNotExist() throws Exception {
        for (String p : new String[] {"/api/dms/crawler/crawl", "/api/filesystem/list", "/api/gittools/scan"}) {
            assertThat(status(p, basic())).as(p).isEqualTo(404);
        }
    }

    @Test
    void otherApiPathsNeedCredentials() throws Exception {
        assertThat(status("/api/documents", null)).isEqualTo(401);
        assertThat(status("/api/search/stats", null)).isEqualTo(401);
        assertThat(status("/swagger-ui.html", null)).isEqualTo(401);
    }

    @Test
    void noTelnetShellListens() {
        boolean open;
        try (Socket s = new Socket("127.0.0.1", telnetPort)) {
            open = s.isConnected();
        } catch (Exception e) {
            open = false;
        }
        assertThat(open).as("telnet shell port " + telnetPort).isFalse();
    }
}
