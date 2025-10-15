package net.malevy.todo.exception;

import java.util.UUID;

public class TodoAlreadyCompletedException extends RuntimeException {
    public TodoAlreadyCompletedException(UUID id) {
        super("Todo is already completed and cannot be edited: " + id);
    }
}
