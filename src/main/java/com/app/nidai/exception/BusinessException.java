package com.app.nidai.exception;

/**
 * Erreur métier prévue, à expliquer au client de l'API.
 * Le code est stable et sert aux programmes ; le message s'adresse aux humains.
 */
public abstract class BusinessException extends RuntimeException {

    private final String code;

    protected BusinessException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
