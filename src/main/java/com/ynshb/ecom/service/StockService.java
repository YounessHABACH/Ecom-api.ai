package com.ynshb.ecom.service;

import com.ynshb.ecom.entity.Product;

import java.util.Map;

/**
 * Reserves and releases product stock. Must run inside the caller's transaction,
 * so a failure rolls back every change made for the same order.
 */
public interface StockService {

    /**
     * Removes the requested quantities from stock, all or nothing.
     *
     * @param quantitiesByProductId quantity to reserve per product id; every quantity is greater than zero
     * @return the reserved products by id, with their stock already reduced
     * @throws com.ynshb.ecom.exception.ResourceNotFoundException if a product does not exist
     * @throws com.ynshb.ecom.exception.BusinessRuleException     if a product is inactive or short of stock
     */
    Map<Long, Product> reserve(Map<Long, Integer> quantitiesByProductId);

    /**
     * Adds quantities back to stock, e.g. when an order is cancelled.
     *
     * @param quantitiesByProductId quantity to restore per product id
     * @throws com.ynshb.ecom.exception.ResourceNotFoundException if a product no longer exists
     */
    void release(Map<Long, Integer> quantitiesByProductId);
}
