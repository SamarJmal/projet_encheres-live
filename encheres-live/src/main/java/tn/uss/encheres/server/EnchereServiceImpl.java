package tn.uss.encheres.server;

import jakarta.jms.*;
import org.apache.activemq.ActiveMQConnectionFactory;
import tn.uss.encheres.common.EnchereService;
import tn.uss.encheres.common.Evenement;
import tn.uss.encheres.common.Lot;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.*;

public class EnchereServiceImpl extends UnicastRemoteObject implements EnchereService {

    private final Map<String, Lot> lots = new ConcurrentHashMap<>();
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2);

    // JMS
    private final ConnectionFactory connectionFactory;
    private final String topicName = "encheres.notifications";
    private Connection connection;
    // Référence vers le serveur TCP pour le push temps réel
    private ServeurTCP serveurTCP;

    public EnchereServiceImpl() throws Exception {
        super();
        // Connexion au broker embarqué (démarré par ServeurPrincipal)
        this.connectionFactory = new ActiveMQConnectionFactory("tcp://localhost:61616");
        this.connection = ((ActiveMQConnectionFactory) connectionFactory).createConnection();
        this.connection.start();
    }

    @Override
    public void creerLot(String id, String nom, double prixDepart, int dureeSecondes) throws RemoteException {
        LocalDateTime fin = LocalDateTime.now().plusSeconds(dureeSecondes);
        Lot lot = new Lot(id, nom, prixDepart, fin);
        lots.put(id, lot);

        // Planifier la clôture automatique
        scheduler.schedule(() -> {
            try {
                cloturerLot(id);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }, dureeSecondes, TimeUnit.SECONDS);

        System.out.println("[RMI] Lot créé : " + lot);
    }

    @Override
    public void encherir(String lotId, String encherisseur, double montant) throws RemoteException {
        Lot lot = lots.get(lotId);
        if (lot == null) throw new RemoteException("Lot inexistant : " + lotId);
        if (lot.isCloture()) throw new RemoteException("Lot déjà clôturé : " + lotId);

        synchronized (lot) {
            if (lot.isCloture()) throw new RemoteException("Lot déjà clôturé");
            if (montant <= lot.getMeilleureOffre())
                throw new RemoteException("Offre trop basse (meilleure = " + lot.getMeilleureOffre() + ")");

            lot.setMeilleureOffre(montant, encherisseur);
            String msg = encherisseur + " a enchéri à " + montant + " sur " + lot.getNom();
            System.out.println("[RMI] " + msg);
            publierEvenement(new Evenement(Evenement.Type.NOUVELLE_OFFRE, lotId, msg));
        }
    }

    private void cloturerLot(String lotId) {
        Lot lot = lots.get(lotId);
        if (lot == null) return;
        synchronized (lot) {
            if (lot.isCloture()) return;
            lot.setCloture(true);
            String msg = "Lot " + lot.getNom() + " clôturé. Gagnant : " +
                    (lot.getMeilleurEncherisseur() == null ? "aucun" : lot.getMeilleurEncherisseur())
                    + " à " + lot.getMeilleureOffre();
            System.out.println("[RMI] " + msg);
            publierEvenement(new Evenement(Evenement.Type.LOT_CLOTURE, lotId, msg));
        }
    }

    @Override
    public List<Lot> getLotsOuverts() throws RemoteException {
        List<Lot> result = new ArrayList<>();
        for (Lot lot : lots.values()) {
            if (!lot.isCloture()) result.add(lot);
        }
        return result;
    }

    @Override
    public Lot getLot(String id) throws RemoteException {
        return lots.get(id);
    }
    public void setServeurTCP(ServeurTCP serveurTCP) {
        this.serveurTCP = serveurTCP;
    }

    /** Publie un événement sur le Topic JMS. */
    private void publierEvenement(Evenement evt) {
        try (Session session = connection.createSession(false, Session.AUTO_ACKNOWLEDGE)) {
            Topic topic = session.createTopic(topicName);
            MessageProducer producer = session.createProducer(topic);
            producer.setDeliveryMode(DeliveryMode.NON_PERSISTENT);
            ObjectMessage message = session.createObjectMessage(evt);
            producer.send(message);
            producer.close();
        } catch (JMSException e) {
            System.err.println("[JMS] Erreur publication : " + e.getMessage());
        }

        // Push TCP en plus du JMS
        if (serveurTCP != null) {
            serveurTCP.diffuser(evt);
        }
    }

    public void arreter() throws Exception {
        scheduler.shutdownNow();
        if (connection != null) connection.close();
    }
}