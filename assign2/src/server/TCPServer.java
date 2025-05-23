package server;

import ai.OllamaService;
import authentication.Authentication;

import java.io.*;
import java.net.*;

import security.SSLContextManager;

import javax.net.ssl.SSLServerSocket;
import javax.net.ssl.SSLServerSocketFactory;
import javax.net.ssl.SSLSocket;

public class TCPServer {
    private static final int DEFAULT_PORT = 8888;
    private static final String DEFAULT_KEYSTORE = "server.jks";
    private static final String DEFAULT_KEYSTORE_PASSWORD = "chatserver123";
    private static boolean ollamaAvailable = false;

    public static void main(String[] args) {
        // Parse command line arguments
        int port = DEFAULT_PORT;
        String keystorePath = DEFAULT_KEYSTORE;
        String keystorePassword = DEFAULT_KEYSTORE_PASSWORD;
        if (args.length >= 1) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                System.err.println("Invalid port number. Using default port " + DEFAULT_PORT);
            }
        }

        if (args.length >= 2) {
            keystorePath = args[1];
        }
        if (args.length >= 3) {
            keystorePassword = args[2];
        }
        System.out.println("Starting Secure Chat Server...");
        System.out.println("Port: " + port);
        System.out.println("Keystore: " + keystorePath);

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
        try {
            // Initialize SSL context
            SSLContextManager.initialize(keystorePath, keystorePassword);

            // Create SSL server socket
            SSLServerSocketFactory sslServerSocketFactory = SSLContextManager.getServerSocketFactory();
            SSLServerSocket sslServerSocket = (SSLServerSocket) sslServerSocketFactory.createServerSocket(port);

            // Configure SSL parameters
            configureSslServerSocket(sslServerSocket);

            System.out.println("Secure chat server running on port " + port + " with SSL/TLS encryption");
            System.out.println("Enabled cipher suites:");
            for (String suite : sslServerSocket.getEnabledCipherSuites()) {
                System.out.println("  " + suite);
            }
            System.out.println("Enabled protocols:");
            for (String protocol : sslServerSocket.getEnabledProtocols()) {
                System.out.println("  " + protocol);
            }

            // Accept client connections
            while (true) {
                try {
                    SSLSocket clientSocket = (SSLSocket) sslServerSocket.accept();
                    System.out.println("New secure connection from: " + clientSocket.getInetAddress());

                    // Create and start client handler using virtual threads
                    ClientHandler handler = new ClientHandler(clientSocket);
                    handler.start();
                } catch (IOException e) {
                    System.err.println("Error accepting client connection: " + e.getMessage());
                }
            }
        } catch (Exception e) {
            System.err.println("Failed to start secure server: " + e.getMessage());
            e.printStackTrace();

            // Fallback instructions
            System.err.println("\nTo generate a keystore, run:");
            System.err.println("keytool -genkeypair -alias chatserver -keyalg RSA -keysize 2048 " +
                    "-validity 365 -keystore " + keystorePath + " -storepass " + keystorePassword +
                    " -keypass " + keystorePassword +
                    " -dname \"CN=localhost, OU=ChatServer, O=YourOrg, L=YourCity, ST=YourState, C=US\"");
        }
    }

    /**
     * Configure SSL server socket with secure settings
     */
    private static void configureSslServerSocket(SSLServerSocket sslServerSocket) {
        // Enable only secure protocols (TLS 1.2 and above)
        String[] supportedProtocols = sslServerSocket.getSupportedProtocols();
        String[] enabledProtocols = filterSecureProtocols(supportedProtocols);
        sslServerSocket.setEnabledProtocols(enabledProtocols);

        // Enable only secure cipher suites
        String[] supportedCipherSuites = sslServerSocket.getSupportedCipherSuites();
        String[] enabledCipherSuites = filterSecureCipherSuites(supportedCipherSuites);
        sslServerSocket.setEnabledCipherSuites(enabledCipherSuites);

        // Require client authentication (optional - can be disabled for simpler setup)
        sslServerSocket.setNeedClientAuth(false);
        sslServerSocket.setWantClientAuth(false);
    }

    /**
     * Filter to only secure protocols (TLS 1.2+)
     */
    private static String[] filterSecureProtocols(String[] supportedProtocols) {
        return java.util.Arrays.stream(supportedProtocols)
                .filter(protocol -> protocol.equals("TLSv1.2") || protocol.equals("TLSv1.3"))
                .toArray(String[]::new);
    }

    /**
     * Filter to only secure cipher suites (exclude weak ciphers)
     */
    private static String[] filterSecureCipherSuites(String[] supportedCipherSuites) {
        return java.util.Arrays.stream(supportedCipherSuites)
                .filter(cipher -> !cipher.contains("NULL") &&
                        !cipher.contains("EXPORT") &&
                        !cipher.contains("DES") &&
                        !cipher.contains("MD5") &&
                        !cipher.contains("PSK") &&
                        !cipher.contains("SRP") &&
                        !cipher.contains("KRB5") &&
                        !cipher.contains("RC4"))
                .toArray(String[]::new);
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