package com.ynshb.ecom.controller;

import com.ynshb.ecom.dto.OrderCreateRequest;
import com.ynshb.ecom.dto.OrderResponse;
import com.ynshb.ecom.dto.OrderSummaryResponse;
import com.ynshb.ecom.entity.enums.OrderStatus;
import com.ynshb.ecom.exception.BusinessRuleException;
import com.ynshb.ecom.exception.ResourceNotFoundException;
import com.ynshb.ecom.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OrderController.class)
@RequiredArgsConstructor
class OrderControllerTest {

    private static final String VALID_ORDER = """
            {
              "customerId": 1,
              "shippingAddress": "1 Test Street",
              "paymentMethod": "UPI",
              "items": [ { "productId": 11, "quantity": 2 } ]
            }
            """;

    private final MockMvc mockMvc;

    @MockitoBean
    private OrderService orderService;

    @Test
    void should_return201WithLocation_when_orderIsPlaced() throws Exception {
        // Arrange
        when(orderService.placeOrder(any(OrderCreateRequest.class))).thenReturn(OrderResponse.builder()
                .id(5L).orderNumber("ORD-1A2B3C4D").status(OrderStatus.PENDING).totalAmount(new BigDecimal("49.98")).build());

        // Act & Assert
        mockMvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON).content(VALID_ORDER))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/v1/orders/5")))
                .andExpect(jsonPath("$.orderNumber").value("ORD-1A2B3C4D"))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void should_return400WithEveryFieldError_when_orderBodyIsInvalid() throws Exception {
        // Arrange
        String invalidOrder = """
                { "shippingAddress": "", "paymentMethod": "UPI", "items": [ { "productId": 11, "quantity": 0 } ] }
                """;

        // Act & Assert
        mockMvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON).content(invalidOrder))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors", hasSize(3)))
                .andExpect(jsonPath("$.fieldErrors[*].field").value(
                        containsInAnyOrder("customerId", "shippingAddress", "items[0].quantity")));
        verifyNoInteractions(orderService);
    }

    @Test
    void should_return400_when_paymentMethodIsUnknown() throws Exception {
        // Arrange
        String body = VALID_ORDER.replace("\"UPI\"", "\"BITCOIN\"");

        // Act & Assert
        mockMvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed request body"));
    }

    @Test
    void should_return422_when_stockIsInsufficient() throws Exception {
        // Arrange
        when(orderService.placeOrder(any(OrderCreateRequest.class)))
                .thenThrow(new BusinessRuleException("Insufficient stock for product ELEC-MOU-001: requested 2, available 1"));

        // Act & Assert
        mockMvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON).content(VALID_ORDER))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.message").value("Insufficient stock for product ELEC-MOU-001: requested 2, available 1"))
                .andExpect(jsonPath("$.path").value("/api/v1/orders"));
    }

    @Test
    void should_return404_when_orderDoesNotExist() throws Exception {
        // Arrange
        when(orderService.getById(99L)).thenThrow(new ResourceNotFoundException("Order", 99L));

        // Act & Assert
        mockMvc.perform(get("/api/v1/orders/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Order with id 99 was not found"));
    }

    @Test
    void should_return200_when_statusTransitionIsAllowed() throws Exception {
        // Arrange
        when(orderService.updateStatus(5L, OrderStatus.CONFIRMED))
                .thenReturn(OrderResponse.builder().id(5L).status(OrderStatus.CONFIRMED).build());

        // Act & Assert
        mockMvc.perform(put("/api/v1/orders/5/status").contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"status\": \"CONFIRMED\" }"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
    }

    @Test
    void should_return422_when_statusTransitionIsNotAllowed() throws Exception {
        // Arrange
        when(orderService.updateStatus(5L, OrderStatus.PENDING))
                .thenThrow(new BusinessRuleException("Cannot change order ORD-1A2B3C4D from DELIVERED to PENDING"));

        // Act & Assert
        mockMvc.perform(put("/api/v1/orders/5/status").contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"status\": \"PENDING\" }"))
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    void should_returnPagedSummaries_when_listingByStatus() throws Exception {
        // Arrange
        OrderSummaryResponse summary = OrderSummaryResponse.builder().id(5L).status(OrderStatus.SHIPPED).build();
        when(orderService.list(eq(null), eq(OrderStatus.SHIPPED), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(summary)));

        // Act & Assert
        mockMvc.perform(get("/api/v1/orders").param("status", "SHIPPED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(5))
                .andExpect(jsonPath("$.page.totalElements").value(1));
    }

    @Test
    void should_return400_when_statusFilterIsUnknown() throws Exception {
        // Arrange
        String unknownStatus = "LOST";

        // Act & Assert
        mockMvc.perform(get("/api/v1/orders").param("status", unknownStatus))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid value for parameter 'status'"));
    }

    @Test
    void should_return500WithoutInternalDetails_when_unexpectedErrorOccurs() throws Exception {
        // Arrange
        when(orderService.getById(5L)).thenThrow(new IllegalStateException("connection pool exhausted"));

        // Act & Assert
        mockMvc.perform(get("/api/v1/orders/5"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("An unexpected error occurred"));
    }
}
