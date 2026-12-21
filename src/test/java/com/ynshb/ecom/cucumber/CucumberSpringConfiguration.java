package com.ynshb.ecom.cucumber;

import com.ynshb.ecom.testsupport.MySqlTestContainer;
import io.cucumber.spring.CucumberContextConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.context.ImportTestcontainers;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;

/**
 * Starts the full application against the shared MySQL Testcontainer for all Cucumber scenarios.
 */
@CucumberContextConfiguration
@SpringBootTest
@AutoConfigureMockMvc
@ImportTestcontainers(MySqlTestContainer.class)
public class CucumberSpringConfiguration {
}
