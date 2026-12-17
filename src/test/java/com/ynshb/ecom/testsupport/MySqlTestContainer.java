package com.ynshb.ecom.testsupport;

import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.utility.MountableFile;

/**
 * The one MySQL container shared by every database test of a run.
 * <p>
 * Import it with {@code @ImportTestcontainers(MySqlTestContainer.class)}. Because the container is a static field,
 * all Spring test contexts reuse the same instance: it starts once and is removed when the JVM exits.
 * {@link ServiceConnection} points the datasource at it, so tests never touch the dev database from {@code .env}.
 * <p>
 * On first start the MySQL entrypoint runs, in name order:
 * <ol>
 *     <li>{@code db/schema.sql} – the same schema and seed rows as the app</li>
 *     <li>{@code src/test/resources/db/test-data.sql} – the demo data the tests rely on</li>
 * </ol>
 */
public interface MySqlTestContainer {

    /** Same image as compose.yaml, so tests run against the production engine version. */
    String IMAGE = "mysql:8.4";

    @ServiceConnection
    MySQLContainer MYSQL = new MySQLContainer(IMAGE)
            .withDatabaseName("ecommerce_db")
            .withUsername("test")
            .withPassword("test")
            .withCopyFileToContainer(MountableFile.forHostPath("db/schema.sql"),
                    "/docker-entrypoint-initdb.d/01-schema.sql")
            .withCopyFileToContainer(MountableFile.forClasspathResource("db/test-data.sql"),
                    "/docker-entrypoint-initdb.d/02-test-data.sql");
}
