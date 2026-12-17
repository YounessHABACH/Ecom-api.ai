package com.ynshb.ecom;

import com.ynshb.ecom.testsupport.MySqlTestContainer;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.context.ImportTestcontainers;

@SpringBootTest
@ImportTestcontainers(MySqlTestContainer.class)
class EcomApiApplicationTests {

	@Test
	void contextLoads() {
	}

}
