package com.hitorro.example.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import jakarta.servlet.Filter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Properties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.FileSystemResource;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

/** HITORRO-22: effective defaults across every shipped yml, plus positive auth behaviour. */
@ExtendWith(SpringExtension.class)
@WebAppConfiguration
@ContextConfiguration(classes = SecurityDefaultsTest.Cfg.class)
class SecurityDefaultsTest {

    @Configuration
    @EnableWebMvc
    @Import(H2ConsoleConfig.class)
    static class Cfg {
        // Stands in for Spring Boot's spring.security.user.* auto-configuration.
        @Bean
        UserDetailsService users() {
            return new InMemoryUserDetailsManager(
                    User.withUsername("u").password("{noop}p").roles("USER").build());
        }
    }

    @Autowired WebApplicationContext ctx;

    private static Properties yml(String path) {
        YamlPropertiesFactoryBean y = new YamlPropertiesFactoryBean();
        y.setResources(new FileSystemResource(path));
        return y.getObject();
    }

    private MockMvc mvc() {
        return MockMvcBuilders.webAppContextSetup(ctx)
                .addFilters(ctx.getBean("springSecurityFilterChain", Filter.class)).build();
    }

    @Test
    void onlyDevProfileEnablesCliAndH2ConsoleAndItIsNotActivatedByDefault() {
        Properties base = yml("src/main/resources/application.yml");
        assertThat(base.getProperty("spring.profiles.active")).isNull();
        assertThat(base.getProperty("spring.profiles.include")).isNull();
        assertThat(base.getProperty("spring.h2.console.enabled")).isEqualTo("false");
        assertThat(base.getProperty("hitorro.cli.native-enabled")).isEqualTo("false");

        Properties dev = yml("src/main/resources/application-dev.yml");
        assertThat(dev.getProperty("spring.h2.console.enabled")).isEqualTo("true");
        assertThat(dev.getProperty("hitorro.cli.native-enabled")).isNotEqualTo("true");
        assertThat(dev.getProperty("server.address")).isEqualTo("127.0.0.1");

        for (String f : new String[] {"docker/application-docker.yml", "docker/application-docker-postgres.yml"}) {
            Properties p = yml(f);
            assertThat(p.getProperty("hitorro.cli.native-enabled")).as(f).contains(":false}");
            String h2 = p.getProperty("spring.h2.console.enabled");
            if (h2 != null) {
                assertThat(h2).as(f).contains(":false}");
            }
            assertThat(p.getProperty("spring.h2.console.settings.web-allow-others", "false")).as(f).isEqualTo("false");
        }
    }

    @Test
    void testAndServiceProfilesDoNotEnableCliOrH2Console() throws Exception {
        for (String f : new String[] {"src/test/resources/application-test.yml",
                "src/test/resources/application-services.yml",
                "src/test/resources/application-transformer-test.yml"}) {
            Properties p = yml(f);
            assertThat(p.getProperty("hitorro.cli.native-enabled", "false")).as(f).isEqualTo("false");
            assertThat(p.getProperty("spring.h2.console.enabled", "false")).as(f).isEqualTo("false");
        }
    }

    @Test
    void healthDetailsAreNeverShownToAnonymousCallers() {
        for (String f : new String[] {"src/main/resources/application.yml",
                "docker/application-docker.yml", "docker/application-docker-postgres.yml"}) {
            assertThat(yml(f).getProperty("management.endpoint.health.show-details", "never"))
                    .as(f).isNotEqualTo("always");
        }
    }

    @Test
    void healthIsPublicAndValidCredentialsAreAccepted() throws Exception {
        int health = mvc().perform(get("/actuator/health")).andReturn().getResponse().getStatus();
        assertThat(health).isNotEqualTo(401).isNotEqualTo(403);

        String basic = "Basic " + Base64.getEncoder().encodeToString("u:p".getBytes());
        int ok = mvc().perform(get("/api/documents").header("Authorization", basic))
                .andReturn().getResponse().getStatus();
        assertThat(ok).isNotEqualTo(401).isNotEqualTo(403);

        String bad = "Basic " + Base64.getEncoder().encodeToString("u:wrong".getBytes());
        int refused = mvc().perform(get("/api/documents").header("Authorization", bad))
                .andReturn().getResponse().getStatus();
        assertThat(refused).isEqualTo(401);
    }
}
