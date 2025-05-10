package common;

/**
 * Defines the communication protocol between client and server
 */
public class Protocol {
    // Client to server message types
    public static final String CMD_LOGIN = "LOGIN";
    public static final String CMD_REGISTER = "REGISTER";
    public static final String CMD_RECONNECT = "RECONNECT";
    public static final String CMD_JOIN_ROOM = "JOIN";
    public static final String CMD_CREATE_AI_ROOM = "CREATE_AI";
    public static final String CMD_LEAVE_ROOM = "LEAVE";
    public static final String CMD_MESSAGE = "MSG";
    public static final String CMD_LIST_ROOMS = "LIST";
    public static final String CMD_EXIT = "EXIT";

    // Server to client message types
    public static final String RESP_OK = "OK";
    public static final String RESP_ERROR = "ERROR";
    public static final String RESP_TOKEN = "TOKEN";
    public static final String RESP_ROOM_MESSAGE = "ROOM_MSG";
    public static final String RESP_ROOM_JOIN = "ROOM_JOIN";
    public static final String RESP_ROOM_LEAVE = "ROOM_LEAVE";
    public static final String RESP_ROOM_LIST = "ROOM_LIST";

    /**
     * Format client message
     */
    public static String formatClientMessage(String command, String... params) {
        StringBuilder sb = new StringBuilder(command);
        for (String param : params) {
            sb.append("|").append(param);
        }
        return sb.toString();
    }
    
    /**
     * Format server response
     */
    public static String formatServerResponse(String responseType, String... params) {
        StringBuilder sb = new StringBuilder(responseType);
        for (String param : params) {
            sb.append("|").append(param);
        }
        return sb.toString();
    }
    
    /**
     * Parse message into components
     */
    public static String[] parseMessage(String message) {
        return message.split("\\|");
    }
}