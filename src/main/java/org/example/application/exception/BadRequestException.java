package org.example.application.exception;

public class BadRequestException extends DigitalDiaryException {
    public BadRequestException(String message) {
        super(message);
    }
}
