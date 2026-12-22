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
 * Steps for the category endpoints and the demo data they rely on.
 */
@RequiredArgsConstructor
public class CategorySteps {

    private static final String CATEGORIES = "/api/v1/categories";

    private final ScenarioContext context;

    /**
     * Verifies that a category exists with the given name and slug (demo data or effect of a write).
     *
     * @param id   the category id
     * @param name the expected name
     * @param slug the expected slug
     */
    @Given("category {long} is named {string} with slug {string}")
    public void categoryIsNamed(long id, String name, String slug) {
        MockHttpServletResponse response = context.call(get(CATEGORIES + "/" + id));
        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(context.jsonValue(response, "name")).isEqualTo(name);
        assertThat(context.jsonValue(response, "slug")).isEqualTo(slug);
    }

    /**
     * Verifies that a category has the given description.
     *
     * @param id          the category id
     * @param description the expected description
     */
    @Given("category {long} has the description {string}")
    public void categoryHasDescription(long id, String description) {
        MockHttpServletResponse response = context.call(get(CATEGORIES + "/" + id));
        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(context.jsonValue(response, "description")).isEqualTo(description);
    }

    /**
     * Verifies that a category does not exist.
     *
     * @param id the category id
     */
    @Then("category {long} no longer exists")
    public void categoryDoesNotExist(long id) {
        assertThat(context.call(get(CATEGORIES + "/" + id)).getStatus()).isEqualTo(404);
    }

    /**
     * Verifies that a category still exists.
     *
     * @param id the category id
     */
    @Then("category {long} still exists")
    public void categoryStillExists(long id) {
        assertThat(context.call(get(CATEGORIES + "/" + id)).getStatus()).isEqualTo(200);
    }

    /**
     * Posts a category with a raw JSON body.
     *
     * @param body the JSON body
     */
    @When("I create a category with this body:")
    public void createCategory(String body) {
        context.send(post(CATEGORIES).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    /**
     * Gets one category.
     *
     * @param id the category id
     */
    @When("I get category {long}")
    public void getCategory(long id) {
        context.send(get(CATEGORIES + "/" + id));
    }

    /**
     * Gets a category with a raw, non numeric id.
     *
     * @param id the id, sent as is
     */
    @When("I get the category with the id {string}")
    public void getCategoryWithRawId(String id) {
        context.send(get(CATEGORIES + "/" + id));
    }

    /** Lists categories with the default paging. */
    @When("I list the categories")
    public void listCategories() {
        context.send(get(CATEGORIES));
    }

    /**
     * Lists categories with an explicit page and size, sorted by id.
     *
     * @param page the page number, starting at 0
     * @param size the page size
     */
    @When("I list the categories on page {int} with {int} category per page")
    public void listCategoriesPaged(int page, int size) {
        context.send(get(CATEGORIES).param("page", String.valueOf(page)).param("size", String.valueOf(size)));
    }

    /**
     * Lists categories sorted on a field.
     *
     * @param sort the sort parameter, for example {@code name,desc}
     */
    @When("I list the categories sorted by {string}")
    public void listCategoriesSorted(String sort) {
        context.send(get(CATEGORIES).param("sort", sort));
    }

    /**
     * Replaces a category.
     *
     * @param id   the category id
     * @param body the JSON body
     */
    @When("I replace category {long} with this body:")
    public void replaceCategory(long id, String body) {
        context.send(put(CATEGORIES + "/" + id).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    /**
     * Deletes a category.
     *
     * @param id the category id
     */
    @When("I delete category {long}")
    public void deleteCategory(long id) {
        context.send(delete(CATEGORIES + "/" + id));
    }

    /** Checks that the location header points to the created category and that it can be fetched. */
    @Then("the location points to the created category")
    public void locationPointsToCategory() {
        MockHttpServletResponse created = context.response();
        Number id = (Number) context.jsonValue("id");
        assertThat(created.getHeader("Location")).endsWith(CATEGORIES + "/" + id.longValue());
        assertThat(context.call(get(CATEGORIES + "/" + id.longValue())).getStatus()).isEqualTo(200);
    }

    /** Checks that the category created by the last request can be read back with the same data. */
    @Then("the created category can be read back with name {string}")
    public void createdCategoryReadBack(String name) {
        Number id = (Number) context.jsonValue("id");
        MockHttpServletResponse response = context.call(get(CATEGORIES + "/" + id.longValue()));
        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(context.jsonValue(response, "name")).isEqualTo(name);
    }

    /**
     * Checks the number of categories in the page returned.
     *
     * @param count the expected number of items on the page
     */
    @Then("the page holds {int} category")
    public void pageHoldsCategories(int count) {
        assertThat((List<?>) context.jsonValue("content")).hasSize(count);
    }

    /**
     * Checks that the listed page contains the given categories.
     *
     * @param first  an expected category id
     * @param second another expected category id
     */
    @Then("the listed categories include {long} and {long}")
    public void listIncludes(long first, long second) {
        List<?> ids = (List<?>) context.jsonValue("content[*].id");
        assertThat(ids.stream().map(i -> ((Number) i).longValue())).contains(first, second);
    }

    /** Checks that the listed categories are ordered by id ascending. */
    @Then("the listed categories are ordered by id")
    public void listOrderedById() {
        List<?> ids = (List<?>) context.jsonValue("content[*].id");
        List<Long> values = ids.stream().map(i -> ((Number) i).longValue()).toList();
        assertThat(values).isSorted();
    }

    /** Checks that the listed category names are in descending order. */
    @Then("the listed category names are in descending order")
    public void listNamesDescending() {
        List<?> names = (List<?>) context.jsonValue("content[*].name");
        List<String> values = names.stream().map(String.class::cast).toList();
        assertThat(values).isSortedAccordingTo(java.util.Comparator.<String>reverseOrder());
    }
}
