package server;

import ai.OllamaService;
import authentication.Authentication;
import authentication.TokenManager;
import chat_room.ChatRoom;
import common.Protocol;
import security.SSLContextManager;

import javax.net.ssl.SSLSocket;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.util.Collection;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Secure client handler using SSL/TLS sockets
 * This is essentially the same as ClientHandler but with SSL socket support
 */
public class ClientHandler {
    private final SSLSocket sslSocket;
    private PrintWriter out;
    private BufferedReader in;
    private String username;
    private String token;
    private ChatRoom currentRoom;
    private final ReentrantLock roomLock = new ReentrantLock();
    private boolean connected = true;

    public ClientHandler(SSLSocket sslSocket) {
        this.sslSocket = sslSocket;
        try {
            this.out = new PrintWriter(sslSocket.getOutputStream(), true);
            this.in = new BufferedReader(new InputStreamReader(sslSocket.getInputStream()));

            // Print SSL session info for debugging
            SSLContextManager.printSSLSessionInfo(sslSocket);
        } catch (IOException e) {
            System.err.println("Error creating secure client handler: " + e.getMessage());
            connected = false;
        }
    }

    /**
     * Handle client communication on a virtual thread
     */
    public void start() {
        Thread.startVirtualThread(this::handleClient);
    }

    /**
     * Main client handling loop
     */
    private void handleClient() {
        try {
            // Start SSL handshake
            sslSocket.startHandshake();
            System.out.println("SSL handshake completed for client: " + sslSocket.getInetAddress());

            // Initial authentication
            if (!authenticate()) {
                closeConnection();
                return;
            }

            // Main message processing loop
            String inputLine;
            while (connected && (inputLine = in.readLine()) != null) {
                processMessage(inputLine);
            }
        } catch (IOException e) {
            System.err.println("Error handling secure client: " + e.getMessage());
        } finally {
            handleDisconnect();
        }
    }

    /**
     * Process incoming client message
     */
    private void processMessage(String message) {
        String[] parts = Protocol.parseMessage(message);
        if (parts.length == 0) {
            return;
        }

        String command = parts[0];

        try {
            switch (command) {
                case Protocol.CMD_JOIN_ROOM:
                    if (parts.length < 2) {
                        sendError("Room name required");
                        return;
                    }
                    joinRoom(parts[1]);
                    break;

                case Protocol.CMD_CREATE_AI_ROOM:
                    if (parts.length < 3) {
                        sendError("Room name and prompt required");
                        return;
                    }
                    createAiRoom(parts[1], parts[2]);
                    break;

                case Protocol.CMD_LEAVE_ROOM:
                    leaveRoom();
                    break;

                case Protocol.CMD_MESSAGE:
                    if (parts.length < 2) {
                        sendError("Message text required");
                        return;
                    }
                    sendRoomMessage(parts[1]);
                    break;

                case Protocol.CMD_LIST_ROOMS:
                    listRooms();
                    break;

                case Protocol.CMD_EXIT:
                    sendMessage(Protocol.formatServerResponse(Protocol.RESP_OK, "Goodbye!"));
                    closeConnection();
                    break;

                default:
                    sendError("Unknown command: " + command);
                    break;
            }
        } catch (Exception e) {
            sendError("Error processing command: " + e.getMessage());
            System.err.println("Error processing message from " + username + ": " + e.getMessage());
        }
    }

    /**
     * Authenticate the client (login, register, or reconnect with token)
     */
    private boolean authenticate() throws IOException {
        String initialMessage = in.readLine();
        if (initialMessage == null) {
            return false;
        }

        String[] parts = Protocol.parseMessage(initialMessage);
        if (parts.length < 1) {
            sendError("Invalid authentication command");
            return false;
        }

        switch (parts[0]) {
            case Protocol.CMD_LOGIN:
                return handleLogin(parts);

            case Protocol.CMD_REGISTER:
                return handleRegistration(parts);

            case Protocol.CMD_RECONNECT:
                return handleReconnect(parts);

            default:
                sendError("Unknown authentication command");
                return false;
        }
    }

    /**
     * Handle login command
     */
    private boolean handleLogin(String[] parts) {
        if (parts.length < 3) {
            sendError("Username and password required");
            return false;
        }

        String username = parts[1];
        String password = parts[2];

        if (Authentication.authenticate(username, password)) {
            this.username = username;
            this.token = TokenManager.generateToken(username);
            sendMessage(Protocol.formatServerResponse(Protocol.RESP_TOKEN, token));
            System.out.println("User " + username + " authenticated via secure connection");
            return true;
        } else {
            sendError("Invalid username or password");
            return false;
        }
    }

    /**
     * Handle registration command
     */
    private boolean handleRegistration(String[] parts) {
        if (parts.length < 3) {
            sendError("Username and password required");
            return false;
        }

        String username = parts[1];
        String password = parts[2];

        if (Authentication.register(username, password)) {
            this.username = username;
            this.token = TokenManager.generateToken(username);
            sendMessage(Protocol.formatServerResponse(Protocol.RESP_TOKEN, token));
            System.out.println("User " + username + " registered via secure connection");
            return true;
        } else {
            sendError("Username already exists");
            return false;
        }
    }

    /**
     * Handle reconnection with token
     */
    private boolean handleReconnect(String[] parts) {
        if (parts.length < 2) {
            sendError("Token required");
            return false;
        }

        String token = parts[1];
        String username = TokenManager.validateToken(token);

        if (username != null) {
            this.username = username;
            this.token = token;

            // Send OK response FIRST before re-joining room
            sendMessage(Protocol.formatServerResponse(Protocol.RESP_OK, "Securely reconnected as " + username));
            System.out.println("User " + username + " reconnected via secure connection");

            // Re-join previous room if any
            ChatRoom previousRoom = ChatRoomManager.getUserRoom(username);
            if (previousRoom != null) {
                roomLock.lock();
                try {
                    this.currentRoom = previousRoom;
                    previousRoom.addParticipant(username, this);
                } finally {
                    roomLock.unlock();
                }
            }
            return true;
        } else {
            sendError("Invalid or expired token");
            return false;
        }
    }

    /**
     * Join a chat room
     */
    private void joinRoom(String roomName) {
        // Leave current room if any
        leaveRoom();

        // Join new room
        roomLock.lock();
        try {
            ChatRoom room = ChatRoomManager.getOrCreateRoom(roomName);
            room.addParticipant(username, this);
            this.currentRoom = room;
            ChatRoomManager.setUserRoom(username, room);
            sendMessage(Protocol.formatServerResponse(Protocol.RESP_OK, "Joined room: " + roomName));
        } finally {
            roomLock.unlock();
        }
    }

    /**
     * Create and join an AI room
     */
    private void createAiRoom(String roomName, String prompt) {
        // Check if Ollama service is available
        if (!OllamaService.getInstance().isAvailable()) {
            sendError("AI service is not available");
            return;
        }

        // Leave current room if any
        leaveRoom();

        // Create and join AI room
        roomLock.lock();
        try {
            ChatRoom room = ChatRoomManager.getOrCreateAiRoom(roomName, prompt);
            room.addParticipant(username, this);
            this.currentRoom = room;
            ChatRoomManager.setUserRoom(username, room);
            sendRoomMessage(prompt); // send first prompt to the room (the AI)
            sendMessage(Protocol.formatServerResponse(Protocol.RESP_OK, "Created and joined AI room: " + roomName));
        } finally {
            roomLock.unlock();
        }
    }

    /**
     * Leave current room
     */
    private void leaveRoom() {
        roomLock.lock();
        try {
            if (currentRoom != null) {
                currentRoom.removeParticipant(username);
                ChatRoomManager.clearUserRoom(username);
                sendMessage(Protocol.formatServerResponse(Protocol.RESP_OK, "Left room: " + currentRoom.getName()));
                currentRoom = null;
            }
        } finally {
            roomLock.unlock();
        }
    }

    /**
     * Send a message to the current room
     */
    private void sendRoomMessage(String message) {
        roomLock.lock();
        try {
            if (currentRoom == null) {
                sendError("Not in any room");
                return;
            }

            // Send user message to room
            currentRoom.broadcast(username, message);

            // If this is an AI room, send message to AI
            if (currentRoom.isAiRoom()) {
                // Get AI context (includes prompt and chat history)
                String context = currentRoom.getAiContext();

                // Send to Ollama asynchronously
                CompletableFuture<String> responseFuture = OllamaService.getInstance()
                        .generateResponse(context);

                // Handle response when it arrives
                responseFuture.thenAccept(aiResponse -> {
                    roomLock.lock();
                    try {
                        // Check if user is still in the same room
                        if (currentRoom != null && currentRoom.isAiRoom()) {
                            currentRoom.broadcast("Bot", aiResponse);
                        }
                    } finally {
                        roomLock.unlock();
                    }
                });
            }
        } finally {
            roomLock.unlock();
        }
    }

    /**
     * List available rooms
     */
    private void listRooms() {
        Collection<ChatRoom> rooms = ChatRoomManager.getAllRooms();
        StringBuilder roomList = new StringBuilder();

        for (ChatRoom room : rooms) {
            roomList.append(room.getName())
                    .append(" (")
                    .append(room.getParticipantCount())
                    .append(" users)")
                    .append(room.isAiRoom() ? " [AI]" : "")
                    .append(",");
        }

        if (roomList.length() > 0) {
            roomList.setLength(roomList.length() - 1); // Remove trailing comma
        }

        sendMessage(Protocol.formatServerResponse(
                Protocol.RESP_ROOM_LIST,
                roomList.toString()
        ));
    }

    /**
     * Send a message to the client
     */
    public synchronized void sendMessage(String message) {
        if (out != null && connected) {
            out.println(message);
        }
    }

    /**
     * Send an error message to the client
     */
    private void sendError(String errorMessage) {
        sendMessage(Protocol.formatServerResponse(Protocol.RESP_ERROR, errorMessage));
    }

    /**
     * Close the connection
     */
    private void closeConnection() {
        connected = false;
        try {
            if (sslSocket != null && !sslSocket.isClosed()) {
                sslSocket.close();
            }
        } catch (IOException e) {
            System.err.println("Error closing SSL socket: " + e.getMessage());
        }
    }

    /**
     * Handle client disconnect
     */
    private void handleDisconnect() {
        // Leave room but keep user-room mapping for reconnection
        roomLock.lock();
        try {
            if (currentRoom != null) {
                currentRoom.removeParticipant(username);
                // Note: we don't clear the user's room from ChatRoomManager
                // so they can reconnect to the same room
            }
        } finally {
            roomLock.unlock();
        }

        closeConnection();
        System.out.println("Secure client disconnected: " + (username != null ? username : "unknown"));
    }

    /**
     * Get username
     */
    public String getUsername() {
        return username;
    }
}