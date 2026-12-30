package com.app.nidai.exception;

/** La ressource demandée n'existe pas (HTTP 404). */
public class NotFoundException extends BusinessException {

    public NotFoundException(String code, String message) {
        super(code, message);
    }
}
