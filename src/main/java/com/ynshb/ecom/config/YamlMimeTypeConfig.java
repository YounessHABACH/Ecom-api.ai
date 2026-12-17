package com.ynshb.ecom.config;

import org.springframework.boot.web.server.MimeMappings;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.boot.web.server.servlet.ConfigurableServletWebServerFactory;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

/**
 * Serves {@code /openapi.yaml} as {@code application/yaml}; Tomcat has no YAML mapping and
 * would send {@code application/octet-stream}, making browsers download the file.
 */
@Configuration(proxyBeanMethods = false)
public class YamlMimeTypeConfig implements WebServerFactoryCustomizer<ConfigurableServletWebServerFactory> {

    /**
     * Adds the {@code .yaml} mapping on top of Tomcat's defaults.
     *
     * @param factory the servlet web server factory being configured
     */
    @Override
    public void customize(ConfigurableServletWebServerFactory factory) {
        factory.addMimeMappings(new MimeMappings(Map.of("yaml", "application/yaml")));
    }
}
