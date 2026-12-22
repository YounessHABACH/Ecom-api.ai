package com.ynshb.ecom.cucumber.steps;

import com.ynshb.ecom.cucumber.ScenarioContext;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/**
 * Steps for the payment endpoints of an order.
 */
@RequiredArgsConstructor
public class PaymentSteps {

    private static final String ORDERS = "/api/v1/orders/";

    private final ScenarioContext context;

    /**
     * Verifies the demo data or the effect of a write: the payment of an order has the given status.
     *
     * @param orderId the order id
     * @param status  the expected payment status
     */
    @Given("the payment of order {long} is {string}")
    public void paymentHasStatus(long orderId, String status) {
        MockHttpServletResponse response = context.call(get(ORDERS + orderId + "/payment"));
        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(context.jsonValue(response, "paymentStatus")).isEqualTo(status);
    }

    /**
     * Gets the payment of an order.
     *
     * @param orderId the order id, sent as is
     */
    @When("I get the payment of order {long}")
    public void getPayment(long orderId) {
        context.send(get(ORDERS + orderId + "/payment"));
    }

    /**
     * Gets the payment with a non numeric order id.
     *
     * @param orderId the raw id
     */
    @When("I get the payment of order {string}")
    public void getPaymentWithRawId(String orderId) {
        context.send(get(ORDERS + orderId + "/payment"));
    }

    /**
     * Settles the payment of an order.
     *
     * @param orderId the order id
     * @param status  the requested payment status
     */
    @When("I set the payment of order {long} to {string}")
    public void setPaymentStatus(long orderId, String status) {
        sendPaymentBody(orderId, "{ \"status\": \"" + status + "\" }");
    }

    /**
     * Sends a raw JSON body to the payment status endpoint.
     *
     * @param orderId the order id
     * @param body    the JSON body
     */
    @When("I send this payment status for order {long}:")
    public void sendPaymentStatusBody(long orderId, String body) {
        sendPaymentBody(orderId, body);
    }

    /**
     * Checks the method and amount of the payment in the last response.
     *
     * @param method the expected payment method
     * @param amount the expected amount, compared by value
     */
    @Then("the payment is paid by {string} for {bigdecimal}")
    public void paymentMethodAndAmount(String method, BigDecimal amount) {
        assertThat(context.jsonValue("paymentMethod")).isEqualTo(method);
        BigDecimal actual = new BigDecimal(context.jsonValue("amount").toString());
        assertThat(actual).isEqualByComparingTo(amount);
    }

    private void sendPaymentBody(long orderId, String body) {
        context.send(put(ORDERS + orderId + "/payment/status").contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
