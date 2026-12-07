package tn.uss.encheres.common;

import java.io.Serializable;
import java.time.LocalDateTime;

public class Lot implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String nom;
    private final double prixDepart;
    private double meilleureOffre;
    private String meilleurEncherisseur;
    private final LocalDateTime fin;
    private boolean cloture;

    public Lot(String id, String nom, double prixDepart, LocalDateTime fin) {
        this.id = id;
        this.nom = nom;
        this.prixDepart = prixDepart;
        this.meilleureOffre = prixDepart;
        this.meilleurEncherisseur = null;
        this.fin = fin;
        this.cloture = false;
    }

    // Getters
    public String getId() { return id; }
    public String getNom() { return nom; }
    public double getPrixDepart() { return prixDepart; }
    public double getMeilleureOffre() { return meilleureOffre; }
    public String getMeilleurEncherisseur() { return meilleurEncherisseur; }
    public LocalDateTime getFin() { return fin; }
    public boolean isCloture() { return cloture; }

    // Setters métier
    public void setMeilleureOffre(double offre, String encherisseur) {
        this.meilleureOffre = offre;
        this.meilleurEncherisseur = encherisseur;
    }

    public void setCloture(boolean cloture) { this.cloture = cloture; }

    @Override
    public String toString() {
        return "Lot{" + nom + ", meilleure=" + meilleureOffre +
                ", encherisseur=" + meilleurEncherisseur + ", cloture=" + cloture + "}";
    }
}