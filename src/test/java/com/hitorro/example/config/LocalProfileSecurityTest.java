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

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** The "local" profile turns the developer tools on, bound to loopback and still behind basic auth. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles({"test", "local"})
class LocalProfileSecurityTest {

    private static final String PASSWORD = UUID.randomUUID().toString();

    @org.junit.jupiter.api.io.TempDir static java.nio.file.Path TMP;

    @DynamicPropertySource
    static void credentials(DynamicPropertyRegistry r) {
        r.add("spring.security.user.name", () -> "localtest");
        r.add("spring.security.user.password", () -> PASSWORD);
        // The local profile's DmsLocalBootstrap writes a token and a file store; keep them out of the home directory.
        r.add("hitorro.dms.api.bootstrap.token-file", () -> TMP.resolve("dms-local-token").toString());
        r.add("hitorro.dms.api.bootstrap.store-root", () -> TMP.resolve("files").toString());
    }

    @LocalServerPort int port;
    @Autowired ApplicationContext ctx;

    private int status(String path, boolean auth) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path));
        if (auth) {
            b.header("Authorization", "Basic " + Base64.getEncoder()
                    .encodeToString(("localtest:" + PASSWORD).getBytes(StandardCharsets.UTF_8)));
        }
        return HttpClient.newHttpClient().send(b.GET().build(), HttpResponse.BodyHandlers.discarding()).statusCode();
    }

    @Test
    void serverIsBoundToLoopback() {
        assertThat(ctx.getEnvironment().getProperty("server.address")).isEqualTo("127.0.0.1");
    }

    @Test
    void localToolsAndH2ConsoleExistButStillNeedCredentials() throws Exception {
        assertThat(ctx.getBeansOfType(com.hitorro.example.controller.DMSCrawlerController.class)).hasSize(1);
        assertThat(ctx.getBeansOfType(com.hitorro.example.controller.FileSystemExampleController.class)).hasSize(1);
        assertThat(ctx.getBeansOfType(com.hitorro.example.controller.GitToolsController.class)).hasSize(1);
        assertThat(status("/h2-console/", false)).isEqualTo(401);
        assertThat(status("/h2-console/", true)).isNotIn(401, 404);
    }

    @Test
    void actuatorMetricsNeedCredentials() throws Exception {
        assertThat(status("/actuator/metrics", false)).isEqualTo(401);
        assertThat(status("/actuator/metrics", true)).isEqualTo(200);
    }
}
