package com.hitorro.example.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Properties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.core.io.FileSystemResource;

/**
 * HITORRO-22: the telnet/SSH CLI (ports 5050/5022) comes from a library whose bind address cannot be
 * pinned to localhost from this repo, so the dev profile must not switch it on. It stays an explicit,
 * separate opt-in (HITORRO_CLI_NATIVE_ENABLED=true).
 */
class DevProfileCliTest {

    @Test
    void devProfileDoesNotEnableUnboundTelnetSshCli() {
        YamlPropertiesFactoryBean y = new YamlPropertiesFactoryBean();
        y.setResources(new FileSystemResource("src/main/resources/application-dev.yml"));
        Properties dev = y.getObject();
        assertThat(dev.getProperty("hitorro.cli.native-enabled", "false")).isNotEqualTo("true");
    }
}
