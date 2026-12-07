package tn.uss.encheres.server;

import org.apache.activemq.broker.BrokerService;
import tn.uss.encheres.common.EnchereService;

import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

public class ServeurPrincipal {

    public static void main(String[] args) {
        try {
            // 1. Broker JMS embarqué
            BrokerService broker = new BrokerService();
            broker.setBrokerName("encheres-broker");
            broker.addConnector("tcp://localhost:61616");
            broker.setPersistent(false);
            broker.start();
            System.out.println("[JMS] Broker embarqué démarré sur tcp://localhost:61616");

            // 2. Registry RMI
            Registry registry = LocateRegistry.createRegistry(1099);
            System.out.println("[RMI] Registry créé sur le port 1099");

            // 3. Service RMI
            EnchereServiceImpl service = new EnchereServiceImpl();
            registry.rebind("EnchereService", service);
            System.out.println("[RMI] Service 'EnchereService' enregistré");

            // 4. Serveur TCP (on le crée à l'étape suivante)
            ServeurTCP serveurTCP = new ServeurTCP(5000, service);
            new Thread(serveurTCP, "ServeurTCP").start();
            System.out.println("[TCP] Serveur TCP démarré sur le port 5000");
            // Brancher le service RMI au serveur TCP
            service.setServeurTCP(serveurTCP);

            System.out.println("=== Serveur EnchèresLive prêt ===");
        } catch (Exception e) {
            System.err.println("Erreur au démarrage : " + e.getMessage());
            e.printStackTrace();
        }
    }
}