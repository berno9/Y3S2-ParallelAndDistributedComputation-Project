package chat_room;

import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class ChatRoom {
    private final String name;
    private final List<PrintWriter> participants = new CopyOnWriteArrayList<>();
    private final List<String> history = new ArrayList<>();

    public ChatRoom(String name) {
        this.name = name;
    }

    public void broadcast(String message) {
        history.add(message);
        for (PrintWriter p : participants) {
            p.println(message);
        }
    }

    public void addParticipant(PrintWriter writer) {
        participants.add(writer);
        writer.println("[Servidor] Entraste na sala '" + name + "'. Mensagens anteriores:");
        for (String msg : history) {
            writer.println(msg);
        }
    }

    public void removeParticipant(PrintWriter writer) {
        participants.remove(writer);
    }
}