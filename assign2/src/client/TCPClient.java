package client;

import common.Protocol;
import security.SSLContextManager;

import javax.net.ssl.SSLSocket;
import java.io.*;
import java.util.Scanner;
import java.util.concurrent.atomic.AtomicBoolean;

public class TCPClient {
    private static final int RECONNECT_DELAY_MS = 5000;
    private static final int MAX_RECONNECT_ATTEMPTS = 5;

    private String serverAddress;
    private int serverPort;
    private String username;
    private String token;
    private String currentRoom;
    private final AtomicBoolean running = new AtomicBoolean(true);
    private final Scanner inputScanner = new Scanner(System.in);

    public static void main(String[] args) {
        if (args.length < 2) {
            System.out.println("Usage: java SecureTCPClient <server-address> <port>");
            return;
        }

        String address = args[0];
        int port;
        try {
            port = Integer.parseInt(args[1]);
        } catch (NumberFormatException e) {
            System.out.println("Invalid port number");
            return;
        }

        TCPClient client = new TCPClient(address, port);
        client.start();
    }

    public TCPClient(String serverAddress, int serverPort) {
        this.serverAddress = serverAddress;
        this.serverPort = serverPort;
    }

    /**
     * Start the secure client
     */
    public void start() {
        try {
            // Initialize SSL context for client
            SSLContextManager.initializeClient();

            if (!authenticate()) {
                System.out.println("Authentication failed. Exiting.");
                return;
            }

            // Start main client loop
            runClientLoop();

            // Wait for the client to exit
            while (running.get()) {
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        } catch (Exception e) {
            System.err.println("Error starting secure client: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Authenticate with the server over SSL
     */
    private boolean authenticate() throws Exception {
        Scanner scanner = inputScanner;
        System.out.println("Welcome to the Secure Chat System!");
        System.out.println("1. Login");
        System.out.println("2. Register");
        System.out.print("Choose an option (1/2): ");

        String option = scanner.nextLine();

        if ("1".equals(option)) {
            return login(scanner);
        } else if ("2".equals(option)) {
            return register(scanner);
        } else {
            System.out.println("Invalid option. Please restart the client.");
            return false;
        }
    }

    /**
     * Login to the server via SSL
     */
    private boolean login(Scanner scanner) throws Exception {
        System.out.print("Username: ");
        username = scanner.nextLine();

        System.out.print("Password: ");
        String password = scanner.nextLine();

        SSLSocket sslSocket = SSLContextManager.createClientSocket(serverAddress, serverPort);
        PrintWriter out = new PrintWriter(sslSocket.getOutputStream(), true);
        BufferedReader in = new BufferedReader(new InputStreamReader(sslSocket.getInputStream()));

        System.out.println("Establishing secure connection...");

        // Print SSL connection info
        SSLContextManager.printSSLSessionInfo(sslSocket);

        // Send login command
        out.println(Protocol.formatClientMessage(Protocol.CMD_LOGIN, username, password));

        // Process server response
        String response = in.readLine();
        String[] parts = Protocol.parseMessage(response);

        if (parts.length > 0 && Protocol.RESP_TOKEN.equals(parts[0]) && parts.length > 1) {
            token = parts[1];
            System.out.println("Secure login successful!");
            sslSocket.close();
            return true;
        } else {
            System.out.println("Login failed: " + (parts.length > 1 ? parts[1] : "Unknown error"));
            sslSocket.close();
            return false;
        }
    }

    /**
     * Register a new user via SSL
     */
    private boolean register(Scanner scanner) throws Exception {
        System.out.print("Username: ");
        username = scanner.nextLine();

        System.out.print("Password: ");
        String password = scanner.nextLine();

        SSLSocket sslSocket = SSLContextManager.createClientSocket(serverAddress, serverPort);
        PrintWriter out = new PrintWriter(sslSocket.getOutputStream(), true);
        BufferedReader in = new BufferedReader(new InputStreamReader(sslSocket.getInputStream()));

        System.out.println("Establishing secure connection...");

        // Print SSL connection info
        SSLContextManager.printSSLSessionInfo(sslSocket);

        // Send register command
        out.println(Protocol.formatClientMessage(Protocol.CMD_REGISTER, username, password));

        // Process server response
        String response = in.readLine();
        String[] parts = Protocol.parseMessage(response);

        if (parts.length > 0 && Protocol.RESP_TOKEN.equals(parts[0]) && parts.length > 1) {
            token = parts[1];
            System.out.println("Secure registration successful!");
            sslSocket.close();
            return true;
        } else {
            System.out.println("Registration failed: " + (parts.length > 1 ? parts[1] : "Unknown error"));
            sslSocket.close();
            return false;
        }
    }

    /**
     * Main client loop with SSL reconnection
     */
    private void runClientLoop() {
        Thread clientThread = new Thread(() -> {
            int reconnectAttempts = 0;

            while (running.get()) {
                SSLSocket sslSocket = null;
                try {
                    sslSocket = SSLContextManager.createClientSocket(serverAddress, serverPort);
                    PrintWriter out = new PrintWriter(sslSocket.getOutputStream(), true);
                    BufferedReader in = new BufferedReader(new InputStreamReader(sslSocket.getInputStream()));

                    // Reset reconnect counter on successful connection
                    reconnectAttempts = 0;

                    System.out.println("Establishing secure connection...");

                    // Reconnect with token
                    out.println(Protocol.formatClientMessage(Protocol.CMD_RECONNECT, token));

                    // Check if reconnection was successful
                    String response = in.readLine();
                    String[] parts = Protocol.parseMessage(response);
                    if (parts.length == 0 || !Protocol.RESP_OK.equals(parts[0])) {
                        System.out.println("Secure reconnection failed: " + (parts.length > 1 ? parts[1] : "Unknown error"));
                        running.set(false);
                        return;
                    }

                    System.out.println("Securely connected to the server!");
                    System.out.println("Connection is encrypted with SSL/TLS");

                    // Print SSL session info
                    SSLContextManager.printSSLSessionInfo(sslSocket);

                    printHelp();

                    // Use a flag to coordinate between receiver thread and input loop
                    AtomicBoolean connectionActive = new AtomicBoolean(true);

                    // Start thread to receive messages from server
                    SSLSocket finalSslSocket = sslSocket;
                    Thread receiverThread = Thread.startVirtualThread(() -> {
                        try {
                            String serverMessage;
                            while ((serverMessage = in.readLine()) != null) {
                                processServerMessage(serverMessage);
                            }
                        } catch (IOException e) {
                            connectionActive.set(false);
                            if (running.get()) {
                                System.out.println("\nSecure connection to server lost. Attempting to reconnect...");
                            }
                        }
                    });

                    // Main input loop
                    while (running.get() && connectionActive.get()) {
                        String userInput = inputScanner.nextLine();
                        if (!processUserInput(userInput, out)) {
                            break;
                        }
                    }

                    // Wait for receiver thread to finish
                    receiverThread.join();

                } catch (Exception e) {
                    if (running.get()) {
                        reconnectAttempts++;
                        if (reconnectAttempts > MAX_RECONNECT_ATTEMPTS) {
                            System.out.println("Failed to establish secure connection after " + MAX_RECONNECT_ATTEMPTS + " attempts. Exiting.");
                            running.set(false);
                        } else {
                            System.out.println("Secure connection error: " + e.getMessage());
                            System.out.println("Attempting to reconnect securely in " + (RECONNECT_DELAY_MS / 1000) + " seconds... (Attempt " + reconnectAttempts + "/" + MAX_RECONNECT_ATTEMPTS + ")");
                            try {
                                Thread.sleep(RECONNECT_DELAY_MS);
                            } catch (InterruptedException ie) {
                                Thread.currentThread().interrupt();
                            }
                        }
                    }
                } finally {
                    if (sslSocket != null && !sslSocket.isClosed()) {
                        try {
                            sslSocket.close();
                        } catch (IOException e) {
                            System.err.println("Error closing SSL socket: " + e.getMessage());
                        }
                    }
                }
            }
        });
        clientThread.start();
    }

    /**
     * Process messages from the server
     */
    private void processServerMessage(String message) {
        String[] parts = Protocol.parseMessage(message);
        if (parts.length == 0) {
            return;
        }

        String type = parts[0];

        switch (type) {
            case Protocol.RESP_ROOM_MESSAGE:
                if (parts.length >= 3) {
                    String roomName = parts[1];
                    String roomMessage = parts[2];
                    System.out.println("[" + roomName + "] " + roomMessage);
                }
                break;

            case Protocol.RESP_ROOM_JOIN:
                if (parts.length >= 3) {
                    String roomName = parts[1];
                    String user = parts[2];
                    System.out.println("[" + roomName + "] " + user + " entered the room");
                }
                break;

            case Protocol.RESP_ROOM_LEAVE:
                if (parts.length >= 3) {
                    String roomName = parts[1];
                    String user = parts[2];
                    System.out.println("[" + roomName + "] " + user + " left the room");
                }
                break;

            case Protocol.RESP_ROOM_LIST:
                if (parts.length >= 2) {
                    System.out.println("Available rooms:");
                    String[] rooms = parts[1].split(",");
                    for (String room : rooms) {
                        System.out.println("- " + room);
                    }
                }
                break;

            case Protocol.RESP_ERROR:
                if (parts.length >= 2) {
                    System.out.println("Error: " + parts[1]);
                }
                break;

            case Protocol.RESP_OK:
                if (parts.length >= 2) {
                    System.out.println("Server: " + parts[1]);
                }
                break;

            default:
                //System.out.println("Unknown server message: " + message);
                break;
        }
    }

    /**
     * Process user input commands
     */
    private boolean processUserInput(String input, PrintWriter out) {
        if (input == null || input.trim().isEmpty()) {
            return true;
        }

        String[] parts = input.trim().split("\\s+", 2);
        String command = parts[0].toLowerCase();

        switch (command) {
            case "/join":
                if (parts.length < 2) {
                    System.out.println("Usage: /join <room-name>");
                    return true;
                }
                currentRoom = parts[1];
                out.println(Protocol.formatClientMessage(Protocol.CMD_JOIN_ROOM, currentRoom));
                return true;

            case "/create_ai":
                if (parts.length < 2) {
                    System.out.println("Usage: /create_ai <room-name> <prompt>");
                    return true;
                }
                String[] aiParts = parts[1].split("\\s+", 2);
                if (aiParts.length < 2) {
                    System.out.println("Usage: /create_ai <room-name> <prompt>");
                    return true;
                }
                currentRoom = aiParts[0];
                String prompt = aiParts[1];
                out.println(Protocol.formatClientMessage(Protocol.CMD_CREATE_AI_ROOM, currentRoom, prompt));
                return true;

            case "/leave":
                currentRoom = null;
                out.println(Protocol.formatClientMessage(Protocol.CMD_LEAVE_ROOM));
                return true;

            case "/list":
                out.println(Protocol.formatClientMessage(Protocol.CMD_LIST_ROOMS));
                return true;

            case "/exit":
                out.println(Protocol.formatClientMessage(Protocol.CMD_EXIT));
                running.set(false);
                return false;

            case "/help":
                printHelp();
                return true;

            default:
                // Treat as a message
                if (currentRoom == null) {
                    System.out.println("You're not in a room. Join a room first with /join <room-name>");
                } else {
                    out.println(Protocol.formatClientMessage(Protocol.CMD_MESSAGE, input));
                }
                return true;
        }
    }

    /**
     * Print help message
     */
    private void printHelp() {
        System.out.println("\n🔒 Secure Chat Client - All communications are encrypted with SSL/TLS");
        System.out.println("Available commands:");
        System.out.println("/join <room-name> - Join a chat room");
        System.out.println("/create_ai <room-name> <prompt> - Create an AI room with a prompt");
        System.out.println("/leave - Leave the current room");
        System.out.println("/list - List available rooms");
        System.out.println("/exit - Exit the chat client");
        System.out.println("/help - Display this help message");
        System.out.println("Just type a message to send it to the current room\n");
    }
}