package com.ynshb.ecom.cucumber.steps;

import com.ynshb.ecom.cucumber.ScenarioContext;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/**
 * Steps for the order endpoints and the demo data they rely on.
 */
@RequiredArgsConstructor
public class OrderSteps {

    private static final String ORDERS = "/api/v1/orders";

    private final ScenarioContext context;

    /**
     * Verifies the demo data: an order has the given status.
     *
     * @param id     the order id
     * @param status the expected status
     */
    @Given("order {long} is {string}")
    public void orderHasStatus(long id, String status) {
        MockHttpServletResponse response = context.call(get(ORDERS + "/" + id));
        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(context.jsonValue(response, "status")).isEqualTo(status);
    }

    /**
     * Verifies the demo data: a product has the given stock.
     *
     * @param id    the product id
     * @param units the expected stock
     */
    @Given("product {long} has {int} units in stock")
    public void productHasStock(long id, int units) {
        MockHttpServletResponse response = context.call(get("/api/v1/products/" + id));
        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(((Number) context.jsonValue(response, "stockQuantity")).intValue()).isEqualTo(units);
    }

    /**
     * Posts an order with a raw JSON body.
     *
     * @param body the JSON body
     */
    @When("I place an order with this body:")
    public void placeOrder(String body) {
        context.send(post(ORDERS).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    /**
     * Gets one order.
     *
     * @param id the order id
     */
    @When("I get order {long}")
    public void getOrder(long id) {
        context.send(get(ORDERS + "/" + id));
    }

    /**
     * Lists orders filtered by status.
     *
     * @param status the status filter, sent as is
     */
    @When("I list the orders with status {string}")
    public void listByStatus(String status) {
        context.send(get(ORDERS).param("status", status));
    }

    /**
     * Changes the status of an order.
     *
     * @param id     the order id
     * @param status the requested status
     */
    @When("I change the status of order {long} to {string}")
    public void changeStatus(long id, String status) {
        context.send(put(ORDERS + "/" + id + "/status").contentType(MediaType.APPLICATION_JSON)
                .content("{ \"status\": \"" + status + "\" }"));
    }

    /** Checks that the Location header points to the order that was just created. */
    @Then("the location points to the created order")
    public void locationPointsToCreatedOrder() {
        Number id = (Number) context.jsonValue("id");
        assertThat(context.response().getHeader("Location")).endsWith(ORDERS + "/" + id.longValue());
    }
}
