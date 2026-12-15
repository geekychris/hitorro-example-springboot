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

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Plain file-system checks that the repository keeps the layout HITORRO-82 established. */
class DocLayoutTest {

    private static final Path ROOT = Path.of(".").toAbsolutePath().normalize();

    @Test
    void rootHoldsOnlyReadmeAndAgentsAsMarkdown() throws IOException {
        try (Stream<Path> s = Files.list(ROOT)) {
            List<String> md = s.map(p -> p.getFileName().toString()).filter(n -> n.endsWith(".md")).sorted().toList();
            assertThat(md).containsExactly("AGENTS.md", "README.md");
        }
        assertThat(ROOT.resolve("docs")).isDirectory();
        for (String page : new String[] {"architecture.md", "CONFIGURATION.md", "dms.md", "search.md", "kvstore.md",
                "embeddings.md", "docker.md", "troubleshooting.md", "jvs-playground.md"}) {
            assertThat(ROOT.resolve("docs").resolve(page)).as(page).isRegularFile();
        }
    }

    @Test
    void oneControllerAndOneServicePackage() {
        Path base = ROOT.resolve("src/main/java/com/hitorro/example");
        assertThat(base.resolve("controllers")).doesNotExist();
        assertThat(base.resolve("services")).doesNotExist();
        assertThat(Path.of(ROOT.toString(), "src/test/java/com/hitorro/example/controllers")).doesNotExist();
        assertThat(ROOT.resolve("pom-security-repro.xml")).doesNotExist();
    }

    @Test
    void noTrackedFileHardCodesAHomeDirectory() throws Exception {
        Process p = new ProcessBuilder("git", "grep", "-lI", "/" + "Users/", "--", ".",
                ":!src/test/java/com/hitorro/example/config/DocLayoutTest.java")
                .directory(ROOT.toFile()).redirectErrorStream(true).start();
        String out = new String(p.getInputStream().readAllBytes());
        p.waitFor();
        assertThat(out.trim()).as("files containing /Users/").isEmpty();
    }

    @Test
    void theCommittedUiBundleCallsEachPortedEndpointPrefix() throws IOException {
        Path assets = ROOT.resolve("src/main/resources/static/assets");
        String js;
        try (Stream<Path> s = Files.list(assets)) {
            Path bundle = s.filter(p -> p.toString().endsWith(".js")).findFirst().orElseThrow();
            js = Files.readString(bundle);
        }
        String index = Files.readString(ROOT.resolve("src/main/resources/static/index.html"));
        assertThat(index).contains("/assets/");
        for (String prefix : new String[] {"/nlp/enrich", "/retrieval/execute", "/features/extract",
                "/jvs/pipeline/enrich/iterator", "/unittime/run", "/wire/search"}) {
            assertThat(js).as(prefix).contains(prefix);
        }
    }
}
