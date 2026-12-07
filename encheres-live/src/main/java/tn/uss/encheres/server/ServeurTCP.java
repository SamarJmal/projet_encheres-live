package tn.uss.encheres.server;

import tn.uss.encheres.common.Evenement;

import java.io.ObjectOutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class ServeurTCP implements Runnable {

    private final int port;
    private final List<ObjectOutputStream> clients = new CopyOnWriteArrayList<>();
    private final EnchereServiceImpl service;

    public ServeurTCP(int port, EnchereServiceImpl service) {
        this.port = port;
        this.service = service;
    }

    @Override
    public void run() {
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("[TCP] En attente de clients sur le port " + port);
            while (true) {
                Socket socket = serverSocket.accept();
                ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
                out.flush();
                clients.add(out);
                System.out.println("[TCP] Client connecté (" + clients.size() + " au total)");
            }
        } catch (Exception e) {
            System.err.println("[TCP] Erreur serveur : " + e.getMessage());
        }
    }

    /** Diffuse un événement à tous les clients connectés. */
    public void diffuser(Evenement evt) {
        for (ObjectOutputStream out : clients) {
            try {
                out.writeObject(evt);
                out.flush();
            } catch (Exception e) {
                clients.remove(out);
                System.err.println("[TCP] Client déconnecté (" + clients.size() + " restants)");
            }
        }
    }
}