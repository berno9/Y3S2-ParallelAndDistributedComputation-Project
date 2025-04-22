package authentication;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class Authentication {
    private static final Map<String, String> users = new ConcurrentHashMap<>();

    // Regista novo utilizador
    public static synchronized boolean register(String username, String password) {
        if (users.containsKey(username)) {
            return false;
        }
        users.put(username, password);
        return true;
    }

    // Verifica credenciais
    public static boolean authenticate(String username, String password) {
        return users.containsKey(username) && users.get(username).equals(password);
    }

    public static void unregister(String username) {
        users.remove(username);
    }
}
