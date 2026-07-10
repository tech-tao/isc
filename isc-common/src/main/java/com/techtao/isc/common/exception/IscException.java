package com.techtao.isc.common.exception;

public class IscException extends RuntimeException {
    public IscException(String message) {
        super(message);
    }
    public IscException(String message, Throwable cause) {
        super(message, cause);
    }
}
