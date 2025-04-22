package client;

import java.io.*;
import java.net.*;
import java.util.Scanner;

public class TCPClient {
    public static void main(String[] args) {

        if (args.length != 2) {
            System.out.println("Uso: java TCPClient <endereco> <porta>");
            return;
        }

        String address = args[0];
        int port = Integer.parseInt(args[1]);

        try (
                Socket socket = new Socket(address, port);
                PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                Scanner scanner = new Scanner(System.in)
        ) {
            System.out.print("Nome de utilizador: ");
            String username = scanner.nextLine();
            out.println(username);

            System.out.print("Password: ");
            String password = scanner.nextLine();
            out.println(password);

            // Thread para ouvir mensagens do servidor
            Thread listener = new Thread(() -> {
                try {
                    String serverMsg;
                    while ((serverMsg = in.readLine()) != null) {
                        System.out.println(serverMsg);
                    }
                } catch (IOException e) {
                    System.out.println("Ligação terminada pelo servidor.");
                }
            });
            listener.start();

            // Loop para enviar comandos
            while (true) {
                System.out.print("> ");
                String userInput = scanner.nextLine();
                out.println(userInput);

                if (userInput.equalsIgnoreCase("exit")) {
                    break;
                }
            }

            socket.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
