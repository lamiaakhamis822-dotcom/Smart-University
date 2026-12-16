
package com.university;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

public class TestClient {

    public static void main(String[] args) {

        try (
            Socket socket = new Socket("localhost", 5000);

            BufferedReader input = new BufferedReader(
                new InputStreamReader(socket.getInputStream()));

            PrintWriter output = new PrintWriter(
                socket.getOutputStream(), true)
        ) {

            System.out.println("Server: " + input.readLine());

           output.println("LOGIN|doctor1|doctor123|Instructor");
            String response = input.readLine();

            System.out.println("Login Result: " + response);

            output.println("EXIT");

        } catch (Exception e) {
            System.out.println("Client error: " + e.getMessage());
        }
    }
}
