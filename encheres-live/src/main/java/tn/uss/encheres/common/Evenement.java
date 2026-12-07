package tn.uss.encheres.common;

import java.io.Serializable;

public class Evenement implements Serializable {
    private static final long serialVersionUID = 1L;

    public enum Type { NOUVELLE_OFFRE, LOT_CLOTURE }

    private final Type type;
    private final String lotId;
    private final String message;

    public Evenement(Type type, String lotId, String message) {
        this.type = type;
        this.lotId = lotId;
        this.message = message;
    }

    public Type getType() { return type; }
    public String getLotId() { return lotId; }
    public String getMessage() { return message; }

    @Override
    public String toString() {
        return type + " | " + lotId + " | " + message;
    }
}