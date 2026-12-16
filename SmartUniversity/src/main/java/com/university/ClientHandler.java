
package com.university;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.Base64;

public class ClientHandler implements Runnable {

    private final Socket clientSocket;

    public ClientHandler(Socket socket) {
        this.clientSocket = socket;
    }

    @Override
    public void run() {

        try (
                BufferedReader input = new BufferedReader(
                        new InputStreamReader(
                                clientSocket.getInputStream(),
                                StandardCharsets.UTF_8
                        )
                );

                PrintWriter output = new PrintWriter(
                        new OutputStreamWriter(
                                clientSocket.getOutputStream(),
                                StandardCharsets.UTF_8
                        ),
                        true
                )
        ) {

            output.println("Connected to Smart University Server");

            String message;

            while ((message = input.readLine()) != null) {

                if (message.equalsIgnoreCase("EXIT")) {
                    output.println("Goodbye");
                    break;
                }

                if (message.startsWith("ADMIN_")) {
                    handleAdminRequest(message, output);
                    continue;
                }

                if (message.startsWith("STUDENT_")) {
                    handleStudentRequest(message, output);
                    continue;
                }

                if (message.startsWith("INSTRUCTOR_")) {
                    handleInstructorRequest(message, output);
                    continue;
                }

                String[] parts = message.split("\\|", 4);

                if (parts.length == 4
                        && parts[0].equals("LOGIN")) {

                    login(parts, output);

                } else {

                    output.println("INVALID_REQUEST");
                }
            }

        } catch (IOException ex) {

            System.out.println("Client disconnected.");

        } finally {

            try {
                clientSocket.close();
            } catch (IOException ex) {
                System.out.println("Error closing client connection.");
            }
        }
    }

    // Login
    private void login(String[] parts, PrintWriter output) {

        String sql =
                "SELECT role FROM Users " +
                "WHERE username = ? " +
                "AND password_hash = ? " +
                "AND role = ?";

        try (
                Connection connection =
                        DatabaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setString(1, parts[1]);
            statement.setString(2, parts[2]);
            statement.setString(3, parts[3]);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {

                    output.println(
                            "LOGIN_SUCCESS|" +
                            result.getString("role")
                    );

                } else {

                    output.println("LOGIN_FAILED");
                }
            }

        } catch (SQLException ex) {

            output.println("LOGIN_ERROR");

            System.out.println(
                    "Login error: " + ex.getMessage()
            );

            ex.printStackTrace();
        }
    }

    // Handle Student Requests
    private void handleStudentRequest(
            String message,
            PrintWriter output) {

        String[] parts = message.split("\\|", -1);

        if (parts.length < 3) {
            output.println("ERROR|Invalid student request");
            return;
        }

        try (
                Connection connection =
                        DatabaseConnection.getConnection()
        ) {

            // Verify Student Account
            String authSQL =
                    "SELECT user_id FROM Users " +
                    "WHERE username = ? " +
                    "AND password_hash = ? " +
                    "AND role = 'Student'";

            int userId;

            try (
                    PreparedStatement auth =
                            connection.prepareStatement(authSQL)
            ) {

                auth.setString(1, decode(parts[1]));
                auth.setString(2, decode(parts[2]));

                try (ResultSet result = auth.executeQuery()) {

                    if (!result.next()) {
                        output.println("ERROR|Student access denied");
                        return;
                    }

                    userId = result.getInt("user_id");
                }
            }

            // Student Requests
            if (parts[0].equals("STUDENT_GET_COURSES")
                    && parts.length == 3) {

                getCourses(connection, output);

            } else if (parts[0].equals("STUDENT_REGISTER_COURSE")
                    && parts.length == 4) {

                int courseId = Integer.parseInt(parts[3]);

                registerCourse(
                        connection,
                        userId,
                        courseId,
                        output
                );

            } else if (parts[0].equals("STUDENT_GET_REGISTERED_COURSES")
                    && parts.length == 3) {

                getRegisteredCourses(
                        connection,
                        userId,
                        output
                );

            } else if (parts[0].equals("STUDENT_DROP_COURSE")
                    && parts.length == 4) {

                int courseId = Integer.parseInt(parts[3]);

                dropCourse(
                        connection,
                        userId,
                        courseId,
                        output
                );

            } else if (parts[0].equals("STUDENT_GET_GRADES")
                    && parts.length == 3) {

                getGrades(
                        connection,
                        userId,
                        output
                );

            } else if (parts[0].equals("STUDENT_GET_PROFILE")
                    && parts.length == 3) {

                getStudentProfile(
                        connection,
                        userId,
                        output
                );

            } else {

                output.println("ERROR|Invalid student request");
            }

        } catch (Exception ex) {

            output.println("ERROR|Student operation failed");

            System.out.println(
                    "Student request error: " + ex.getMessage()
            );

            ex.printStackTrace();
        }
    }

    // Register Student in Course
    private void registerCourse(
            Connection connection,
            int userId,
            int courseId,
            PrintWriter output) throws Exception {

        connection.setAutoCommit(false);

        try {

            // Get Student ID
            String studentSQL =
                    "SELECT student_id FROM Students WHERE user_id = ?";

            int studentId;

            try (
                    PreparedStatement statement =
                            connection.prepareStatement(studentSQL)
            ) {

                statement.setInt(1, userId);

                try (ResultSet result = statement.executeQuery()) {

                    if (!result.next()) {
                        connection.rollback();
                        output.println("ERROR|Student profile not found");
                        return;
                    }

                    studentId = result.getInt("student_id");
                }
            }

            // Lock Course and Get Capacity
            String courseSQL =
                    "SELECT capacity FROM Courses " +
                    "WHERE course_id = ? FOR UPDATE";

            int capacity;

            try (
                    PreparedStatement statement =
                            connection.prepareStatement(courseSQL)
            ) {

                statement.setInt(1, courseId);

                try (ResultSet result = statement.executeQuery()) {

                    if (!result.next()) {
                        connection.rollback();
                        output.println("ERROR|Course not found");
                        return;
                    }

                    capacity = result.getInt("capacity");
                }
            }

            // Check Previous Registration
            String checkSQL =
                    "SELECT enrollment_id, status FROM Enrollments " +
                    "WHERE student_id = ? AND course_id = ? FOR UPDATE";

            int enrollmentId = 0;
            String oldStatus = null;

            try (
                    PreparedStatement statement =
                            connection.prepareStatement(checkSQL)
            ) {

                statement.setInt(1, studentId);
                statement.setInt(2, courseId);

                try (ResultSet result = statement.executeQuery()) {

                    if (result.next()) {
                        enrollmentId =
                                result.getInt("enrollment_id");

                        oldStatus = result.getString("status");
                    }
                }
            }

            // Prevent Duplicate Active Registration
            if (oldStatus != null
                    && oldStatus.trim().equalsIgnoreCase("Enrolled")) {

                connection.rollback();

                output.println(
                        "ERROR|You are already registered in this course"
                );

                return;
            }

            // Check Course Capacity
            String countSQL =
                    "SELECT COUNT(*) FROM Enrollments " +
                    "WHERE course_id = ? AND status = 'Enrolled'";

            int enrolledCount;

            try (
                    PreparedStatement statement =
                            connection.prepareStatement(countSQL)
            ) {

                statement.setInt(1, courseId);

                try (ResultSet result = statement.executeQuery()) {

                    result.next();
                    enrolledCount = result.getInt(1);
                }
            }

            if (enrolledCount >= capacity) {

                connection.rollback();

                output.println("ERROR|Course is full");

                return;
            }

            // Reactivate Dropped Registration
            if (oldStatus != null
                    && oldStatus.trim().equalsIgnoreCase("Dropped")) {

                String updateSQL =
                        "UPDATE Enrollments " +
                        "SET status = 'Enrolled', " +
                        "enrollment_date = SYSDATE " +
                        "WHERE enrollment_id = ?";

                try (
                        PreparedStatement statement =
                                connection.prepareStatement(updateSQL)
                ) {

                    statement.setInt(1, enrollmentId);
                    statement.executeUpdate();
                }

            } else if (oldStatus == null) {

                // Create New Registration
                synchronized (ClientHandler.class) {

                    String idSQL =
                            "SELECT NVL(MAX(enrollment_id), 0) + 1 " +
                            "FROM Enrollments";

                    int newEnrollmentId;

                    try (
                            PreparedStatement statement =
                                    connection.prepareStatement(idSQL);

                            ResultSet result = statement.executeQuery()
                    ) {

                        result.next();
                        newEnrollmentId = result.getInt(1);
                    }

                    String insertSQL =
                            "INSERT INTO Enrollments " +
                            "(enrollment_id, student_id, course_id, " +
                            "enrollment_date, status) " +
                            "VALUES (?, ?, ?, SYSDATE, 'Enrolled')";

                    try (
                            PreparedStatement statement =
                                    connection.prepareStatement(insertSQL)
                    ) {

                        statement.setInt(1, newEnrollmentId);
                        statement.setInt(2, studentId);
                        statement.setInt(3, courseId);

                        statement.executeUpdate();
                    }
                }

            } else {

                connection.rollback();

                output.println(
                        "ERROR|This registration cannot be activated"
                );

                return;
            }

            connection.commit();

            output.println(
                    "SUCCESS|Course registered successfully"
            );

        } catch (Exception ex) {

            connection.rollback();
            throw ex;
        }
    }

    // Get Student Registered Courses
    private void getRegisteredCourses(
            Connection connection,
            int userId,
            PrintWriter output) throws SQLException {

        String sql =
                "SELECT c.course_id, c.course_name, " +
                "TO_CHAR(e.enrollment_date, 'YYYY-MM-DD HH24:MI') " +
                "AS registration_date, e.status " +
                "FROM Students s " +
                "JOIN Enrollments e ON s.student_id = e.student_id " +
                "JOIN Courses c ON e.course_id = c.course_id " +
                "WHERE s.user_id = ? " +
                "ORDER BY e.enrollment_date DESC";

        StringBuilder data = new StringBuilder();

        try (
                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setInt(1, userId);

            try (ResultSet result = statement.executeQuery()) {

                while (result.next()) {

                    if (data.length() > 0) {
                        data.append(";");
                    }

                    data.append(result.getInt("course_id"))
                            .append(",")
                            .append(encode(result.getString("course_name")))
                            .append(",")
                            .append(encode(result.getString("registration_date")))
                            .append(",")
                            .append(encode(result.getString("status")));
                }
            }
        }

        output.println(
                "REGISTERED_COURSES_SUCCESS|" + data
        );
    }

    // Drop Student Course
    private void dropCourse(
            Connection connection,
            int userId,
            int courseId,
            PrintWriter output) throws Exception {

        connection.setAutoCommit(false);

        try {

            // Get Student ID
            String studentSQL =
                    "SELECT student_id FROM Students WHERE user_id = ?";

            int studentId;

            try (
                    PreparedStatement statement =
                            connection.prepareStatement(studentSQL)
            ) {

                statement.setInt(1, userId);

                try (ResultSet result = statement.executeQuery()) {

                    if (!result.next()) {
                        connection.rollback();
                        output.println("ERROR|Student profile not found");
                        return;
                    }

                    studentId = result.getInt("student_id");
                }
            }

            // Lock Course
            String courseSQL =
                    "SELECT course_id FROM Courses " +
                    "WHERE course_id = ? FOR UPDATE";

            try (
                    PreparedStatement statement =
                            connection.prepareStatement(courseSQL)
            ) {

                statement.setInt(1, courseId);

                try (ResultSet result = statement.executeQuery()) {

                    if (!result.next()) {
                        connection.rollback();
                        output.println("ERROR|Course not found");
                        return;
                    }
                }
            }

            // Update Registration Status
            String dropSQL =
                    "UPDATE Enrollments " +
                    "SET status = 'Dropped' " +
                    "WHERE student_id = ? " +
                    "AND course_id = ? " +
                    "AND status = 'Enrolled'";

            int rows;

            try (
                    PreparedStatement statement =
                            connection.prepareStatement(dropSQL)
            ) {

                statement.setInt(1, studentId);
                statement.setInt(2, courseId);

                rows = statement.executeUpdate();
            }

            if (rows == 0) {

                connection.rollback();

                output.println(
                        "ERROR|No active registration found for this course"
                );

                return;
            }

            connection.commit();

            output.println(
                    "SUCCESS|Course dropped successfully"
            );

        } catch (Exception ex) {

            connection.rollback();
            throw ex;
        }
    }

    // Get Student Grades
    private void getGrades(
            Connection connection,
            int userId,
            PrintWriter output) throws SQLException {

        String sql =
                "SELECT c.course_id, c.course_name, " +
                "g.grade AS student_grade, " +
                "g.remarks AS grade_remarks, " +
                "e.status " +
                "FROM Students s " +
                "JOIN Enrollments e ON s.student_id = e.student_id " +
                "JOIN Courses c ON e.course_id = c.course_id " +
                "LEFT JOIN Grades g ON e.enrollment_id = g.enrollment_id " +
                "WHERE s.user_id = ? " +
                "ORDER BY c.course_name";

        StringBuilder data = new StringBuilder();

        try (
                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setInt(1, userId);

            try (ResultSet result = statement.executeQuery()) {

                while (result.next()) {

                    if (data.length() > 0) {
                        data.append(";");
                    }

                    data.append(result.getInt("course_id"))
                            .append(",")
                            .append(encode(result.getString("course_name")))
                            .append(",")
                            .append(encode(result.getString("student_grade")))
                            .append(",")
                            .append(encode(result.getString("grade_remarks")))
                            .append(",")
                            .append(encode(result.getString("status")));
                }
            }
        }

        output.println("GRADES_SUCCESS|" + data);
    }

    // Get Student Profile
    private void getStudentProfile(
            Connection connection,
            int userId,
            PrintWriter output) throws SQLException {

        String sql =
                "SELECT s.student_id, u.full_name, u.username, " +
                "u.email, s.department, s.academic_year " +
                "FROM Students s " +
                "JOIN Users u ON s.user_id = u.user_id " +
                "WHERE s.user_id = ?";

        try (
                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setInt(1, userId);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {

                    output.println(
                            "PROFILE_SUCCESS|" +
                            result.getInt("student_id") + "," +
                            encode(result.getString("full_name")) + "," +
                            encode(result.getString("username")) + "," +
                            encode(result.getString("email")) + "," +
                            encode(result.getString("department")) + "," +
                            encode(result.getString("academic_year"))
                    );

                } else {

                    output.println("ERROR|Student profile not found");
                }
            }
        }
    }

    // Handle Instructor Requests
    private void handleInstructorRequest(
            String message,
            PrintWriter output) {

        String[] parts = message.split("\\|", -1);

        if (parts.length < 3) {
            output.println("ERROR|Invalid instructor request");
            return;
        }

        try (
                Connection connection =
                        DatabaseConnection.getConnection()
        ) {

            // Verify Instructor Account
            String authSQL =
                    "SELECT user_id FROM Users " +
                    "WHERE username = ? " +
                    "AND password_hash = ? " +
                    "AND role = 'Instructor'";

            int userId;

            try (
                    PreparedStatement statement =
                            connection.prepareStatement(authSQL)
            ) {

                statement.setString(1, decode(parts[1]));
                statement.setString(2, decode(parts[2]));

                try (ResultSet result = statement.executeQuery()) {

                    if (!result.next()) {
                        output.println(
                                "ERROR|Instructor access denied"
                        );
                        return;
                    }

                    userId = result.getInt("user_id");
                }
            }

            // Instructor Requests
            if (parts[0].equals("INSTRUCTOR_GET_COURSES")
                    && parts.length == 3) {

                getInstructorCourses(
                        connection,
                        userId,
                        output
                );

            } else if (parts[0].equals("INSTRUCTOR_GET_STUDENTS")
                    && parts.length == 4) {

                int courseId = Integer.parseInt(parts[3]);

                getInstructorStudents(
                        connection,
                        userId,
                        courseId,
                        output
                );

            } else if (parts[0].equals("INSTRUCTOR_GET_GRADE")
                    && parts.length == 5) {

                int courseId = Integer.parseInt(parts[3]);
                int studentId = Integer.parseInt(parts[4]);

                getExistingGrade(
                        connection,
                        userId,
                        courseId,
                        studentId,
                        output
                );

            } else if (parts[0].equals("INSTRUCTOR_SAVE_GRADE")
                    && parts.length == 7) {

                int courseId = Integer.parseInt(parts[3]);
                int studentId = Integer.parseInt(parts[4]);
                double grade = Double.parseDouble(parts[5]);
                String remarks = decode(parts[6]);

                if (!Double.isFinite(grade)
                        || grade < 0
                        || grade > 100) {

                    output.println(
                            "ERROR|Grade must be between 0 and 100"
                    );

                    return;
                }

                saveInstructorGrade(
                        connection,
                        userId,
                        courseId,
                        studentId,
                        grade,
                        remarks,
                        output
                );

            } else {

                output.println("ERROR|Invalid instructor request");
            }

        } catch (Exception ex) {

            output.println("ERROR|Instructor operation failed");

            System.out.println(
                    "Instructor request error: " + ex.getMessage()
            );

            ex.printStackTrace();
        }
    }

    // Get Courses Assigned to Instructor
    private void getInstructorCourses(
            Connection connection,
            int userId,
            PrintWriter output) throws SQLException {

        String sql =
                "SELECT c.course_id, c.course_name, " +
                "c.description, c.capacity " +
                "FROM Instructors i " +
                "JOIN Courses c ON i.instructor_id = c.instructor_id " +
                "WHERE i.user_id = ? " +
                "ORDER BY c.course_id";

        StringBuilder data = new StringBuilder();

        try (
                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setInt(1, userId);

            try (ResultSet result = statement.executeQuery()) {

                while (result.next()) {

                    if (data.length() > 0) {
                        data.append(";");
                    }

                    data.append(result.getInt("course_id"))
                            .append(",")
                            .append(encode(result.getString("course_name")))
                            .append(",")
                            .append(encode(result.getString("description")))
                            .append(",")
                            .append(result.getInt("capacity"));
                }
            }
        }

        output.println(
                "INSTRUCTOR_COURSES_SUCCESS|" + data
        );
    }

    // Get Students Registered in Instructor Course
    private void getInstructorStudents(
            Connection connection,
            int userId,
            int courseId,
            PrintWriter output) throws SQLException {

        String sql =
                "SELECT s.student_id, u.full_name, u.email, e.status " +
                "FROM Instructors i " +
                "JOIN Courses c ON i.instructor_id = c.instructor_id " +
                "JOIN Enrollments e ON c.course_id = e.course_id " +
                "JOIN Students s ON e.student_id = s.student_id " +
                "JOIN Users u ON s.user_id = u.user_id " +
                "WHERE i.user_id = ? " +
                "AND c.course_id = ? " +
                "AND e.status = 'Enrolled' " +
                "ORDER BY u.full_name";

        StringBuilder data = new StringBuilder();

        try (
                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setInt(1, userId);
            statement.setInt(2, courseId);

            try (ResultSet result = statement.executeQuery()) {

                while (result.next()) {

                    if (data.length() > 0) {
                        data.append(";");
                    }

                    data.append(result.getInt("student_id"))
                            .append(",")
                            .append(encode(result.getString("full_name")))
                            .append(",")
                            .append(encode(result.getString("email")))
                            .append(",")
                            .append(encode(result.getString("status")));
                }
            }
        }

        output.println(
                "INSTRUCTOR_STUDENTS_SUCCESS|" + data
        );
    }

    // Get Existing Student Grade
    private void getExistingGrade(
            Connection connection,
            int userId,
            int courseId,
            int studentId,
            PrintWriter output) throws SQLException {

        String sql =
                "SELECT g.grade, g.remarks " +
                "FROM Instructors i " +
                "JOIN Courses c ON i.instructor_id = c.instructor_id " +
                "JOIN Enrollments e ON c.course_id = e.course_id " +
                "LEFT JOIN Grades g ON e.enrollment_id = g.enrollment_id " +
                "WHERE i.user_id = ? " +
                "AND c.course_id = ? " +
                "AND e.student_id = ? " +
                "AND e.status = 'Enrolled'";

        try (
                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setInt(1, userId);
            statement.setInt(2, courseId);
            statement.setInt(3, studentId);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {

                    output.println(
                            "INSTRUCTOR_GRADE_SUCCESS|" +
                            encode(result.getString("grade")) + "," +
                            encode(result.getString("remarks"))
                    );

                } else {

                    output.println(
                            "ERROR|Student is not registered in your course"
                    );
                }
            }
        }
    }

    // Save or Update Student Grade
    private void saveInstructorGrade(
            Connection connection,
            int userId,
            int courseId,
            int studentId,
            double grade,
            String remarks,
            PrintWriter output) throws Exception {

        connection.setAutoCommit(false);

        try {

            // Step 1: Get Instructor ID
            String instructorSQL =
                    "SELECT instructor_id " +
                    "FROM Instructors " +
                    "WHERE user_id = ?";

            int instructorId;

            try (
                    PreparedStatement statement =
                            connection.prepareStatement(instructorSQL)
            ) {

                statement.setInt(1, userId);

                try (ResultSet result = statement.executeQuery()) {

                    if (!result.next()) {

                        connection.rollback();

                        output.println(
                                "ERROR|Instructor profile not found"
                        );

                        return;
                    }

                    instructorId =
                            result.getInt("instructor_id");
                }
            }

            // Step 2: Verify Course Belongs to Instructor
            String courseSQL =
                    "SELECT course_id " +
                    "FROM Courses " +
                    "WHERE course_id = ? " +
                    "AND instructor_id = ?";

            boolean ownsCourse;

            try (
                    PreparedStatement statement =
                            connection.prepareStatement(courseSQL)
            ) {

                statement.setInt(1, courseId);
                statement.setInt(2, instructorId);

                try (ResultSet result = statement.executeQuery()) {

                    ownsCourse = result.next();
                }
            }

            if (!ownsCourse) {

                connection.rollback();

                output.println(
                        "ERROR|This course is not assigned to you"
                );

                return;
            }

            // Step 3: Find and Lock Student Enrollment
            // This query uses one table only, without JOIN.
            String enrollmentSQL =
                    "SELECT enrollment_id " +
                    "FROM Enrollments " +
                    "WHERE course_id = ? " +
                    "AND student_id = ? " +
                    "AND status = 'Enrolled' " +
                    "FOR UPDATE";

            int enrollmentId;

            try (
                    PreparedStatement statement =
                            connection.prepareStatement(enrollmentSQL)
            ) {

                statement.setInt(1, courseId);
                statement.setInt(2, studentId);

                try (ResultSet result = statement.executeQuery()) {

                    if (!result.next()) {

                        connection.rollback();

                        output.println(
                                "ERROR|Student is not registered in your course"
                        );

                        return;
                    }

                    enrollmentId =
                            result.getInt("enrollment_id");
                }
            }

            // Step 4: Update Existing Grade
            String updateSQL =
                    "UPDATE Grades " +
                    "SET grade = ?, remarks = ? " +
                    "WHERE enrollment_id = ?";

            int rows;

            try (
                    PreparedStatement statement =
                            connection.prepareStatement(updateSQL)
            ) {

                statement.setDouble(1, grade);
                statement.setString(2, remarks);
                statement.setInt(3, enrollmentId);

                rows = statement.executeUpdate();
            }

            // Step 5: Insert Grade Only If It Does Not Exist
            if (rows == 0) {

                synchronized (ClientHandler.class) {

                    String idSQL =
                            "SELECT NVL(MAX(grade_id), 0) + 1 " +
                            "FROM Grades";

                    int gradeId;

                    try (
                            PreparedStatement statement =
                                    connection.prepareStatement(idSQL);

                            ResultSet result = statement.executeQuery()
                    ) {

                        result.next();
                        gradeId = result.getInt(1);
                    }

                    String insertSQL =
                            "INSERT INTO Grades " +
                            "(grade_id, enrollment_id, grade, remarks) " +
                            "VALUES (?, ?, ?, ?)";

                    try (
                            PreparedStatement statement =
                                    connection.prepareStatement(insertSQL)
                    ) {

                        statement.setInt(1, gradeId);
                        statement.setInt(2, enrollmentId);
                        statement.setDouble(3, grade);
                        statement.setString(4, remarks);

                        statement.executeUpdate();
                    }
                }
            }

            connection.commit();

            output.println(
                    "SUCCESS|Grade saved successfully"
            );

        } catch (Exception ex) {

            try {
                connection.rollback();
            } catch (SQLException rollbackError) {
                ex.addSuppressed(rollbackError);
            }

            throw ex;
        }
    }

    // Handle Admin Requests
    private void handleAdminRequest(
            String message,
            PrintWriter output) {

        String[] parts = message.split("\\|", -1);

        if (parts.length < 3) {
            output.println("ERROR|Invalid request");
            return;
        }

        try (
                Connection connection =
                        DatabaseConnection.getConnection()
        ) {

            // Verify Admin Account
            String authSQL =
                    "SELECT user_id FROM Users " +
                    "WHERE username = ? " +
                    "AND password_hash = ? " +
                    "AND role = 'Admin'";

            try (
                    PreparedStatement auth =
                            connection.prepareStatement(authSQL)
            ) {

                auth.setString(1, decode(parts[1]));
                auth.setString(2, decode(parts[2]));

                try (ResultSet result = auth.executeQuery()) {

                    if (!result.next()) {
                        output.println("ERROR|Admin access denied");
                        return;
                    }
                }
            }

            // Admin Operations
            switch (parts[0]) {

                case "ADMIN_GET_USERS":
                    getUsers(connection, output);
                    break;

                case "ADMIN_ADD_USER":
                    addUser(connection, parts, output);
                    break;

                case "ADMIN_UPDATE_USER":
                    updateUser(connection, parts, output);
                    break;

                case "ADMIN_DELETE_USER":
                    deleteUser(connection, parts, output);
                    break;

                case "ADMIN_GET_COURSES":
                    getCourses(connection, output);
                    break;

                case "ADMIN_ADD_COURSE":
                    addCourse(connection, parts, output);
                    break;

                case "ADMIN_UPDATE_COURSE":
                    updateCourse(connection, parts, output);
                    break;

                case "ADMIN_DELETE_COURSE":
                    deleteCourse(connection, parts, output);
                    break;

                case "ADMIN_GET_REPORTS":
                    getReports(connection, output);
                    break;

                default:
                    output.println("ERROR|Unknown admin request");
            }

        } catch (Exception ex) {

            output.println("ERROR|Database operation failed");

            System.out.println(
                    "Admin request error: " + ex.getMessage()
            );

            ex.printStackTrace();
        }
    }

    // Get All Users
    private void getUsers(
            Connection connection,
            PrintWriter output) throws SQLException {

        String sql =
                "SELECT user_id, username, full_name, email, role " +
                "FROM Users ORDER BY user_id";

        StringBuilder data = new StringBuilder();

        try (
                PreparedStatement statement =
                        connection.prepareStatement(sql);

                ResultSet result = statement.executeQuery()
        ) {

            while (result.next()) {

                if (data.length() > 0) {
                    data.append(";");
                }

                data.append(result.getInt("user_id"))
                        .append(",")
                        .append(encode(result.getString("username")))
                        .append(",")
                        .append(encode(result.getString("full_name")))
                        .append(",")
                        .append(encode(result.getString("email")))
                        .append(",")
                        .append(encode(result.getString("role")));
            }
        }

        output.println("USERS_SUCCESS|" + data);
    }

    // Add User
    private void addUser(
            Connection connection,
            String[] parts,
            PrintWriter output) throws Exception {

        if (parts.length != 8) {
            output.println("ERROR|Invalid user information");
            return;
        }

        String username = decode(parts[3]);
        String password = decode(parts[4]);
        String fullName = decode(parts[5]);
        String email = decode(parts[6]);
        String role = decode(parts[7]);

        if (username.isBlank()
                || password.isBlank()
                || fullName.isBlank()) {

            output.println("ERROR|Required fields are missing");
            return;
        }

        if (!role.equals("Student")
                && !role.equals("Instructor")
                && !role.equals("Admin")) {

            output.println("ERROR|Invalid role");
            return;
        }

        String idSQL =
                "SELECT NVL(MAX(user_id), 0) + 1 FROM Users";

        int newId;

        try (
                PreparedStatement statement =
                        connection.prepareStatement(idSQL);

                ResultSet result = statement.executeQuery()
        ) {

            result.next();
            newId = result.getInt(1);
        }

        String sql =
                "INSERT INTO Users " +
                "(user_id, username, password_hash, full_name, email, role) " +
                "VALUES (?, ?, ?, ?, ?, ?)";

        try (
                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setInt(1, newId);
            statement.setString(2, username);
            statement.setString(3, password);
            statement.setString(4, fullName);
            statement.setString(5, email);
            statement.setString(6, role);

            statement.executeUpdate();
        }

        output.println("SUCCESS|User added successfully");
    }

    // Update User
    private void updateUser(
            Connection connection,
            String[] parts,
            PrintWriter output) throws Exception {

        if (parts.length != 7) {
            output.println("ERROR|Invalid update information");
            return;
        }

        int id = Integer.parseInt(parts[3]);

        String username = decode(parts[4]);
        String fullName = decode(parts[5]);
        String email = decode(parts[6]);

        if (username.isBlank() || fullName.isBlank()) {

            output.println(
                    "ERROR|Username and name are required"
            );

            return;
        }

        String sql =
                "UPDATE Users SET username = ?, " +
                "full_name = ?, email = ? WHERE user_id = ?";

        try (
                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setString(1, username);
            statement.setString(2, fullName);
            statement.setString(3, email);
            statement.setInt(4, id);

            int rows = statement.executeUpdate();

            if (rows == 0) {
                output.println("ERROR|User not found");
            } else {
                output.println("SUCCESS|User updated successfully");
            }
        }
    }

    // Delete User
    private void deleteUser(
            Connection connection,
            String[] parts,
            PrintWriter output) throws Exception {

        if (parts.length != 4) {
            output.println("ERROR|Invalid delete request");
            return;
        }

        int id = Integer.parseInt(parts[3]);

        String sql =
                "DELETE FROM Users WHERE user_id = ?";

        try (
                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setInt(1, id);

            int rows = statement.executeUpdate();

            if (rows == 0) {
                output.println("ERROR|User not found");
            } else {
                output.println("SUCCESS|User deleted successfully");
            }
        }
    }

    // Get All Courses
    private void getCourses(
            Connection connection,
            PrintWriter output) throws SQLException {

        String sql =
                "SELECT course_id, course_name, description, " +
                "capacity, instructor_id " +
                "FROM Courses ORDER BY course_id";

        StringBuilder data = new StringBuilder();

        try (
                PreparedStatement statement =
                        connection.prepareStatement(sql);

                ResultSet result = statement.executeQuery()
        ) {

            while (result.next()) {

                if (data.length() > 0) {
                    data.append(";");
                }

                data.append(result.getInt("course_id"))
                        .append(",")
                        .append(encode(result.getString("course_name")))
                        .append(",")
                        .append(encode(result.getString("description")))
                        .append(",")
                        .append(result.getInt("capacity"))
                        .append(",")
                        .append(result.getString("instructor_id") == null
                                ? ""
                                : result.getInt("instructor_id"));
            }
        }

        output.println("COURSES_SUCCESS|" + data);
    }

    // Add Course
    private void addCourse(
            Connection connection,
            String[] parts,
            PrintWriter output) throws Exception {

        if (parts.length != 7) {
            output.println("ERROR|Invalid course information");
            return;
        }

        String name = decode(parts[3]);
        String description = decode(parts[4]);
        int capacity = Integer.parseInt(parts[5]);

        if (name.isBlank() || capacity <= 0) {
            output.println("ERROR|Invalid course name or capacity");
            return;
        }

        String sql =
                "INSERT INTO Courses " +
                "(course_id, course_name, description, capacity, instructor_id) " +
                "VALUES ((SELECT NVL(MAX(course_id), 0) + 1 FROM Courses), ?, ?, ?, ?)";

        try (
                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setString(1, name);
            statement.setString(2, description);
            statement.setInt(3, capacity);

            if (parts[6].isBlank() || parts[6].equals("0")) {
                statement.setNull(4, Types.INTEGER);
            } else {
                statement.setInt(4, Integer.parseInt(parts[6]));
            }

            statement.executeUpdate();
        }

        output.println("SUCCESS|Course added successfully");
    }

    // Update Course
    private void updateCourse(
            Connection connection,
            String[] parts,
            PrintWriter output) throws Exception {

        if (parts.length != 8) {
            output.println("ERROR|Invalid course information");
            return;
        }

        int id = Integer.parseInt(parts[3]);
        String name = decode(parts[4]);
        String description = decode(parts[5]);
        int capacity = Integer.parseInt(parts[6]);

        if (name.isBlank() || capacity <= 0) {
            output.println("ERROR|Invalid course name or capacity");
            return;
        }

        String sql =
                "UPDATE Courses SET course_name = ?, " +
                "description = ?, capacity = ?, instructor_id = ? " +
                "WHERE course_id = ?";

        try (
                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setString(1, name);
            statement.setString(2, description);
            statement.setInt(3, capacity);

            if (parts[7].isBlank() || parts[7].equals("0")) {
                statement.setNull(4, Types.INTEGER);
            } else {
                statement.setInt(4, Integer.parseInt(parts[7]));
            }

            statement.setInt(5, id);

            int rows = statement.executeUpdate();

            if (rows == 0) {
                output.println("ERROR|Course not found");
            } else {
                output.println("SUCCESS|Course updated successfully");
            }
        }
    }

    // Delete Course
    private void deleteCourse(
            Connection connection,
            String[] parts,
            PrintWriter output) throws Exception {

        if (parts.length != 4) {
            output.println("ERROR|Invalid delete request");
            return;
        }

        int id = Integer.parseInt(parts[3]);

        String sql =
                "DELETE FROM Courses WHERE course_id = ?";

        try (
                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setInt(1, id);

            int rows = statement.executeUpdate();

            if (rows == 0) {
                output.println("ERROR|Course not found");
            } else {
                output.println("SUCCESS|Course deleted successfully");
            }
        }
    }

    // Get Admin Reports
    private void getReports(
            Connection connection,
            PrintWriter output) throws SQLException {

        String sql =
                "SELECT " +
                "(SELECT COUNT(*) FROM Users WHERE role = 'Student') AS total_students, " +
                "(SELECT COUNT(*) FROM Users WHERE role = 'Instructor') AS total_instructors, " +
                "(SELECT COUNT(*) FROM Courses) AS total_courses, " +
                "(SELECT COUNT(*) FROM Enrollments) AS total_enrollments " +
                "FROM DUAL";

        try (
                PreparedStatement statement =
                        connection.prepareStatement(sql);

                ResultSet result = statement.executeQuery()
        ) {

            if (result.next()) {

                int students = result.getInt("total_students");
                int instructors = result.getInt("total_instructors");
                int courses = result.getInt("total_courses");
                int enrollments = result.getInt("total_enrollments");

                output.println(
                        "REPORTS_SUCCESS|" +
                        students + "," +
                        instructors + "," +
                        courses + "," +
                        enrollments
                );
            }
        }
    }

    // Encode
    private String encode(String value) {

        if (value == null) {
            value = "";
        }

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(
                        value.getBytes(StandardCharsets.UTF_8)
                );
    }

    // Decode
    private String decode(String value) {

        byte[] bytes =
                Base64.getUrlDecoder().decode(value);

        return new String(
                bytes,
                StandardCharsets.UTF_8
        );
    }
}
