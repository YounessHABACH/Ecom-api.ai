package com.ynshb.ecom.config;

import com.ynshb.ecom.controller.ProductController;
import com.ynshb.ecom.dto.ProductResponse;
import com.ynshb.ecom.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductController.class)
@Import(CorsConfig.class)
@RequiredArgsConstructor
class CorsConfigTest {

    private static final String PRODUCTS = "/api/v1/products";

    private final MockMvc mockMvc;

    @MockitoBean
    private ProductService productService;

    @ParameterizedTest
    @ValueSource(strings = {"GET", "POST", "PUT", "DELETE"})
    void should_allowPreflight_when_storefrontUsesAllowedMethod(String method) throws Exception {
        // Arrange
        String origin = CorsConfig.STOREFRONT_ORIGIN;

        // Act & Assert
        mockMvc.perform(options(PRODUCTS)
                        .header(HttpHeaders.ORIGIN, origin)
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, method))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, origin))
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS, containsString(method)));
    }

    @Test
    void should_returnAllowOriginHeader_when_storefrontSendsGet() throws Exception {
        // Arrange
        when(productService.list(isNull(), anyBoolean(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(ProductResponse.builder().id(1L).build())));

        // Act & Assert
        mockMvc.perform(get(PRODUCTS).header(HttpHeaders.ORIGIN, CorsConfig.STOREFRONT_ORIGIN))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, CorsConfig.STOREFRONT_ORIGIN));
    }

    @Test
    void should_return403_when_originIsNotTheStorefront() throws Exception {
        // Arrange
        String otherOrigin = "http://evil.example";

        // Act & Assert
        mockMvc.perform(options(PRODUCTS)
                        .header(HttpHeaders.ORIGIN, otherOrigin)
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
    }

    @Test
    void should_return403_when_storefrontUsesMethodNotAllowed() throws Exception {
        // Arrange
        String method = "PATCH";

        // Act & Assert
        mockMvc.perform(options(PRODUCTS)
                        .header(HttpHeaders.ORIGIN, CorsConfig.STOREFRONT_ORIGIN)
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, method))
                .andExpect(status().isForbidden());
    }
}
