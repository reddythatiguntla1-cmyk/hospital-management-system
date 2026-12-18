package com.hospital.hospital_management_sysytem.exception;

/** Business rule violation (duplicate, conflict, not allowed). Mapped to HTTP 409. */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
