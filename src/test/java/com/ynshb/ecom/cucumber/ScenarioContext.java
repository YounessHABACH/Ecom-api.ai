package com.ynshb.ecom.cucumber;

import com.jayway.jsonpath.JsonPath;
import io.cucumber.spring.ScenarioScope;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.io.UnsupportedEncodingException;

/**
 * State of one scenario: sends requests through MockMvc and keeps the last response.
 * Scenario scoped, so nothing is shared between scenarios.
 */
@Component
@ScenarioScope
@RequiredArgsConstructor
public class ScenarioContext {

    private final MockMvc mockMvc;
    private final EntityManager entityManager;

    private MockHttpServletResponse lastResponse;

    /**
     * Sends a request and remembers its response. The persistence context is flushed and cleared
     * afterwards so that the next request reads from the database, not from the first-level cache.
     *
     * @param request the request to send
     */
    public void send(MockHttpServletRequestBuilder request) {
        lastResponse = call(request);
    }

    /**
     * Sends a request without touching the remembered response, for steps that only check existing data.
     *
     * @param request the request to send
     * @return the raw response
     */
    public MockHttpServletResponse call(MockHttpServletRequestBuilder request) {
        try {
            MockHttpServletResponse response = mockMvc.perform(request).andReturn().getResponse();
            entityManager.flush();
            entityManager.clear();
            return response;
        } catch (Exception e) {
            throw new IllegalStateException("Request failed to run", e);
        }
    }

    /**
     * Gives the last response.
     *
     * @return the last response of the scenario
     */
    public MockHttpServletResponse response() {
        if (lastResponse == null) {
            throw new IllegalStateException("No request was sent in this scenario");
        }
        return lastResponse;
    }

    /**
     * Reads a value from the last JSON response body.
     *
     * @param path a JSONPath without the leading {@code $.}, e.g. {@code page.totalElements}
     * @return the value found
     */
    public Object jsonValue(String path) {
        return jsonValue(response(), path);
    }

    /**
     * Reads a value from a JSON response body.
     *
     * @param response the response
     * @param path     a JSONPath without the leading {@code $.}
     * @return the value found
     */
    public Object jsonValue(MockHttpServletResponse response, String path) {
        try {
            return JsonPath.read(response.getContentAsString(), "$." + path);
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }
}
