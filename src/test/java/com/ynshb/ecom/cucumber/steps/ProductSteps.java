package com.ynshb.ecom.cucumber.steps;

import com.ynshb.ecom.cucumber.ScenarioContext;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import lombok.RequiredArgsConstructor;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/**
 * Steps for the product endpoints and the demo products they rely on.
 */
@RequiredArgsConstructor
public class ProductSteps {

    private static final String PRODUCTS = "/api/v1/products";

    private final ScenarioContext context;

    /**
     * Verifies the demo data: a product is active or inactive.
     *
     * @param id    the product id
     * @param state {@code active} or {@code inactive}
     */
    @Given("product {long} is {word}")
    public void productHasState(long id, String state) {
        MockHttpServletResponse response = context.call(get(PRODUCTS + "/" + id));
        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(context.jsonValue(response, "active")).isEqualTo("active".equals(state));
    }

    /**
     * Checks, with a second request, that a product is active or inactive.
     *
     * @param id    the product id
     * @param state {@code active} or {@code inactive}
     */
    @Then("product {long} is now {word}")
    public void productIsNowState(long id, String state) {
        productHasState(id, state);
    }

    /**
     * Checks the active flag of the product in the last response.
     *
     * @param state {@code active} or {@code inactive}
     */
    @Then("the product in the response is {word}")
    public void responseProductState(String state) {
        assertThat(context.jsonValue("active")).isEqualTo("active".equals(state));
    }

    /**
     * Creates a product from a raw JSON body.
     *
     * @param body the JSON body
     */
    @When("I create a product with this body:")
    public void createProduct(String body) {
        context.send(post(PRODUCTS).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    /**
     * Replaces a product from a raw JSON body.
     *
     * @param id   the product id
     * @param body the JSON body
     */
    @When("I replace product {long} with this body:")
    public void replaceProduct(long id, String body) {
        context.send(put(PRODUCTS + "/" + id).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    /**
     * Gets one product.
     *
     * @param id the product id
     */
    @When("I get product {long}")
    public void getProduct(long id) {
        context.send(get(PRODUCTS + "/" + id));
    }

    /**
     * Gets one product with a path value that is not a number.
     *
     * @param id the raw path value
     */
    @When("I get product {string}")
    public void getProductByRawId(String id) {
        context.send(get(PRODUCTS + "/" + id));
    }

    /**
     * Deletes (deactivates) a product.
     *
     * @param id the product id
     */
    @When("I delete product {long}")
    public void deleteProduct(long id) {
        context.send(delete(PRODUCTS + "/" + id));
    }

    /**
     * Lists products with a raw query string.
     *
     * @param query the query string without the question mark, may be empty
     */
    @When("I list the products with query {string}")
    public void listProducts(String query) {
        String url = query.isEmpty() ? PRODUCTS : PRODUCTS + "?" + query;
        context.send(get(url));
    }

    /**
     * Checks the ids of the listed products, in order.
     *
     * @param ids one id per row
     */
    @Then("the listed product ids are:")
    public void listedProductIds(io.cucumber.datatable.DataTable ids) {
        List<Long> expected = ids.asList().stream().map(Long::valueOf).toList();
        assertThat(context.jsonValue("content[*].id")).asInstanceOf(InstanceOfAssertFactories.list(Number.class))
                .extracting(Number::longValue).containsExactlyElementsOf(expected);
    }

    /**
     * Checks the number of products on the returned page.
     *
     * @param count the expected number of products
     */
    @Then("the product list has {int} products on the page")
    public void productsOnPage(int count) {
        assertThat(context.jsonValue("content[*].id")).asInstanceOf(InstanceOfAssertFactories.list(Object.class))
                .hasSize(count);
    }

    /**
     * Checks that every listed product belongs to a category.
     *
     * @param categoryId the category id
     */
    @Then("every listed product is in category {long}")
    public void everyProductInCategory(long categoryId) {
        assertThat(context.jsonValue("content[*].categoryId")).asInstanceOf(InstanceOfAssertFactories.list(Number.class))
                .isNotEmpty().allSatisfy(id -> assertThat(id.longValue()).isEqualTo(categoryId));
    }

    /**
     * Checks that every listed product is active.
     */
    @Then("every listed product is active")
    public void everyProductActive() {
        assertThat(context.jsonValue("content[*].active")).asInstanceOf(InstanceOfAssertFactories.list(Boolean.class))
                .isNotEmpty().containsOnly(true);
    }

    /**
     * Checks the price of the product in the last response, by numeric value.
     *
     * @param price the expected price
     */
    @Then("the product price is {bigdecimal}")
    public void productPriceIs(BigDecimal price) {
        assertThat(new BigDecimal(context.jsonValue("price").toString())).isEqualByComparingTo(price);
    }

    /**
     * Checks that the Location header points to the product that was just created.
     */
    @Then("the location points to the created product")
    public void locationPointsToCreatedProduct() {
        Number id = (Number) context.jsonValue("id");
        assertThat(context.response().getHeader("Location")).endsWith(PRODUCTS + "/" + id.longValue());
    }

    /**
     * Gets the product created by the last request and checks that its data was saved.
     *
     * @param name the expected name
     */
    @Then("fetching that product again returns the name {string}")
    public void fetchCreatedProductAgain(String name) {
        long id = ((Number) context.jsonValue("id")).longValue();
        MockHttpServletResponse response = context.call(get(PRODUCTS + "/" + id));
        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(context.jsonValue(response, "name")).isEqualTo(name);
    }

    /**
     * Checks the name of a stored product with a second request.
     *
     * @param id   the product id
     * @param name the expected name
     */
    @Then("product {long} is named {string}")
    public void productIsNamed(long id, String name) {
        MockHttpServletResponse response = context.call(get(PRODUCTS + "/" + id));
        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(context.jsonValue(response, "name")).isEqualTo(name);
    }

    /**
     * Checks the category of a stored product with a second request.
     *
     * @param id         the product id
     * @param categoryId the expected category id
     */
    @Then("product {long} is in category {long}")
    public void productIsInCategory(long id, long categoryId) {
        MockHttpServletResponse response = context.call(get(PRODUCTS + "/" + id));
        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(((Number) context.jsonValue(response, "categoryId")).longValue()).isEqualTo(categoryId);
    }
}
