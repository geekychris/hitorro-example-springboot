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
class NlpControllerTest {
    @Autowired MockMvc mvc;

    @Test
    void statusIsReachable() throws Exception {
        mvc.perform(get("/api/nlp/status").with(user("t"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.tags", hasSize(3)));
    }

    @Test
    void enrichReturnsTheEnrichedDocument() throws Exception {
        String doc = "{\"type\":\"demo_document\",\"id\":{\"domain\":\"t\",\"did\":\"n1\"},"
                + "\"title\":{\"mls\":[{\"lang\":\"en\",\"text\":\"Acme Corporation opened an office in London.\"}]}}";
        mvc.perform(post("/api/nlp/enrich").with(user("t")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"json\":" + com.hitorro.util.json.JsonMappers.json().writeValueAsString(doc)
                        + ",\"tags\":\"basic,segmented,ner\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.original.type").value("demo_document"))
                // Tokens/entities/POS appear only when HT_BIN carries the NLP data (a full hitorro-all runtime);
                // the slim test HT_BIN has none, so this pins the response contract, not the NLP output.
                .andExpect(jsonPath("$.typeName").value("document"))
                .andExpect(jsonPath("$.tags", hasSize(3)))
                .andExpect(jsonPath("$.enriched", notNullValue()))
                .andExpect(jsonPath("$.error").doesNotExist());
    }

    @Test
    void enrichWithoutADocumentIsBadRequest() throws Exception {
        mvc.perform(post("/api/nlp/enrich").with(user("t")).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

}
