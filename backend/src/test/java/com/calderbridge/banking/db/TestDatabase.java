package com.calderbridge.banking.db;

import org.junit.jupiter.api.Assumptions;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * The local MySQL server the database tests run against. Nothing is started for them: they use the server from the
 * README, in a database of their own, so the development database {@code calderbridge_bank} is never touched.
 * {@code db-setup/01-create-users.sql} creates it and grants {@code bank_app} the rights on it.
 *
 * <p>Override the server and login with the environment variables {@code TEST_DB_SERVER},
 * {@code TEST_DB_USERNAME} and {@code TEST_DB_PASSWORD}.
 */
public final class TestDatabase {

    /** The whole application's database tests (the {@code *IT} classes). */
    public static final String APPLICATION_DB = "calderbridge_bank_test";

    private static final String SERVER = env("TEST_DB_SERVER", "jdbc:mysql://localhost:3306");
    private static final String USERNAME = env("TEST_DB_USERNAME", "bank_app");
    private static final String PASSWORD = env("TEST_DB_PASSWORD", "bank_app_pw");

    private TestDatabase() {
    }

    public static String url(String database) {
        return SERVER + "/" + database + "?connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true";
    }

    public static String username() {
        return USERNAME;
    }

    public static String password() {
        return PASSWORD;
    }

    /** Drops and creates the database, so a run starts from nothing and no old migration state is left behind. */
    public static void recreate(String database) throws SQLException {
        try (Connection connection = DriverManager.getConnection(SERVER + "/", USERNAME, PASSWORD);
             Statement statement = connection.createStatement()) {
            statement.execute("DROP DATABASE IF EXISTS " + database);
            statement.execute("CREATE DATABASE " + database + " CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci");
        }
    }

    /** Recreates the database, or skips the calling test class, with the reason, when the server cannot be used. */
    public static void recreateOrSkip(String database) {
        try {
            recreate(database);
        } catch (SQLException e) {
            Assumptions.abort("Database tests skipped: cannot recreate '" + database + "' on " + SERVER + " as "
                    + USERNAME + " (" + e.getMessage() + "). Run db-setup/01-create-users.sql as root, "
                    + "and check that MySQL is running.");
        }
    }

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }
}
