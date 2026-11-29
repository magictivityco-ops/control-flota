package com.camiones.db;

/** Error de datos con un mensaje legible para el usuario. */
public final class DataException extends RuntimeException {
    public DataException(String message, Throwable cause) {
        super(message, cause);
    }
}
