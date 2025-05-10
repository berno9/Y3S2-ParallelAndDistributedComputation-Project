package authentication;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class TokenManager {
    // Token storage: mapping from token to username
    private static final Map<String, TokenInfo> tokenToUser = new ConcurrentHashMap<>();
    // Reverse mapping: username to token
    private static final Map<String, String> userToToken = new ConcurrentHashMap<>();
    // Lock for token operations
    private static final ReadWriteLock lock = new ReentrantReadWriteLock();
    // Token expiration time in seconds (default: 24 hours)
    private static final long TOKEN_EXPIRATION_SECONDS = 24 * 60 * 60;
    // Secure random for token generation
    private static final SecureRandom secureRandom = new SecureRandom();
    
    // Token information class
    private static class TokenInfo {
        final String username;
        final long expirationTime;
        
        TokenInfo(String username, long expirationTime) {
            this.username = username;
            this.expirationTime = expirationTime;
        }
    }
    
    /**
     * Generate a new token for a user
     * @param username The username to generate a token for
     * @return A new authentication token
     */
    public static String generateToken(String username) {
        lock.writeLock().lock();
        try {
            // Generate secure random token
            byte[] randomBytes = new byte[24];
            secureRandom.nextBytes(randomBytes);
            String token = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
            
            // Calculate expiration time
            long expirationTime = Instant.now().getEpochSecond() + TOKEN_EXPIRATION_SECONDS;
            
            // Revoke old token if exists
            if (userToToken.containsKey(username)) {
                String oldToken = userToToken.get(username);
                tokenToUser.remove(oldToken);
            }
            
            // Store the new token
            tokenToUser.put(token, new TokenInfo(username, expirationTime));
            userToToken.put(username, token);
            
            return token;
        } finally {
            lock.writeLock().unlock();
        }
    }
    
    /**
     * Validate a token and retrieve the associated username
     * @param token The token to validate
     * @return The username associated with the token, or null if invalid
     */
    public static String validateToken(String token) {
        lock.readLock().lock();
        try {
            TokenInfo info = tokenToUser.get(token);
            if (info == null) {
                return null;
            }
            
            // Check if token is expired
            long currentTime = Instant.now().getEpochSecond();
            if (currentTime > info.expirationTime) {
                // Token expired, remove it (upgrade to write lock)
                lock.readLock().unlock();
                lock.writeLock().lock();
                try {
                    // Double-check after acquiring write lock
                    info = tokenToUser.get(token);
                    if (info != null && currentTime > info.expirationTime) {
                        tokenToUser.remove(token);
                        userToToken.remove(info.username);
                        return null;
                    }
                    // Re-acquire read lock before returning
                    lock.readLock().lock();
                } finally {
                    lock.writeLock().unlock();
                }
            }
            
            return info.username;
        } finally {
            lock.readLock().unlock();
        }
    }
    
    /**
     * Revoke a user's token
     * @param username The username whose token to revoke
     */
    public static void revokeToken(String username) {
        lock.writeLock().lock();
        try {
            String token = userToToken.remove(username);
            if (token != null) {
                tokenToUser.remove(token);
            }
        } finally {
            lock.writeLock().unlock();
        }
    }
}