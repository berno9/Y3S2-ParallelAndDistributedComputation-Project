package chat_room;

import common.Protocol;
import server.ClientHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class ChatRoom {
    private final String name;
    private final boolean isAiRoom;
    private final String aiPrompt;
    private final List<String> history = new ArrayList<>();
    // Map from username to client handler
    private final Map<String, ClientHandler> participants = new ConcurrentHashMap<>();
    // Lock for history access
    private final ReadWriteLock historyLock = new ReentrantReadWriteLock();

    // Constructor for regular room
    public ChatRoom(String name) {
        this.name = name;
        this.isAiRoom = false;
        this.aiPrompt = null;
    }

    // Constructor for AI room
    public ChatRoom(String name, String aiPrompt) {
        this.name = name;
        this.isAiRoom = true;
        this.aiPrompt = aiPrompt;
    }

    public String getName() {
        return name;
    }

    public boolean isAiRoom() {
        return isAiRoom;
    }

    public String getAiPrompt() {
        return aiPrompt;
    }

    /**
     * Broadcast a message to all participants in the room
     */
    public void broadcast(String username, String message) {
        String formattedMessage = (username != null) ? 
            username + ": " + message : 
            message;
        
        // Add to history with lock
        historyLock.writeLock().lock();
        try {
            history.add(formattedMessage);
        } finally {
            historyLock.writeLock().unlock();
        }
        
        // Format as protocol message
        String protocolMessage = Protocol.formatServerResponse(
            Protocol.RESP_ROOM_MESSAGE, 
            name, 
            formattedMessage
        );
        
        // Send to all participants
        for (ClientHandler client : participants.values()) {
            client.sendMessage(protocolMessage);
        }
    }

    /**
     * Add a participant to the room
     */
    public void addParticipant(String username, ClientHandler handler) {
        participants.put(username, handler);
        
        // Notify all participants that someone joined
        String joinMessage = Protocol.formatServerResponse(
            Protocol.RESP_ROOM_JOIN,
            name, 
            username
        );
        
        for (ClientHandler client : participants.values()) {
            client.sendMessage(joinMessage);
        }
        
        // Send room history to new participant
        sendHistoryToParticipant(handler);
    }

    /**
     * Send room history to a specific participant
     */
    public void sendHistoryToParticipant(ClientHandler handler) {
        historyLock.readLock().lock();
        try {
            for (String msg : history) {
                handler.sendMessage(Protocol.formatServerResponse(
                    Protocol.RESP_ROOM_MESSAGE,
                    name,
                    msg
                ));
            }
        } finally {
            historyLock.readLock().unlock();
        }
    }

    /**
     * Remove a participant from the room
     */
    public void removeParticipant(String username) {
        if (participants.remove(username) != null) {
            // Notify remaining participants
            String leaveMessage = Protocol.formatServerResponse(
                Protocol.RESP_ROOM_LEAVE,
                name,
                username
            );
            
            for (ClientHandler client : participants.values()) {
                client.sendMessage(leaveMessage);
            }
        }
    }
    
    /**
     * Get number of participants
     */
    public int getParticipantCount() {
        return participants.size();
    }

    /**
     * Get AI context for prompt
     */
    public String getAiContext() {
        if (!isAiRoom) {
            return null;
        }
        
        StringBuilder context = new StringBuilder();
        context.append(aiPrompt).append("\n\n");
        
        historyLock.readLock().lock();
        try {
            for (String msg : history) {
                context.append(msg).append("\n");
            }
        } finally {
            historyLock.readLock().unlock();
        }
        
        return context.toString();
    }
}