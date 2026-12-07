package tn.uss.encheres.server;

import org.apache.activemq.broker.BrokerService;

public class BrokerEmbarque {
    public static void main(String[] args) throws Exception {
        BrokerService broker = new BrokerService();
        broker.getSystemUsage().getStoreUsage().setLimit(1024L * 1024 * 1024);  // 1 GB
        broker.getSystemUsage().getTempUsage().setLimit(512L * 1024 * 1024);    // 512 MB
        broker.setBrokerName("encheres-broker");
        broker.addConnector("tcp://localhost:61616");
        broker.setPersistent(false); // pas de persistance, tout en mémoire
        broker.start();
        System.out.println("Broker JMS embarqué démarré sur tcp://localhost:61616");
        // Garder le broker en vie
        Thread.sleep(Long.MAX_VALUE);
    }
}