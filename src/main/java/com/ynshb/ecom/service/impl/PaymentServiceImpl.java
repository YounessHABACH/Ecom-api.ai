package com.ynshb.ecom.service.impl;

import com.ynshb.ecom.dto.PaymentResponse;
import com.ynshb.ecom.entity.Payment;
import com.ynshb.ecom.entity.enums.OrderStatus;
import com.ynshb.ecom.entity.enums.PaymentStatus;
import com.ynshb.ecom.exception.BusinessRuleException;
import com.ynshb.ecom.exception.ResourceNotFoundException;
import com.ynshb.ecom.mapper.OrderMapper;
import com.ynshb.ecom.repository.PaymentRepository;
import com.ynshb.ecom.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Settles order payments.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final OrderMapper orderMapper;

    /**
     * {@inheritDoc}
     */
    @Override
    public PaymentResponse getByOrderId(Long orderId) {
        return orderMapper.toPaymentResponse(findByOrderId(orderId));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public PaymentResponse updateStatus(Long orderId, PaymentStatus target) {
        Payment payment = findByOrderId(orderId);
        if (target == PaymentStatus.REFUNDED) {
            throw new BusinessRuleException("Payments are refunded by cancelling the order");
        }
        if (payment.getOrder().getStatus() == OrderStatus.CANCELLED) {
            throw new BusinessRuleException("Order %d is cancelled; its payment can no longer change".formatted(orderId));
        }
        PaymentStatus current = payment.getPaymentStatus();
        if (!current.canTransitionTo(target)) {
            throw new BusinessRuleException("Cannot change payment of order %d from %s to %s"
                    .formatted(orderId, current, target));
        }
        payment.setPaymentStatus(target);
        log.info("Payment of order {} moved from {} to {}", orderId, current, target);
        return orderMapper.toPaymentResponse(payment);
    }

    /**
     * Loads the payment of an order.
     *
     * @param orderId the order id
     * @return the payment
     * @throws ResourceNotFoundException if the order has no payment
     */
    private Payment findByOrderId(Long orderId) {
        return paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment for order %d was not found".formatted(orderId)));
    }
}
