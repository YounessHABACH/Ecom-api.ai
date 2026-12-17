package com.ynshb.ecom.service.impl;

import com.ynshb.ecom.entity.Product;
import com.ynshb.ecom.exception.BusinessRuleException;
import com.ynshb.ecom.exception.ResourceNotFoundException;
import com.ynshb.ecom.repository.ProductRepository;
import com.ynshb.ecom.service.StockService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Changes stock with one conditional UPDATE per product. The database checks and changes the stock
 * in a single statement, so two concurrent orders can never both take the last unit.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StockServiceImpl implements StockService {

    private final ProductRepository productRepository;

    /**
     * {@inheritDoc}
     * <p>
     * Products are updated in ascending id order so concurrent transactions lock rows in the same order
     * and cannot deadlock. On failure the caller's transaction rolls back the units already taken.
     */
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Map<Long, Product> reserve(Map<Long, Integer> quantitiesByProductId) {
        List<Long> productIds = sortedIds(quantitiesByProductId);
        for (Long productId : productIds) {
            int quantity = quantitiesByProductId.get(productId);
            if (productRepository.decreaseStock(productId, quantity) == 0) {
                throw reservationFailure(productId, quantity);
            }
        }
        return productRepository.findAllById(productIds).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void release(Map<Long, Integer> quantitiesByProductId) {
        for (Long productId : sortedIds(quantitiesByProductId)) {
            if (productRepository.increaseStock(productId, quantitiesByProductId.get(productId)) == 0) {
                throw new ResourceNotFoundException("Product", productId);
            }
        }
    }

    /**
     * Works out why a conditional stock update changed no row, to give the client a precise reason.
     *
     * @param productId the product that could not be reserved
     * @param quantity  the requested quantity
     * @return the exception to throw
     */
    private RuntimeException reservationFailure(Long productId, int quantity) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", productId));
        if (!Boolean.TRUE.equals(product.getActive())) {
            return new BusinessRuleException("Product %s is not available".formatted(product.getSku()));
        }
        return new BusinessRuleException("Insufficient stock for product %s: requested %d, available %d"
                .formatted(product.getSku(), quantity, product.getStockQuantity()));
    }

    /**
     * Returns the product ids in ascending order.
     *
     * @param quantitiesByProductId quantities keyed by product id
     * @return the sorted ids
     */
    private static List<Long> sortedIds(Map<Long, Integer> quantitiesByProductId) {
        return quantitiesByProductId.keySet().stream().sorted().toList();
    }
}
