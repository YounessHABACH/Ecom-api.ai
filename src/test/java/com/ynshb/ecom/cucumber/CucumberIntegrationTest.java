package com.ynshb.ecom.cucumber;

import org.junit.platform.suite.api.ConfigurationParameter;
import org.junit.platform.suite.api.IncludeEngines;
import org.junit.platform.suite.api.SelectClasspathResource;
import org.junit.platform.suite.api.Suite;

import static io.cucumber.junit.platform.engine.Constants.GLUE_PROPERTY_NAME;

/**
 * Entry point that runs every Cucumber feature under {@code src/test/resources/features}.
 * Its name ends in {@code IntegrationTest} because the scenarios need the MySQL Testcontainer.
 */
@Suite
@IncludeEngines("cucumber")
@SelectClasspathResource("features")
@ConfigurationParameter(key = GLUE_PROPERTY_NAME, value = "com.ynshb.ecom.cucumber")
public class CucumberIntegrationTest {
}
