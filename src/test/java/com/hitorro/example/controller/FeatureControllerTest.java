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
class FeatureControllerTest {
    @Autowired MockMvc mvc;

    private static final String DOC = "{\"id\":42,\"title\":\"hello world\",\"body\":\"one two three four\"}";

    @Test
    void statusListsTheDeclaredFeatures() throws Exception {
        mvc.perform(get("/api/features/status").with(user("t"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.featureCount", greaterThan(0)))
                .andExpect(jsonPath("$.features", not(empty())));
    }

    @Test
    void extractIndexQueryAndClear() throws Exception {
        mvc.perform(post("/api/features/extract").with(user("t")).contentType(MediaType.APPLICATION_JSON).content(DOC))
                .andExpect(status().isOk()).andExpect(jsonPath("$.documentId").value(42))
                .andExpect(jsonPath("$.featureCount", greaterThan(0)));
        mvc.perform(get("/api/features/extracted").with(user("t"))).andExpect(status().isOk());
        mvc.perform(post("/api/features/index").with(user("t"))).andExpect(status().isOk());
        mvc.perform(post("/api/features/clear").with(user("t"))).andExpect(status().isOk());
        mvc.perform(post("/api/features/index").with(user("t"))).andExpect(status().isBadRequest());
    }

}
