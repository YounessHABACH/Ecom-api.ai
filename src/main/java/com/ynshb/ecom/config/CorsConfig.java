package com.ynshb.ecom.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Lets the storefront, served from another origin, call the REST API from the browser.
 * Only {@code /api/**} is opened; Swagger UI and actuator stay same-origin.
 */
@Configuration(proxyBeanMethods = false)
public class CorsConfig implements WebMvcConfigurer {

    /** Origin of the storefront in local development. */
    static final String STOREFRONT_ORIGIN = "http://localhost:3000";

    /**
     * Allows the storefront origin to use GET, POST, PUT and DELETE on every API endpoint.
     * Preflight OPTIONS requests are answered automatically; credentials are not allowed,
     * because the API has no cookie-based authentication.
     *
     * @param registry the registry the CORS mapping is added to
     */
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins(STOREFRONT_ORIGIN)
                .allowedMethods(
                        HttpMethod.GET.name(),
                        HttpMethod.POST.name(),
                        HttpMethod.PUT.name(),
                        HttpMethod.DELETE.name());
    }
}
