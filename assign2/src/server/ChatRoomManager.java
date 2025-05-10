package server;

import chat_room.ChatRoom;

import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Manages chat rooms and user-room mappings
 */
public class ChatRoomManager {
    // Map of room name to room object
    private static final Map<String, ChatRoom> rooms = new ConcurrentHashMap<>();
    // Map of username to current room
    private static final Map<String, ChatRoom> userRooms = new ConcurrentHashMap<>();
    // Lock for room creation
    private static final ReadWriteLock roomsLock = new ReentrantReadWriteLock();
    
    static {
        // Create default rooms
        rooms.put("General", new ChatRoom("General"));
        rooms.put("Random", new ChatRoom("Random"));
    }

    /**
     * Get an existing room or create a new regular room
     */
    public static ChatRoom getOrCreateRoom(String roomName) {
        roomsLock.readLock().lock();
        try {
            ChatRoom room = rooms.get(roomName);
            if (room != null) {
                return room;
            }
        } finally {
            roomsLock.readLock().unlock();
        }
        
        // Room doesn't exist, create it
        roomsLock.writeLock().lock();
        try {
            // Double-check after acquiring write lock
            ChatRoom room = rooms.get(roomName);
            if (room == null) {
                room = new ChatRoom(roomName);
                rooms.put(roomName, room);
            }
            return room;
        } finally {
            roomsLock.writeLock().unlock();
        }
    }
    
    /**
     * Get an existing room or create a new AI room
     */
    public static ChatRoom getOrCreateAiRoom(String roomName, String prompt) {
        roomsLock.readLock().lock();
        try {
            ChatRoom room = rooms.get(roomName);
            if (room != null) {
                return room;
            }
        } finally {
            roomsLock.readLock().unlock();
        }
        
        // Room doesn't exist, create AI room
        roomsLock.writeLock().lock();
        try {
            // Double-check after acquiring write lock
            ChatRoom room = rooms.get(roomName);
            if (room == null) {
                room = new ChatRoom(roomName, prompt);
                rooms.put(roomName, room);
            }
            return room;
        } finally {
            roomsLock.writeLock().unlock();
        }
    }
    
    /**
     * Get a room by name
     */
    public static ChatRoom getRoom(String roomName) {
        return rooms.get(roomName);
    }
    
    /**
     * Get all rooms
     */
    public static Collection<ChatRoom> getAllRooms() {
        return rooms.values();
    }
    
    /**
     * Associate a user with a room
     */
    public static void setUserRoom(String username, ChatRoom room) {
        userRooms.put(username, room);
    }
    
    /**
     * Get the room a user is in
     */
    public static ChatRoom getUserRoom(String username) {
        return userRooms.get(username);
    }
    
    /**
     * Clear a user's room association
     */
    public static void clearUserRoom(String username) {
        userRooms.remove(username);
    }
}