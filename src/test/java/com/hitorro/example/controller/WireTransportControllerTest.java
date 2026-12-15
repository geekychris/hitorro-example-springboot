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
class WireTransportControllerTest {
    @Autowired MockMvc mvc;

    @Test
    void contextLoadsWithoutAmbiguousMappingsAndHealthIsServed() throws Exception {
        mvc.perform(get("/api/wire/health").with(user("t"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"));
    }

    @Test
    void existingHealthAndSearchStillBelongToTheirOwnControllers() throws Exception {
        // the wire endpoints live under /api/wire, so the root paths are not claimed by them
        mvc.perform(get("/api/health").with(user("t"))).andExpect(status().isNotFound());
        mvc.perform(get("/api/search/stats").with(user("t"))).andExpect(status().isOk());
    }

    @Test
    void searchOfAnUnknownIndexAnswersJson() throws Exception {
        mvc.perform(get("/api/wire/search").param("index", "nope").param("q", "x").with(user("t")))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
    }

    @Test
    void unknownDocumentIs404() throws Exception {
        mvc.perform(get("/api/wire/documents/missing").with(user("t"))).andExpect(status().isNotFound());
    }

    @Test
    void streamingSearchIsNdjson() throws Exception {
        mvc.perform(post("/api/retrieval/indexes").with(user("t")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"wire_demo\"}")).andExpect(status().isOk());
        mvc.perform(post("/api/retrieval/indexes/wire_demo/documents").with(user("t"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"source\":\"dataset\"}")).andExpect(status().isOk());
        var res = mvc.perform(get("/api/wire/search/stream").param("index", "wire_demo").param("q", "*:*")
                .with(user("t"))).andExpect(request().asyncStarted()).andReturn();
        String out = mvc.perform(asyncDispatch(res)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        var m = com.hitorro.util.json.JsonMappers.json();
        for (String line : out.split("\\n")) {
            if (!line.isBlank()) m.readTree(line);
        }
        org.junit.jupiter.api.Assertions.assertTrue(out.startsWith("{\"_type\":\"meta\""), out);
    }

}
