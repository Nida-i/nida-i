package com.app.nidai.exception;

/** Une règle métier interdit l'opération (HTTP 400). */
public class BusinessRuleException extends BusinessException {

    public BusinessRuleException(String code, String message) {
        super(code, message);
    }
}
