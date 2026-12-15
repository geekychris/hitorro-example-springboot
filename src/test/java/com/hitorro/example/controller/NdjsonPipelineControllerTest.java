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
class NdjsonPipelineControllerTest {
    @Autowired MockMvc mvc;

    @Test
    void datasetCountMatchesTheClasspathFixture() throws Exception {
        long lines;
        try (var in = getClass().getResourceAsStream("/data/demo-documents.ndjson")) {
            lines = new String(in.readAllBytes()).lines().filter(l -> !l.isBlank()).count();
        }
        mvc.perform(get("/api/jvs/pipeline/dataset/count").with(user("t"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value((int) lines));
        mvc.perform(get("/api/jvs/pipeline/dataset").with(user("t"))).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize((int) lines)));
    }

    @Test
    void iteratorAndStreamEnrichmentAgree() throws Exception {
        String body = "{\"tags\":\"basic\"}";
        String it = mvc.perform(post("/api/jvs/pipeline/enrich/iterator").with(user("t"))
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String st = mvc.perform(post("/api/jvs/pipeline/enrich/stream").with(user("t"))
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        var m = com.hitorro.util.json.JsonMappers.json();
        org.junit.jupiter.api.Assertions.assertFalse(m.readTree(it).has("error"), it);
        org.junit.jupiter.api.Assertions.assertFalse(m.readTree(st).has("error"), st);
        org.junit.jupiter.api.Assertions.assertEquals(m.readTree(it).path("documentCount"), m.readTree(st).path("documentCount"));
    }

}
