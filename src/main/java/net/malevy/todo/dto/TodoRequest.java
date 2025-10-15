package net.malevy.todo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TodoRequest(
    @NotBlank(message = "Title is required")
    @Size(min = 1, max = 255, message = "Title must be 1-255 characters")
    String title,

    @Size(max = 5000, message = "Description cannot exceed 5000 characters")
    String description
) {
}
