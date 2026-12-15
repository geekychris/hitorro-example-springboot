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
package com.hitorro.example.controller;

import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RetrievalControllerTest {
    @Autowired MockMvc mvc;

    @Test
    void createIndexLoadTheDemoDatasetQueryAndDelete() throws Exception {
        mvc.perform(post("/api/retrieval/indexes").with(user("t")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"rt_demo\",\"typeName\":\"demo_document\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true));
        mvc.perform(post("/api/retrieval/indexes/rt_demo/documents").with(user("t"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"source\":\"dataset\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.indexed", greaterThan(0)));
        mvc.perform(get("/api/retrieval/indexes").with(user("t"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("rt_demo")));
        mvc.perform(get("/api/retrieval/fields/rt_demo").with(user("t"))).andExpect(status().isOk());
        mvc.perform(post("/api/retrieval/execute").with(user("t")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"indexName\":\"rt_demo\",\"query\":{\"query\":\"*:*\"}}"))
                .andExpect(status().isOk());
        mvc.perform(delete("/api/retrieval/indexes/rt_demo").with(user("t"))).andExpect(status().isOk());
    }

    @Test
    void datasetLoadAcceptsOnlyKnownDatasetNamesNotPaths() throws Exception {
        mvc.perform(post("/api/retrieval/datasets/load").with(user("t")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"dataset\":\"/etc/passwd\"}"))
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void selfLoopWireTransportIsOffByDefault() throws Exception {
        mvc.perform(post("/api/retrieval/transport/toggle").with(user("t"))).andExpect(status().isConflict());
    }

}
