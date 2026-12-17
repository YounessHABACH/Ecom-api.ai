package com.ynshb.ecom.config;

import com.ynshb.ecom.testsupport.MySqlTestContainer;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.context.ImportTestcontainers;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Checks that Swagger UI is served and reads the hand-written OpenAPI file, not generated docs.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ImportTestcontainers(MySqlTestContainer.class)
@RequiredArgsConstructor
class SwaggerUiIntegrationTest {

    private final MockMvc mockMvc;

    @Test
    void should_serveSpecFile_when_openApiYamlIsRequested() throws Exception {
        // Arrange
        String specUrl = "/openapi.yaml";

        // Act & Assert
        mockMvc.perform(get(specUrl))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("openapi: 3.1.0")));
    }

    @Test
    void should_redirectToSwaggerUi_when_shortcutPathIsRequested() throws Exception {
        // Arrange
        String shortcut = "/swagger-ui.html";

        // Act & Assert
        mockMvc.perform(get(shortcut))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", endsWith("/swagger-ui/index.html")));
    }

    @Test
    void should_serveSwaggerUi_when_indexIsRequested() throws Exception {
        // Arrange
        String index = "/swagger-ui/index.html";

        // Act & Assert
        mockMvc.perform(get(index))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("swagger-ui")));
    }

    @Test
    void should_pointSwaggerUiAtSpecFile_when_configIsRequested() throws Exception {
        // Arrange
        String swaggerConfig = "/v3/api-docs/swagger-config";

        // Act & Assert
        mockMvc.perform(get(swaggerConfig))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value("/openapi.yaml"));
    }

    @Test
    void should_notGenerateDocsFromControllers_when_generatedDocsAreRequested() throws Exception {
        // Arrange
        String generatedDocs = "/v3/api-docs";

        // Act & Assert
        mockMvc.perform(get(generatedDocs))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/orders']").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/v1/products']").doesNotExist());
    }
}
