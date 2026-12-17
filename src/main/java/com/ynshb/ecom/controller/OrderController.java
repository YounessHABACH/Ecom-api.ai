package com.ynshb.ecom.controller;

import com.ynshb.ecom.dto.OrderCreateRequest;
import com.ynshb.ecom.dto.OrderResponse;
import com.ynshb.ecom.dto.OrderStatusUpdateRequest;
import com.ynshb.ecom.dto.OrderSummaryResponse;
import com.ynshb.ecom.entity.enums.OrderStatus;
import com.ynshb.ecom.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

/**
 * REST endpoints for orders.
 */
@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    /**
     * Places an order and reserves its stock.
     *
     * @param request customer, shipping data, payment method and items
     * @return 201 with the placed order and its location
     */
    @PostMapping
    public ResponseEntity<OrderResponse> placeOrder(@Valid @RequestBody OrderCreateRequest request) {
        OrderResponse created = orderService.placeOrder(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(created.getId()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    /**
     * Gets one order with items and payment.
     *
     * @param id the order id
     * @return 200 with the order
     */
    @GetMapping("/{id}")
    public ResponseEntity<OrderResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(orderService.getById(id));
    }

    /**
     * Lists orders, newest first by default.
     *
     * @param customerId optional customer filter
     * @param status     optional status filter
     * @param pageable   page, size and sort; defaults to 20 per page, newest first
     * @return 200 with one page of order summaries
     */
    @GetMapping
    public ResponseEntity<PagedModel<OrderSummaryResponse>> list(
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false) OrderStatus status,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(new PagedModel<>(orderService.list(customerId, status, pageable)));
    }

    /**
     * Moves an order to a new status. Setting CANCELLED restores stock and refunds a completed payment.
     *
     * @param id      the order id
     * @param request the requested status
     * @return 200 with the updated order
     */
    @PutMapping("/{id}/status")
    public ResponseEntity<OrderResponse> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody OrderStatusUpdateRequest request) {
        return ResponseEntity.ok(orderService.updateStatus(id, request.getStatus()));
    }
}
