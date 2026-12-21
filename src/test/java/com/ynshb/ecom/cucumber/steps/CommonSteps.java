package com.ynshb.ecom.cucumber.steps;

import com.ynshb.ecom.cucumber.ScenarioContext;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.Then;
import lombok.RequiredArgsConstructor;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Steps that check the last response, shared by every feature.
 */
@RequiredArgsConstructor
public class CommonSteps {

    private final ScenarioContext context;

    /** Checks for 200. */
    @Then("the request succeeds")
    public void requestSucceeds() {
        assertStatus(200);
    }

    /** Checks for 201. */
    @Then("the resource is created")
    public void resourceCreated() {
        assertStatus(201);
    }

    /** Checks for 204 with an empty body. */
    @Then("the request succeeds without content")
    public void requestSucceedsWithoutContent() {
        assertStatus(204);
        assertThat(bodyOf()).isEmpty();
    }

    /** Checks for 400. */
    @Then("the request is rejected as invalid")
    public void requestInvalid() {
        assertStatus(400);
    }

    /** Checks for 404. */
    @Then("the resource is not found")
    public void resourceNotFound() {
        assertStatus(404);
    }

    /** Checks for 409. */
    @Then("the request conflicts with existing data")
    public void requestConflicts() {
        assertStatus(409);
    }

    /** Checks for 422. */
    @Then("the request is rejected because of a business rule")
    public void businessRuleBroken() {
        assertStatus(422);
    }

    /**
     * Checks the error message.
     *
     * @param message the expected message
     */
    @Then("the error message is {string}")
    public void errorMessageIs(String message) {
        assertThat(context.jsonValue("message")).isEqualTo(message);
    }

    /**
     * Checks the path echoed in the error body.
     *
     * @param path the expected path
     */
    @Then("the error path is {string}")
    public void errorPathIs(String path) {
        assertThat(context.jsonValue("path")).isEqualTo(path);
    }

    /**
     * Checks that exactly the listed fields are reported as invalid.
     *
     * @param fields one field name per row
     */
    @Then("the invalid fields are:")
    public void invalidFieldsAre(DataTable fields) {
        List<String> expected = fields.asList();
        assertThat(context.jsonValue("fieldErrors[*].field")).asInstanceOf(
                org.assertj.core.api.InstanceOfAssertFactories.list(String.class)).containsExactlyInAnyOrderElementsOf(expected);
    }

    /**
     * Checks a text field of the response body.
     *
     * @param path  the JSON path
     * @param value the expected text
     */
    @Then("the response field {string} is {string}")
    public void fieldIsText(String path, String value) {
        assertThat(context.jsonValue(path)).isEqualTo(value);
    }

    /**
     * Checks a numeric field of the response body.
     *
     * @param path  the JSON path
     * @param value the expected number
     */
    @Then("the response field {string} is the number {long}")
    public void fieldIsNumber(String path, long value) {
        assertThat(((Number) context.jsonValue(path)).longValue()).isEqualTo(value);
    }

    /**
     * Checks the prefix of a text field.
     *
     * @param path   the JSON path
     * @param prefix the expected beginning
     */
    @Then("the response field {string} starts with {string}")
    public void fieldStartsWith(String path, String prefix) {
        assertThat((String) context.jsonValue(path)).startsWith(prefix);
    }

    private void assertStatus(int expected) {
        assertThat(context.response().getStatus()).as(bodyOf()).isEqualTo(expected);
    }

    private String bodyOf() {
        try {
            return context.response().getContentAsString();
        } catch (java.io.UnsupportedEncodingException e) {
            return "";
        }
    }
}
