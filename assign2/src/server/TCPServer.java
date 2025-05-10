package server;

import ai.OllamaService;
import authentication.Authentication;

import java.io.*;
import java.net.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class TCPServer {
    private static final int DEFAULT_PORT = 8888;
    private static boolean ollamaAvailable = false;

    public static void main(String[] args) {
        // Parse command line arguments
        int port = DEFAULT_PORT;
        if (args.length >= 1) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                System.err.println("Invalid port number. Using default port " + DEFAULT_PORT);
            }
        }

        // Check if Ollama is available
        ollamaAvailable = OllamaService.getInstance().isAvailable();
        if (ollamaAvailable) {
            System.out.println("Ollama LLM service is available. AI rooms enabled.");
        } else {
            System.out.println("Ollama LLM service is not available. AI rooms will be disabled.");
        }
        
        // Load or create default users
        createDefaultUsers();

        // Create server socket
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("Chat server running on port " + port);
            
            // Accept client connections
            while (true) {
                try {
                    Socket clientSocket = serverSocket.accept();
                    System.out.println("New connection from: " + clientSocket.getInetAddress());
                    
                    // Create and start client handler using virtual threads
                    ClientHandler handler = new ClientHandler(clientSocket);
                    handler.start();
                } catch (IOException e) {
                    System.err.println("Error accepting client connection: " + e.getMessage());
                }
            }
        } catch (IOException e) {
            System.err.println("Could not listen on port " + port);
            System.err.println(e.getMessage());
        }
    }
    
    /**
     * Create default users for testing
     */
    private static void createDefaultUsers() {
        // Register some test users if they don't exist
        Authentication.register("alice", "password1");
        Authentication.register("bob", "password2");
        Authentication.register("charlie", "password3");
        System.out.println("Default users registered: alice, bob, charlie");
    }
    
    /**
     * Check if Ollama service is available
     */
    public static boolean isOllamaAvailable() {
        return ollamaAvailable;
    }
}