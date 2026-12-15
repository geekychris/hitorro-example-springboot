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
class UnitTimeControllerTest {
    @Autowired MockMvc mvc;

    @Test
    void categoriesAreListed() throws Exception {
        mvc.perform(get("/api/unittime/categories").with(user("t"))).andExpect(status().isOk())
                .andExpect(jsonPath("$", not(empty())));
    }

    @Test
    void statusReportsTheJvm() throws Exception {
        mvc.perform(get("/api/unittime/status").with(user("t"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.jvmVersion", notNullValue()));
    }

    @Test
    void aBenchmarkRunReturnsRowsForTheFirstCategory() throws Exception {
        String categories = mvc.perform(get("/api/unittime/categories").with(user("t")))
                .andReturn().getResponse().getContentAsString();
        String first = categories.replaceAll("^\\[\"", "").replaceAll("\".*", "");
        mvc.perform(get("/api/unittime/run").param("filter", first).param("ghz", "3").with(user("t")))
                .andExpect(status().isOk()).andExpect(jsonPath("$", instanceOf(java.util.List.class)));
    }

    @Test
    void aNonNumericClockSpeedIsA4xxNotA500() throws Exception {
        mvc.perform(get("/api/unittime/run").param("ghz", "fast").with(user("t"))).andExpect(status().is4xxClientError());
    }

}
