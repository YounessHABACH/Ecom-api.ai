package com.ynshb.ecom.controller;

import com.ynshb.ecom.dto.CustomerRequest;
import com.ynshb.ecom.dto.CustomerResponse;
import com.ynshb.ecom.exception.BusinessRuleException;
import com.ynshb.ecom.service.CustomerService;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CustomerController.class)
@RequiredArgsConstructor
class CustomerControllerTest {

    private static final String VALID_CUSTOMER = """
            { "firstName": "Jane", "lastName": "Doe", "email": "jane@example.com" }
            """;

    private final MockMvc mockMvc;

    @MockitoBean
    private CustomerService customerService;

    @Test
    void should_return201_when_customerIsCreated() throws Exception {
        // Arrange
        when(customerService.create(any(CustomerRequest.class)))
                .thenReturn(CustomerResponse.builder().id(4L).email("jane@example.com").build());

        // Act & Assert
        mockMvc.perform(post("/api/v1/customers").contentType(MediaType.APPLICATION_JSON).content(VALID_CUSTOMER))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(4));
    }

    @Test
    void should_return400_when_emailIsInvalid() throws Exception {
        // Arrange
        String body = VALID_CUSTOMER.replace("jane@example.com", "not-an-email");

        // Act & Assert
        mockMvc.perform(post("/api/v1/customers").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("email"));
    }

    @Test
    void should_return200_when_customerIsUpdated() throws Exception {
        // Arrange
        when(customerService.update(any(Long.class), any(CustomerRequest.class)))
                .thenReturn(CustomerResponse.builder().id(4L).firstName("Jane").build());

        // Act & Assert
        mockMvc.perform(put("/api/v1/customers/4").contentType(MediaType.APPLICATION_JSON).content(VALID_CUSTOMER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Jane"));
    }

    @Test
    void should_return422_when_customerHasOrders() throws Exception {
        // Arrange
        doThrow(new BusinessRuleException("Customer 4 has orders and cannot be deleted"))
                .when(customerService).delete(4L);

        // Act & Assert
        mockMvc.perform(delete("/api/v1/customers/4"))
                .andExpect(status().isUnprocessableContent());
    }
}
