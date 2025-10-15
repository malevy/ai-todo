package net.malevy.todo.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import net.malevy.todo.EmbeddedPostgresConfiguration;
import net.malevy.todo.dto.TodoRequest;
import net.malevy.todo.dto.TodoResponse;
import net.malevy.todo.entity.Todo;
import net.malevy.todo.repository.TodoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests using EmbeddedPostgres with Liquibase migrations.
 * These tests verify the full stack from controller to database.
 * Liquibase migrations are applied automatically by Spring Boot.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(EmbeddedPostgresConfiguration.class)
@TestPropertySource(properties = {
    "spring.jpa.hibernate.ddl-auto=validate"
    // spring.liquibase.enabled defaults to true - Spring Boot will apply migrations
})
@Transactional
class TodoIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TodoRepository todoRepository;

    @Autowired
    private EntityManager entityManager;

    @BeforeEach
    void setUp() {
        // Clean database before each test
        todoRepository.deleteAll();
    }

    @Test
    void shouldCreateAndRetrieveTodo() throws Exception {
        // Create a todo
        TodoRequest request = new TodoRequest("Integration Test", "Testing with EmbeddedPostgres");

        MvcResult createResult = mockMvc.perform(post("/api/v1/todos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.title").value("Integration Test"))
            .andExpect(jsonPath("$.description").value("Testing with EmbeddedPostgres"))
            .andExpect(jsonPath("$.completed").value(false))
            .andExpect(jsonPath("$.dateCreated").exists())
            .andReturn();

        TodoResponse createdTodo = objectMapper.readValue(
            createResult.getResponse().getContentAsString(),
            TodoResponse.class
        );

        // Retrieve the todo
        mockMvc.perform(get("/api/v1/todos/{id}", createdTodo.id()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(createdTodo.id().toString()))
            .andExpect(jsonPath("$.title").value("Integration Test"));
    }

    @Test
    void shouldUpdateTodo() throws Exception {
        // Create a todo directly in database
        Todo todo = new Todo("Original Title", "Original Description");
        Todo savedTodo = todoRepository.save(todo);

        // Update via API
        TodoRequest updateRequest = new TodoRequest("Updated Title", "Updated Description");
        mockMvc.perform(put("/api/v1/todos/{id}", savedTodo.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateRequest)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.title").value("Updated Title"))
            .andExpect(jsonPath("$.description").value("Updated Description"));

        // Verify in database
        Todo updatedTodo = todoRepository.findById(savedTodo.getId()).orElseThrow();
        assertThat(updatedTodo.getTitle()).isEqualTo("Updated Title");
        assertThat(updatedTodo.getDescription()).isEqualTo("Updated Description");
    }

    @Test
    void shouldCompleteTodoAndPreventUpdates() throws Exception {
        // Create a todo
        Todo todo = new Todo("Task to Complete", "Description");
        Todo savedTodo = todoRepository.save(todo);

        // Complete the todo
        mockMvc.perform(patch("/api/v1/todos/{id}/complete", savedTodo.getId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.completed").value(true))
            .andExpect(jsonPath("$.dateCompleted").exists());

        // Verify in database
        Todo completedTodo = todoRepository.findById(savedTodo.getId()).orElseThrow();
        assertThat(completedTodo.getDateCompleted()).isNotNull();

        // Attempt to update completed todo should fail
        TodoRequest updateRequest = new TodoRequest("New Title", "New Description");
        mockMvc.perform(put("/api/v1/todos/{id}", savedTodo.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateRequest)))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.status").value(409))
            .andExpect(jsonPath("$.error").value("Conflict"));
    }

    @Test
    void shouldDeleteTodo() throws Exception {
        // Create a todo
        Todo todo = new Todo("Todo to Delete", "Description");
        Todo savedTodo = todoRepository.save(todo);

        // Delete via API
        mockMvc.perform(delete("/api/v1/todos/{id}", savedTodo.getId()))
            .andExpect(status().isNoContent());

        // Verify deleted from database
        assertThat(todoRepository.findById(savedTodo.getId())).isEmpty();
    }

    @Test
    void shouldFilterTodosByStatus() throws Exception {
        // Create incomplete todos
        todoRepository.save(new Todo("Incomplete 1", "Description 1"));
        todoRepository.save(new Todo("Incomplete 2", "Description 2"));

        // Create completed todo
        Todo completedTodo = new Todo("Completed", "Description 3");
        completedTodo.setDateCompleted(LocalDateTime.now());
        todoRepository.save(completedTodo);

        // Get all todos
        mockMvc.perform(get("/api/v1/todos"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(3));

        // Get incomplete todos only
        mockMvc.perform(get("/api/v1/todos?status=incomplete"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[*].completed").value(org.hamcrest.Matchers.everyItem(org.hamcrest.Matchers.is(false))));

        // Get completed todos only
        mockMvc.perform(get("/api/v1/todos?status=complete"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].completed").value(true));
    }

    @Test
    void shouldValidateTodoRequest() throws Exception {
        // Test blank title
        TodoRequest blankTitle = new TodoRequest("", "Description");
        mockMvc.perform(post("/api/v1/todos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(blankTitle)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));

        // Test title too long (> 255 characters)
        String longTitle = "a".repeat(256);
        TodoRequest longTitleRequest = new TodoRequest(longTitle, "Description");
        mockMvc.perform(post("/api/v1/todos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(longTitleRequest)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void shouldHandleTodoNotFound() throws Exception {
        // Try to get non-existent todo
        mockMvc.perform(get("/api/v1/todos/00000000-0000-0000-0000-000000000000"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404))
            .andExpect(jsonPath("$.error").value("Not Found"));

        // Try to update non-existent todo
        TodoRequest request = new TodoRequest("Title", "Description");
        mockMvc.perform(put("/api/v1/todos/00000000-0000-0000-0000-000000000000")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isNotFound());

        // Try to delete non-existent todo
        mockMvc.perform(delete("/api/v1/todos/00000000-0000-0000-0000-000000000000"))
            .andExpect(status().isNotFound());
    }

    @Test
    void shouldTrimWhitespaceFromTitleAndDescription() throws Exception {
        // Create todo with leading/trailing whitespace
        TodoRequest request = new TodoRequest("  Trimmed Title  ", "  Trimmed Description  ");

        MvcResult result = mockMvc.perform(post("/api/v1/todos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andReturn();

        TodoResponse createdTodo = objectMapper.readValue(
            result.getResponse().getContentAsString(),
            TodoResponse.class
        );

        // Verify whitespace was trimmed in database
        Todo savedTodo = todoRepository.findById(createdTodo.id()).orElseThrow();
        assertThat(savedTodo.getTitle()).isEqualTo("Trimmed Title");
        assertThat(savedTodo.getDescription()).isEqualTo("Trimmed Description");
    }

    @Test
    void shouldBeIdempotentWhenCompletingAlreadyCompletedTodo() throws Exception {
        // Create and complete a todo
        Todo todo = new Todo("Todo", "Description");
        LocalDateTime completionTime = LocalDateTime.now();
        todo.setDateCompleted(completionTime);
        Todo savedTodo = todoRepository.save(todo);
        entityManager.flush();

        LocalDateTime originalCompletionTime = completionTime;

        // Complete again
        mockMvc.perform(patch("/api/v1/todos/{id}/complete", savedTodo.getId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.completed").value(true));

        // Verify completion time didn't change
        Todo stillCompletedTodo = todoRepository.findById(savedTodo.getId()).orElseThrow();
        assertThat(stillCompletedTodo.getDateCompleted()).isEqualTo(originalCompletionTime);
    }

    @Test
    void shouldAllowDeletingCompletedTodo() throws Exception {
        // Create completed todo
        Todo todo = new Todo("Completed Todo", "Description");
        todo.setDateCompleted(LocalDateTime.now());
        Todo savedTodo = todoRepository.save(todo);

        // Delete should succeed
        mockMvc.perform(delete("/api/v1/todos/{id}", savedTodo.getId()))
            .andExpect(status().isNoContent());

        // Verify deleted
        assertThat(todoRepository.findById(savedTodo.getId())).isEmpty();
    }

    @Test
    void shouldVerifyDatabaseSchemaWithLiquibase() {
        // This test verifies that Liquibase migrations were successfully applied
        // by checking that we can perform basic CRUD operations

        // Create
        Todo todo = new Todo("Schema Test", "Verify Liquibase migrations");
        Todo saved = todoRepository.save(todo);
        entityManager.flush();
        entityManager.refresh(saved);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getDateCreated()).isNotNull();
        assertThat(saved.getDateCompleted()).isNull();

        // Read
        Todo found = todoRepository.findById(saved.getId()).orElseThrow();
        assertThat(found.getTitle()).isEqualTo("Schema Test");

        // Update
        found.setTitle("Updated Schema Test");
        Todo updated = todoRepository.save(found);
        assertThat(updated.getTitle()).isEqualTo("Updated Schema Test");

        // Delete
        todoRepository.deleteById(saved.getId());
        assertThat(todoRepository.findById(saved.getId())).isEmpty();
    }
}
