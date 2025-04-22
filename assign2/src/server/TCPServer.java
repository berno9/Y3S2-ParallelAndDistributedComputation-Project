package server;

import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import chat_room.ChatRoom;
import authentication.Authentication;

public class TCPServer {
    private static final Map<String, ChatRoom> chatRooms = new ConcurrentHashMap<>();

    public static void main(String[] args) {
        if (args.length != 1) {
            System.out.println("Uso: java TCPServer <porta>");
            return;
        }

        int port = Integer.parseInt(args[0]);

        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("Servidor de chat a correr na porta " + port);

            while (true) {
                Socket clientSocket = serverSocket.accept();
                new Thread(() -> handleClient(clientSocket)).start();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static void handleClient(Socket socket) {
        try (
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            PrintWriter out = new PrintWriter(socket.getOutputStream(), true)
    ) {
        out.println("Bem-vindo! Nome de utilizador:");
        String username = in.readLine();

        out.println("Password:");
        String password = in.readLine();

        boolean isNewUser = !Authentication.authenticate(username, password);

        if (isNewUser) {
            if (Authentication.register(username, password)) {
                out.println("Novo utilizador registado com sucesso.");
            } else {
                out.println("Nome já existe com outra password. Conexão terminada.");
                socket.close();
                return;
            }
        } else {
            out.println("Autenticado com sucesso.");
        }

        out.println("Conectado! Usa comandos: join <sala>, msg <texto>, leave, exit");

            ChatRoom currentRoom = null;

            String input;
            while ((input = in.readLine()) != null) {
                String[] parts = input.trim().split(" ", 2);
                String command = parts[0];

                switch (command) {
                    case "join":
                        if (parts.length < 2) {
                            out.println("Uso: join <nome_sala>");
                            break;
                        }
                        String roomName = parts[1];
                        currentRoom = chatRooms.computeIfAbsent(roomName, ChatRoom::new);
                        currentRoom.addParticipant(out);
                        currentRoom.broadcast("[Servidor] Um utilizador entrou na sala: " + roomName);
                        break;

                    case "msg":
                        if (currentRoom == null) {
                            out.println("Não estás em nenhuma sala. Usa 'join <sala>' primeiro.");
                        } else {
                            String message = parts.length > 1 ? parts[1] : "";
                            currentRoom.broadcast("Utilizador: " + message);
                        }
                        break;

                    case "leave":
                        if (currentRoom != null) {
                            currentRoom.removeParticipant(out);
                            currentRoom.broadcast("[Servidor] Um utilizador saiu da sala.");
                            currentRoom = null;
                        } else {
                            out.println("Não estás em nenhuma sala.");
                        }
                        break;

                    case "exit":
                        if (currentRoom != null) {
                            currentRoom.removeParticipant(out);
                            currentRoom.broadcast("[Servidor] Um utilizador saiu.");
                        }
                        out.println("Adeus!");
                        socket.close();
                        return;

                    default:
                        out.println("Comando desconhecido.");
                        break;
                }
            }

        } catch (IOException e) {
            System.out.println("Erro ao comunicar com cliente: " + e.getMessage());
        }
    }
}