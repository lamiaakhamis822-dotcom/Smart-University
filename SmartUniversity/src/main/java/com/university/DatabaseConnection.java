package com.university;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection {

    private static final String URL =
           "jdbc:oracle:thin:@192.168.216.128:1521:orcl";

    private static final String USER = "User";
    private static final String PASSWORD = "Password";

    public static Connection getConnection() throws SQLException {

        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
