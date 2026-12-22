package com.ynshb.ecom.controller;

import com.ynshb.ecom.service.CategoryService;
import com.ynshb.ecom.service.CustomerService;
import com.ynshb.ecom.service.OrderService;
import com.ynshb.ecom.service.PaymentService;
import com.ynshb.ecom.service.ProductService;
import com.ynshb.ecom.service.ReviewService;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.ApplicationContext;
import org.springframework.core.io.ClassPathResource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Keeps the hand-written {@code static/openapi.yaml} in step with the controllers:
 * every endpoint must be documented, and every documented operation must exist.
 */
@WebMvcTest
@RequiredArgsConstructor
class OpenApiSpecTest {

    private static final String SPEC_LOCATION = "static/openapi.yaml";
    private static final String API_PREFIX = "/api/";
    private static final Set<String> HTTP_METHODS = Set.of("get", "post", "put", "patch", "delete");

    private final ApplicationContext applicationContext;

    @MockitoBean
    private CategoryService categoryService;
    @MockitoBean
    private ProductService productService;
    @MockitoBean
    private CustomerService customerService;
    @MockitoBean
    private OrderService orderService;
    @MockitoBean
    private PaymentService paymentService;
    @MockitoBean
    private ReviewService reviewService;

    @Test
    void should_documentExactlyTheImplementedOperations_when_specIsCompared() throws IOException {
        // Arrange
        Set<String> implemented = implementedOperations();

        // Act
        Set<String> documented = documentedOperations();

        // Assert
        assertThat(documented)
                .as("operations in %s (left) vs controller mappings (right)", SPEC_LOCATION)
                .isEqualTo(implemented);
    }

    /**
     * Reads every operation of the spec as {@code "METHOD /path"}.
     */
    @SuppressWarnings("unchecked")
    private static Set<String> documentedOperations() throws IOException {
        try (InputStream spec = new ClassPathResource(SPEC_LOCATION).getInputStream()) {
            Map<String, Object> root = new Yaml().load(spec);
            Map<String, Map<String, Object>> paths = (Map<String, Map<String, Object>>) root.get("paths");
            Set<String> operations = new TreeSet<>();
            paths.forEach((path, item) -> item.keySet().stream()
                    .filter(HTTP_METHODS::contains)
                    .forEach(method -> operations.add(method.toUpperCase() + " " + path)));
            return operations;
        }
    }

    /**
     * Reads every controller mapping under {@code /api/} as {@code "METHOD /path"}.
     */
    private Set<String> implementedOperations() {
        RequestMappingHandlerMapping mapping =
                applicationContext.getBean("requestMappingHandlerMapping", RequestMappingHandlerMapping.class);
        Set<String> operations = new TreeSet<>();
        for (RequestMappingInfo info : mapping.getHandlerMethods().keySet()) {
            for (String path : info.getPatternValues()) {
                if (!path.startsWith(API_PREFIX)) {
                    continue;
                }
                for (RequestMethod method : info.getMethodsCondition().getMethods()) {
                    operations.add(method.name() + " " + path);
                }
            }
        }
        return operations;
    }
}
