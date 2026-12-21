package com.ynshb.ecom.cucumber.steps;

import com.ynshb.ecom.cucumber.ScenarioContext;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/**
 * Steps for the customer endpoints and the demo data they rely on.
 */
@RequiredArgsConstructor
public class CustomerSteps {

    private static final String CUSTOMERS = "/api/v1/customers";

    private final ScenarioContext context;

    /**
     * Verifies the demo data: a customer exists with the given email.
     *
     * @param id    the customer id
     * @param email the expected email
     */
    @Given("customer {long} is registered with email {string}")
    public void customerIsRegistered(long id, String email) {
        assertThat(fetchCustomer(id).getStatus()).isEqualTo(200);
        assertThat(context.jsonValue(fetchCustomer(id), "email")).isEqualTo(email);
    }

    /**
     * Verifies the demo data: an order belongs to a customer.
     *
     * @param orderId    the order id
     * @param customerId the expected customer id
     */
    @Given("customer {long} owns order {long}")
    public void customerOwnsOrder(long customerId, long orderId) {
        MockHttpServletResponse response = context.call(get("/api/v1/orders/" + orderId));
        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(((Number) context.jsonValue(response, "customerId")).longValue()).isEqualTo(customerId);
    }

    /**
     * Registers a customer with a raw JSON body.
     *
     * @param body the JSON body
     */
    @When("I register a customer with this body:")
    public void registerCustomer(String body) {
        context.send(post(CUSTOMERS).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    /**
     * Gets one customer by a raw path segment, so that wrong types can be tried.
     *
     * @param id the id as written in the URL
     */
    @When("I get the customer with id {string}")
    public void getCustomerByRawId(String id) {
        context.send(get(CUSTOMERS + "/" + id));
    }

    /**
     * Gets one customer.
     *
     * @param id the customer id
     */
    @When("I get customer {long}")
    public void getCustomer(long id) {
        context.send(get(CUSTOMERS + "/" + id));
    }

    /**
     * Lists customers with paging parameters.
     *
     * @param page the page number, from 0
     * @param size the page size
     */
    @When("I list the customers on page {int} with size {int}")
    public void listCustomers(int page, int size) {
        context.send(get(CUSTOMERS).param("page", String.valueOf(page)).param("size", String.valueOf(size)));
    }

    /**
     * Lists customers with the default paging.
     */
    @When("I list the customers")
    public void listCustomersDefault() {
        context.send(get(CUSTOMERS));
    }

    /**
     * Replaces a customer.
     *
     * @param id   the customer id
     * @param body the JSON body
     */
    @When("I replace customer {long} with this body:")
    public void replaceCustomer(long id, String body) {
        context.send(put(CUSTOMERS + "/" + id).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    /**
     * Deletes a customer.
     *
     * @param id the customer id
     */
    @When("I delete customer {long}")
    public void deleteCustomer(long id) {
        context.send(delete(CUSTOMERS + "/" + id));
    }

    /** Checks that the Location header points to the customer that was just created. */
    @Then("the location points to the created customer")
    public void locationPointsToCreatedCustomer() {
        Number id = (Number) context.jsonValue("id");
        assertThat(context.response().getHeader("Location")).endsWith(CUSTOMERS + "/" + id.longValue());
    }

    /**
     * Checks, with a new request, that the last created customer can be read back with the given email.
     *
     * @param email the expected email
     */
    @Then("the created customer can be read back with email {string}")
    public void createdCustomerReadBack(String email) {
        long id = ((Number) context.jsonValue("id")).longValue();
        MockHttpServletResponse response = fetchCustomer(id);
        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(context.jsonValue(response, "email")).isEqualTo(email);
    }

    /**
     * Checks, with a new request, the email of a customer.
     *
     * @param id    the customer id
     * @param email the expected email
     */
    @Then("customer {long} now has email {string}")
    public void customerNowHasEmail(long id, String email) {
        MockHttpServletResponse response = fetchCustomer(id);
        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(context.jsonValue(response, "email")).isEqualTo(email);
    }

    /**
     * Checks, with a new request, the full name and the optional fields of a customer.
     *
     * @param id        the customer id
     * @param firstName the expected first name
     * @param lastName  the expected last name
     */
    @Then("customer {long} is now named {string} {string}")
    public void customerNowNamed(long id, String firstName, String lastName) {
        MockHttpServletResponse response = fetchCustomer(id);
        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(context.jsonValue(response, "firstName")).isEqualTo(firstName);
        assertThat(context.jsonValue(response, "lastName")).isEqualTo(lastName);
    }

    /**
     * Checks, with a new request, that a customer no longer exists.
     *
     * @param id the customer id
     */
    @Then("customer {long} no longer exists")
    public void customerGone(long id) {
        assertThat(fetchCustomer(id).getStatus()).isEqualTo(404);
    }

    /**
     * Checks, with a new request, that a customer still exists.
     *
     * @param id the customer id
     */
    @Then("customer {long} still exists")
    public void customerStillExists(long id) {
        assertThat(fetchCustomer(id).getStatus()).isEqualTo(200);
    }

    /**
     * Checks the number of customers on the returned page.
     *
     * @param count the expected number of customers
     */
    @Then("the page contains {int} customers")
    public void pageContains(int count) {
        assertThat((List<?>) context.jsonValue("content")).hasSize(count);
    }

    /**
     * Checks the total number of customers is at least a value.
     *
     * @param minimum the minimum total
     */
    @Then("there are at least {int} customers in total")
    public void atLeastCustomers(int minimum) {
        assertThat(((Number) context.jsonValue("page.totalElements")).longValue()).isGreaterThanOrEqualTo(minimum);
    }

    /**
     * Checks that the returned page contains a customer with an email.
     *
     * @param email the email to find
     */
    @Then("the page contains the customer with email {string}")
    public void pageContainsEmail(String email) {
        List<?> emails = (List<?>) context.jsonValue("content[*].email");
        assertThat(emails.contains(email)).as("emails on the page: %s", emails).isTrue();
    }

    private MockHttpServletResponse fetchCustomer(long id) {
        return context.call(get(CUSTOMERS + "/" + id));
    }
}
