package tn.uss.encheres.common;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

public interface EnchereService extends Remote {

    /** Crée un lot et planifie sa clôture automatique. */
    void creerLot(String id, String nom, double prixDepart, int dureeSecondes) throws RemoteException;

    /** Place une offre ; lève une exception si invalide (montant trop bas, lot clos). */
    void encherir(String lotId, String encherisseur, double montant) throws RemoteException;

    /** Liste des lots encore ouverts. */
    List<Lot> getLotsOuverts() throws RemoteException;

    /** Récupère un lot par id. */
    Lot getLot(String id) throws RemoteException;
}