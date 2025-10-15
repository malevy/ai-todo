package net.malevy.todo.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import net.malevy.todo.dto.TodoRequest;
import net.malevy.todo.dto.TodoResponse;
import net.malevy.todo.exception.TodoAlreadyCompletedException;
import net.malevy.todo.exception.TodoNotFoundException;
import net.malevy.todo.service.TodoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TodoController.class)
class TodoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private TodoService todoService;

    @Test
    void shouldGetAllTodos() throws Exception {
        // Given
        TodoResponse todo = new TodoResponse(
            UUID.randomUUID(),
            "Test Todo",
            "Description",
            LocalDateTime.now(),
            null,
            false
        );
        when(todoService.findAllTodos(null)).thenReturn(List.of(todo));

        // When & Then
        mockMvc.perform(get("/api/v1/todos"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isArray())
            .andExpect(jsonPath("$[0].title").value("Test Todo"));
    }

    @Test
    void shouldGetIncompleteTodos() throws Exception {
        // Given
        TodoResponse todo = new TodoResponse(
            UUID.randomUUID(),
            "Incomplete Todo",
            "Description",
            LocalDateTime.now(),
            null,
            false
        );
        when(todoService.findAllTodos("incomplete")).thenReturn(List.of(todo));

        // When & Then
        mockMvc.perform(get("/api/v1/todos?status=incomplete"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].completed").value(false));
    }

    @Test
    void shouldGetTodoById() throws Exception {
        // Given
        UUID todoId = UUID.randomUUID();
        TodoResponse todo = new TodoResponse(
            todoId,
            "Test Todo",
            "Description",
            LocalDateTime.now(),
            null,
            false
        );
        when(todoService.findTodoById(todoId)).thenReturn(todo);

        // When & Then
        mockMvc.perform(get("/api/v1/todos/{id}", todoId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(todoId.toString()))
            .andExpect(jsonPath("$.title").value("Test Todo"));
    }

    @Test
    void shouldReturn404WhenTodoNotFound() throws Exception {
        // Given
        UUID todoId = UUID.randomUUID();
        when(todoService.findTodoById(todoId))
            .thenThrow(new TodoNotFoundException(todoId));

        // When & Then
        mockMvc.perform(get("/api/v1/todos/{id}", todoId))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404))
            .andExpect(jsonPath("$.error").value("Not Found"));
    }

    @Test
    void shouldCreateTodo() throws Exception {
        // Given
        TodoRequest request = new TodoRequest("New Todo", "Description");
        UUID todoId = UUID.randomUUID();
        TodoResponse response = new TodoResponse(
            todoId,
            "New Todo",
            "Description",
            LocalDateTime.now(),
            null,
            false
        );
        when(todoService.createTodo(any(TodoRequest.class))).thenReturn(response);

        // When & Then
        mockMvc.perform(post("/api/v1/todos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(header().exists("Location"))
            .andExpect(jsonPath("$.title").value("New Todo"));
    }

    @Test
    void shouldReturn400WhenTitleIsBlank() throws Exception {
        // Given
        TodoRequest request = new TodoRequest("", "Description");

        // When & Then
        mockMvc.perform(post("/api/v1/todos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void shouldUpdateTodo() throws Exception {
        // Given
        UUID todoId = UUID.randomUUID();
        TodoRequest request = new TodoRequest("Updated Todo", "Updated Description");
        TodoResponse response = new TodoResponse(
            todoId,
            "Updated Todo",
            "Updated Description",
            LocalDateTime.now(),
            null,
            false
        );
        when(todoService.updateTodo(eq(todoId), any(TodoRequest.class))).thenReturn(response);

        // When & Then
        mockMvc.perform(put("/api/v1/todos/{id}", todoId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.title").value("Updated Todo"));
    }

    @Test
    void shouldReturn409WhenUpdatingCompletedTodo() throws Exception {
        // Given
        UUID todoId = UUID.randomUUID();
        TodoRequest request = new TodoRequest("Updated Todo", "Description");
        when(todoService.updateTodo(eq(todoId), any(TodoRequest.class)))
            .thenThrow(new TodoAlreadyCompletedException(todoId));

        // When & Then
        mockMvc.perform(put("/api/v1/todos/{id}", todoId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void shouldDeleteTodo() throws Exception {
        // Given
        UUID todoId = UUID.randomUUID();

        // When & Then
        mockMvc.perform(delete("/api/v1/todos/{id}", todoId))
            .andExpect(status().isNoContent());
    }

    @Test
    void shouldCompleteTodo() throws Exception {
        // Given
        UUID todoId = UUID.randomUUID();
        TodoResponse response = new TodoResponse(
            todoId,
            "Completed Todo",
            "Description",
            LocalDateTime.now(),
            LocalDateTime.now(),
            true
        );
        when(todoService.completeTodo(todoId)).thenReturn(response);

        // When & Then
        mockMvc.perform(patch("/api/v1/todos/{id}/complete", todoId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.completed").value(true))
            .andExpect(jsonPath("$.dateCompleted").exists());
    }
}
