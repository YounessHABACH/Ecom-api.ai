package com.ynshb.ecom.controller;

import com.ynshb.ecom.dto.PaymentResponse;
import com.ynshb.ecom.entity.enums.PaymentStatus;
import com.ynshb.ecom.exception.BusinessRuleException;
import com.ynshb.ecom.exception.ResourceNotFoundException;
import com.ynshb.ecom.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PaymentController.class)
@RequiredArgsConstructor
class PaymentControllerTest {

    private final MockMvc mockMvc;

    @MockitoBean
    private PaymentService paymentService;

    @Test
    void should_return200_when_paymentIsCompleted() throws Exception {
        // Arrange
        when(paymentService.updateStatus(5L, PaymentStatus.COMPLETED))
                .thenReturn(PaymentResponse.builder().id(9L).paymentStatus(PaymentStatus.COMPLETED).build());

        // Act & Assert
        mockMvc.perform(put("/api/v1/orders/5/payment/status").contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"status\": \"COMPLETED\" }"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentStatus").value("COMPLETED"));
    }

    @Test
    void should_return422_when_refundIsRequestedDirectly() throws Exception {
        // Arrange
        when(paymentService.updateStatus(5L, PaymentStatus.REFUNDED))
                .thenThrow(new BusinessRuleException("Payments are refunded by cancelling the order"));

        // Act & Assert
        mockMvc.perform(put("/api/v1/orders/5/payment/status").contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"status\": \"REFUNDED\" }"))
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    void should_return400_when_statusIsMissing() throws Exception {
        // Arrange
        String emptyBody = "{}";

        // Act & Assert
        mockMvc.perform(put("/api/v1/orders/5/payment/status").contentType(MediaType.APPLICATION_JSON).content(emptyBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("status"));
    }

    @Test
    void should_return404_when_orderHasNoPayment() throws Exception {
        // Arrange
        when(paymentService.getByOrderId(99L)).thenThrow(new ResourceNotFoundException("Payment for order 99 was not found"));

        // Act & Assert
        mockMvc.perform(get("/api/v1/orders/99/payment"))
                .andExpect(status().isNotFound());
    }
}
