package com.ynshb.ecom.dto;

import com.ynshb.ecom.entity.enums.PaymentMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Body for placing an order. Each product may appear only once in {@code items}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderCreateRequest {

    @NotNull
    private Long customerId;

    @NotBlank
    private String shippingAddress;

    private String notes;

    @NotNull
    private PaymentMethod paymentMethod;

    @NotEmpty
    private List<@Valid @NotNull OrderItemRequest> items;
}
