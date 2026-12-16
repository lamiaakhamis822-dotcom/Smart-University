# 🎓 Smart University Management System

## 📌 Project Overview
The Smart University Management System is a desktop application developed using Java. It aims to simplify and organize university operations through three main user roles: Admin, Student, and Instructor.

The system provides an efficient way to manage users, courses, student registrations, and grades.

## 🚀 Main Features

### 👨‍💼 Admin
- Add, update, and delete users.
- Manage university courses.
- View system reports.

### 🎓 Student
- Browse available courses.
- Register for courses.
- View registered courses.
- Drop registered courses.
- View grades and remarks.
- View personal profile.

### 👨‍🏫 Instructor
- View assigned courses.
- View students enrolled in courses.
- View and manage student grades.
- Add and update student grades and remarks.

## 🛠️ Technologies Used
- Java 21
- JavaFX
- Maven
- Oracle Database 11g
- JDBC
- Java Sockets (TCP)
- Multithreading

## 🏗️ System Architecture
The project follows a Client-Server Architecture:

1. **Client:** Provides the graphical user interface using JavaFX.
2. **Server:** Receives and processes client requests.
3. **Sockets:** Handle communication between the client and server.
4. **JDBC:** Connects the server to the database.
5. **Oracle Database:** Stores and manages system data.

## 🗄️ Database
The project uses Oracle Database and includes the following main tables:
- Users
- Students
- Instructors
- Courses
- Enrollments
- Grades

## ▶️ How to Run the Project

### Prerequisites
- Java JDK 21
- Maven
- Oracle Database 11g

### 1. Start the Server

Open a terminal inside the project directory and run:

```bash
mvn exec:java "-Dexec.mainClass=com.university.Server"
```

### 2. Run the Client Interface

Open another terminal inside the project directory and run:

```bash
mvn javafx:run
```

**Note:** The JavaFX Maven Plugin and database connection settings must be properly configured before running the application.

## 📁 Project Structure

```text
SmartUniversity/
│
├── src/
│   └── main/
│       └── java/
│           └── com/
│               └── university/
│
├── pom.xml
├── Main.java
└── README.md
```

## 🔐 Security Notes
- Database passwords and login credentials should never be published.
- Connection settings must be configured locally before running the project.

## 🎯 Project Objective
This project was developed as an academic project to apply practical concepts of Java programming, GUI development, database connectivity, network programming, and multithreading.

---

**Smart University Management System – Java Academic Project**
