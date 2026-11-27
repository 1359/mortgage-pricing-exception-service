package com.mortgage.pricing;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DatabaseController {

    private final JdbcTemplate jdbcTemplate;

    public DatabaseController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;


}
    @GetMapping("/db-check")
    public String checkDatabase() {
        String databaseName = jdbcTemplate.queryForObject(
                "SELECT current_database()", String.class);

        return "Connected to database: " + databaseName;
    }
}