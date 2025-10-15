package net.malevy.todo.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record TodoResponse(
    UUID id,
    String title,
    String description,
    LocalDateTime dateCreated,
    LocalDateTime dateCompleted,
    boolean completed
) {
}
