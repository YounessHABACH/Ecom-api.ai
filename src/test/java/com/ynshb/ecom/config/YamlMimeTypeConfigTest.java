package com.ynshb.ecom.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.web.server.MimeMappings;
import org.springframework.boot.web.server.servlet.ConfigurableServletWebServerFactory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class YamlMimeTypeConfigTest {

    @Test
    void should_mapYamlExtension_when_serverIsCustomized() {
        // Arrange
        ConfigurableServletWebServerFactory factory = mock(ConfigurableServletWebServerFactory.class);

        // Act
        new YamlMimeTypeConfig().customize(factory);

        // Assert
        verify(factory).addMimeMappings(argThat((MimeMappings mappings) ->
                "application/yaml".equals(mappings.get("yaml"))));
    }
}
