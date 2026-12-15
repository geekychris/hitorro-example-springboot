package com.hitorro.example.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.Filter;
import java.util.Properties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

/** HITORRO-22: insecure defaults (H2 console, telnet/SSH CLI, permitAll) must be refused. */
@ExtendWith(SpringExtension.class)
@WebAppConfiguration
@ContextConfiguration(classes = InsecureDefaultsTest.Cfg.class)
class InsecureDefaultsTest {

    @Configuration
    @EnableWebMvc
    @Import(AppSecurityConfig.class)
    static class Cfg {}

    @Autowired WebApplicationContext ctx;

    private static Properties defaults() {
        YamlPropertiesFactoryBean y = new YamlPropertiesFactoryBean();
        y.setResources(new ClassPathResource("application.yml"));
        return y.getObject();
    }

    @Test
    void defaultProfileDoesNotEnableH2Console() {
        assertThat(defaults().getProperty("spring.h2.console.enabled", "false")).isEqualTo("false");
    }

    @Test
    void defaultProfileDoesNotStartTelnetOrSshCli() {
        assertThat(defaults().getProperty("hitorro.cli.native-enabled", "false")).isEqualTo("false");
    }

    @Test
    void unauthenticatedApiAndActuatorRequestsAreRefused() throws Exception {
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(ctx)
                .addFilters(ctx.getBean("springSecurityFilterChain", Filter.class)).build();
        mvc.perform(get("/api/documents")).andExpect(status().isUnauthorized());
        mvc.perform(get("/actuator/env")).andExpect(status().isUnauthorized());
        mvc.perform(get("/h2-console/")).andExpect(status().isUnauthorized());
    }
}
