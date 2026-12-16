package com.university;

import java.sql.Connection;

public class TestConnection {

    public static void main(String[] args) {

        System.out.println("Starting database test...");

        try (Connection connection = DatabaseConnection.getConnection()) {

            System.out.println("Database connected successfully!");
            System.out.println("Connection is valid: "
                    + connection.isValid(5));

        } catch (Exception e) {

            System.out.println("Database connection failed!");
            e.printStackTrace();
        }

        System.exit(0);
    }
}