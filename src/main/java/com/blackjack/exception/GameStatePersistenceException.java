package com.blackjack.exception;

public class GameStatePersistenceException extends RuntimeException {
    public GameStatePersistenceException(String message, Throwable cause) {
        super(message, cause);
    }
}
