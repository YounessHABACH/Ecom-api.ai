package com.ynshb.ecom.cucumber.steps;

import io.cucumber.java.After;
import io.cucumber.java.Before;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionDefinition;

/**
 * Wraps every scenario in a transaction that is always rolled back, so the demo data stays untouched.
 */
@RequiredArgsConstructor
public class TransactionHooks {

    private final PlatformTransactionManager transactionManager;

    private TransactionStatus transaction;

    /** Starts the scenario transaction. */
    @Before
    public void begin() {
        transaction = transactionManager.getTransaction(new DefaultTransactionDefinition());
    }

    /** Rolls the scenario transaction back, whether the scenario passed or failed. */
    @After
    public void rollback() {
        if (transaction != null) {
            transactionManager.rollback(transaction);
        }
    }
}
