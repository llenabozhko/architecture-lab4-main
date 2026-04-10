package org.example.diary.service.exception;

public class AccessDeniedException extends DigitalDiaryException {
    public AccessDeniedException(String message) {
        super(message);
    }
}
