package com.heroku.java;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;

@SpringBootApplication
@Controller
public class GettingStartedApplication {
    private final DataSource dataSource;

    @Autowired
    public GettingStartedApplication(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @GetMapping("/")
    public String index() {
        return "index";
    }

    private String getRandomString() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    private void insertRecord(String value) throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            final var statement = connection.createStatement();

            statement.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS table_timestamp_and_random_string " +
                            "(tick timestamp, random_string varchar(50))"
            );

            final var insert = connection.prepareStatement(
                    "INSERT INTO table_timestamp_and_random_string VALUES (now(), ?)"
            );

            insert.setString(1, value);
            insert.executeUpdate();
        }
    }

    @GetMapping("/database")
    String database(Map<String, Object> model) throws SQLException {
        System.out.println("Nathaniel Hackney - database() executed");

        insertRecord(getRandomString());

        try (Connection connection = dataSource.getConnection()) {
            final var statement = connection.createStatement();

            final var resultSet = statement.executeQuery(
                    "SELECT tick, random_string FROM table_timestamp_and_random_string"
            );

            final var output = new ArrayList<String>();

            while (resultSet.next()) {
                output.add(
                        "Read from DB: " +
                                resultSet.getTimestamp("tick") + " " +
                                resultSet.getString("random_string")
                );
            }

            model.put("records", output);
            return "database";
        }
    }

    @GetMapping(value = "/dbinput", produces = "text/html")
    @ResponseBody
    public String dbInput() {
        return """
            <html>
                <body>
                    <h1>Database Input</h1>
                    <form method="post" action="/dbinput">
                        <input type="text" name="value"
                               maxlength="50" required>
                        <button type="submit">Submit</button>
                    </form>
                    <a href="/database">View Database</a>
                </body>
            </html>
            """;
    }

    @PostMapping("/dbinput")
    public String submitInput(@RequestParam String value)
            throws SQLException {

        if (!value.isBlank() && value.length() <= 50) {
            insertRecord(value);
        }

        return "redirect:/database";
    }

    public static void main(String[] args) {
        SpringApplication.run(GettingStartedApplication.class, args);
    }
}