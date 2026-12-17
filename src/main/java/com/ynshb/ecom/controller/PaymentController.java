package com.ynshb.ecom.controller;

import com.ynshb.ecom.dto.PaymentResponse;
import com.ynshb.ecom.dto.PaymentStatusUpdateRequest;
import com.ynshb.ecom.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for the payment of an order.
 */
@RestController
@RequestMapping("/api/v1/orders/{orderId}/payment")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    /**
     * Gets the payment of an order.
     *
     * @param orderId the order id
     * @return 200 with the payment
     */
    @GetMapping
    public ResponseEntity<PaymentResponse> get(@PathVariable Long orderId) {
        return ResponseEntity.ok(paymentService.getByOrderId(orderId));
    }

    /**
     * Settles the payment as COMPLETED or FAILED.
     *
     * @param orderId the order id
     * @param request the requested payment status
     * @return 200 with the updated payment
     */
    @PutMapping("/status")
    public ResponseEntity<PaymentResponse> updateStatus(@PathVariable Long orderId,
                                                        @Valid @RequestBody PaymentStatusUpdateRequest request) {
        return ResponseEntity.ok(paymentService.updateStatus(orderId, request.getStatus()));
    }
}
