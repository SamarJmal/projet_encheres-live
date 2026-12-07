package tn.uss.encheres.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import tn.uss.encheres.common.EnchereService;
import tn.uss.encheres.common.Evenement;
import tn.uss.encheres.common.Lot;

import java.io.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

public class BackendWeb {

    private static final List<Evenement> evenements = new CopyOnWriteArrayList<>();
    private static EnchereService service;

    public static void main(String[] args) throws Exception {
        System.out.println("Chercher dans : " + java.nio.file.Path.of("webapp").toAbsolutePath());
        // 1. Connexion au service RMI
        Registry registry = LocateRegistry.getRegistry("localhost", 1099);
        service = (EnchereService) registry.lookup("EnchereService");
        System.out.println("[WEB] Connecté au service RMI");

        // 2. Démarrer le client TCP pour recevoir les événements
        new Thread(BackendWeb::ecouterTCP, "TcpClient").start();

        // 3. Démarrer le serveur HTTP
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);

        // Routes API
        server.createContext("/api/lots", BackendWeb::handleLots);
        server.createContext("/api/enchere", BackendWeb::handleEnchere);
        server.createContext("/api/creer", BackendWeb::handleCreer);
        server.createContext("/api/events", BackendWeb::handleEvents);

        // Fichiers statiques (index.html, app.js, style.css)
        server.createContext("/", BackendWeb::handleStatic);

        server.setExecutor(null);
        server.start();
        System.out.println("[WEB] Serveur web démarré sur http://localhost:8080");
    }

    // ---------- Handlers API ----------

    private static void handleLots(HttpExchange ex) throws IOException {
        try {
            List<Lot> lots = service.getLotsOuverts();
            StringBuilder json = new StringBuilder("[");
            for (int i = 0; i < lots.size(); i++) {
                Lot l = lots.get(i);
                if (i > 0) json.append(",");
                json.append(String.format(java.util.Locale.US,
                        "{\"id\":\"%s\",\"nom\":\"%s\",\"prixDepart\":%.2f,\"meilleureOffre\":%.2f,\"meilleurEncherisseur\":%s}",
                        l.getId(), l.getNom(), l.getPrixDepart(), l.getMeilleureOffre(),
                        l.getMeilleurEncherisseur() == null ? "null" : "\"" + l.getMeilleurEncherisseur() + "\""
                ));
            }
            json.append("]");
            repondre(ex, 200, json.toString());
        } catch (Exception e) {
            repondre(ex, 500, "{\"erreur\":\"" + e.getMessage() + "\"}");
        }
    }

    private static void handleEnchere(HttpExchange ex) throws IOException {
        if (!"POST".equals(ex.getRequestMethod())) { repondre(ex, 405, "{}"); return; }
        try {
            Map<String, String> params = lireParams(ex);
            service.encherir(params.get("lotId"), params.get("encherisseur"),
                    Double.parseDouble(params.get("montant")));
            repondre(ex, 200, "{\"ok\":true}");
        } catch (Exception e) {
            repondre(ex, 400, "{\"erreur\":\"" + e.getMessage() + "\"}");
        }
    }

    private static void handleCreer(HttpExchange ex) throws IOException {
        if (!"POST".equals(ex.getRequestMethod())) { repondre(ex, 405, "{}"); return; }
        try {
            Map<String, String> params = lireParams(ex);
            String id = UUID.randomUUID().toString().substring(0, 8);
            service.creerLot(id, params.get("nom"),
                    Double.parseDouble(params.get("prixDepart")),
                    Integer.parseInt(params.get("duree")));
            repondre(ex, 200, "{\"id\":\"" + id + "\"}");
        } catch (Exception e) {
            repondre(ex, 400, "{\"erreur\":\"" + e.getMessage() + "\"}");
        }
    }

    private static void handleEvents(HttpExchange ex) throws IOException {
        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < evenements.size(); i++) {
            Evenement e = evenements.get(i);
            if (i > 0) json.append(",");
            json.append(String.format("{\"type\":\"%s\",\"lotId\":\"%s\",\"message\":\"%s\"}",
                    e.getType(), e.getLotId(), e.getMessage().replace("\"", "\\\"")));
        }
        json.append("]");
        repondre(ex, 200, json.toString());
    }

    // ---------- Client TCP ----------

    private static void ecouterTCP() {
        try (java.net.Socket socket = new java.net.Socket("localhost", 5000);
             ObjectInputStream in = new ObjectInputStream(socket.getInputStream())) {
            System.out.println("[WEB] Connecté au serveur TCP");
            while (true) {
                Evenement evt = (Evenement) in.readObject();
                evenements.add(evt);
                // garder les 50 derniers
                while (evenements.size() > 50) evenements.remove(0);
            }
        } catch (Exception e) {
            System.err.println("[WEB] TCP déconnecté : " + e.getMessage());
        }
    }

    // ---------- Fichiers statiques ----------

    private static void handleStatic(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        if (path.equals("/")) path = "/index.html";
        Path file = Path.of("webapp", path);
        if (!Files.exists(file)) { repondre(ex, 404, "Not found"); return; }
        byte[] content = Files.readAllBytes(file);
        String type = path.endsWith(".html") ? "text/html" :
                path.endsWith(".js")   ? "application/javascript" :
                        path.endsWith(".css")  ? "text/css" : "text/plain";
        ex.getResponseHeaders().set("Content-Type", type + "; charset=UTF-8");
        ex.sendResponseHeaders(200, content.length);
        ex.getResponseBody().write(content);
        ex.close();
    }

    // ---------- Utilitaires ----------

    private static Map<String, String> lireParams(HttpExchange ex) throws IOException {
        String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Map<String, String> map = new HashMap<>();
        for (String pair : body.split("&")) {
            String[] kv = pair.split("=");
            if (kv.length == 2) map.put(kv[0], java.net.URLDecoder.decode(kv[1], StandardCharsets.UTF_8));
        }
        return map;
    }

    private static void repondre(HttpExchange ex, int code, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        ex.sendResponseHeaders(code, bytes.length);
        ex.getResponseBody().write(bytes);
        ex.close();
    }
}