
package com.university;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Server {

    public static void main(String[] args) {

        ExecutorService threadPool =
                Executors.newCachedThreadPool();

        try (ServerSocket serverSocket = new ServerSocket(5000)) {

            System.out.println("Server started successfully!");
            System.out.println("Waiting for clients...");

            while (true) {

                Socket clientSocket = serverSocket.accept();

                System.out.println("New client connected!");

                threadPool.execute(
                        new ClientHandler(clientSocket)
                );
            }

        } catch (IOException e) {

            System.out.println("Server error: " + e.getMessage());

        } finally {
            threadPool.shutdown();
        }
    }
}
