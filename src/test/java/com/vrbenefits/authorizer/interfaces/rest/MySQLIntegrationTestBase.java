package com.vrbenefits.authorizer.interfaces.rest;

import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MySQLContainer;

@SpringBootTest
@AutoConfigureMockMvc
abstract class MySQLIntegrationTestBase {

    // Single container shared across all subclasses for the entire JVM lifetime.
    // Not managed by @Testcontainers so it is never stopped between test classes,
    // which allows Spring to reuse the same ApplicationContext.
    static final MySQLContainer<?> mysql;

    static {
        mysql = new MySQLContainer<>("mysql:5.7")
                .withDatabaseName("miniautorizador")
                .withUsername("root")
                .withPassword("")
                .withEnv("MYSQL_ALLOW_EMPTY_PASSWORD", "yes");
        mysql.start();
    }

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () ->
                mysql.getJdbcUrl() + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC");
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
    }
}
