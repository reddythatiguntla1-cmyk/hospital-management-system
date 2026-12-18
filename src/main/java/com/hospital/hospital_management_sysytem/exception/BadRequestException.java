package com.hospital.hospital_management_sysytem.exception;

/** Semantically invalid request that passed bean validation. Mapped to HTTP 400. */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}
