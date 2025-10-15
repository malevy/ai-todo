package net.malevy.todo.service;

import jakarta.persistence.EntityManager;
import net.malevy.todo.dto.TodoRequest;
import net.malevy.todo.dto.TodoResponse;
import net.malevy.todo.entity.Todo;
import net.malevy.todo.exception.TodoAlreadyCompletedException;
import net.malevy.todo.exception.TodoNotFoundException;
import net.malevy.todo.mapper.TodoMapper;
import net.malevy.todo.repository.TodoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TodoServiceTest {

    @Mock
    private TodoRepository todoRepository;

    @Mock
    private TodoMapper todoMapper;

    @Mock
    private EntityManager entityManager;

    @InjectMocks
    private TodoServiceImpl todoService;

    private Todo todo;
    private TodoRequest todoRequest;
    private TodoResponse todoResponse;
    private UUID todoId;

    @BeforeEach
    void setUp() {
        todoId = UUID.randomUUID();
        todo = new Todo("Test Todo", "Test Description");
        todo.setId(todoId);

        todoRequest = new TodoRequest("Test Todo", "Test Description");
        todoResponse = new TodoResponse(
            todoId,
            "Test Todo",
            "Test Description",
            LocalDateTime.now(),
            null,
            false
        );
    }

    @Test
    void shouldCreateTodo() {
        // Given
        when(todoMapper.toEntity(todoRequest)).thenReturn(todo);
        when(todoRepository.save(todo)).thenReturn(todo);
        when(todoMapper.toResponse(todo)).thenReturn(todoResponse);

        // When
        TodoResponse result = todoService.createTodo(todoRequest);

        // Then
        assertThat(result).isEqualTo(todoResponse);
        verify(todoMapper).toEntity(todoRequest);
        verify(todoRepository).save(todo);
        verify(todoMapper).toResponse(todo);
    }

    @Test
    void shouldFindAllTodos() {
        // Given
        List<Todo> todos = List.of(todo);
        when(todoRepository.findAll()).thenReturn(todos);
        when(todoMapper.toResponse(todo)).thenReturn(todoResponse);

        // When
        List<TodoResponse> result = todoService.findAllTodos(null);

        // Then
        assertThat(result).hasSize(1);
        assertThat(result.get(0)).isEqualTo(todoResponse);
        verify(todoRepository).findAll();
    }

    @Test
    void shouldFindIncompleteTodos() {
        // Given
        List<Todo> todos = List.of(todo);
        when(todoRepository.findByDateCompletedIsNull()).thenReturn(todos);
        when(todoMapper.toResponse(todo)).thenReturn(todoResponse);

        // When
        List<TodoResponse> result = todoService.findAllTodos("incomplete");

        // Then
        assertThat(result).hasSize(1);
        verify(todoRepository).findByDateCompletedIsNull();
    }

    @Test
    void shouldFindCompleteTodos() {
        // Given
        List<Todo> todos = List.of(todo);
        when(todoRepository.findByDateCompletedIsNotNull()).thenReturn(todos);
        when(todoMapper.toResponse(todo)).thenReturn(todoResponse);

        // When
        List<TodoResponse> result = todoService.findAllTodos("complete");

        // Then
        assertThat(result).hasSize(1);
        verify(todoRepository).findByDateCompletedIsNotNull();
    }

    @Test
    void shouldFindTodoById() {
        // Given
        when(todoRepository.findById(todoId)).thenReturn(Optional.of(todo));
        when(todoMapper.toResponse(todo)).thenReturn(todoResponse);

        // When
        TodoResponse result = todoService.findTodoById(todoId);

        // Then
        assertThat(result).isEqualTo(todoResponse);
        verify(todoRepository).findById(todoId);
    }

    @Test
    void shouldThrowExceptionWhenTodoNotFound() {
        // Given
        when(todoRepository.findById(todoId)).thenReturn(Optional.empty());

        // When & Then
        assertThatThrownBy(() -> todoService.findTodoById(todoId))
            .isInstanceOf(TodoNotFoundException.class)
            .hasMessageContaining(todoId.toString());
    }

    @Test
    void shouldUpdateTodo() {
        // Given
        when(todoRepository.findById(todoId)).thenReturn(Optional.of(todo));
        when(todoRepository.save(todo)).thenReturn(todo);
        when(todoMapper.toResponse(todo)).thenReturn(todoResponse);

        // When
        TodoResponse result = todoService.updateTodo(todoId, todoRequest);

        // Then
        assertThat(result).isEqualTo(todoResponse);
        verify(todoMapper).updateEntity(todo, todoRequest);
        verify(todoRepository).save(todo);
    }

    @Test
    void shouldThrowExceptionWhenUpdatingCompletedTodo() {
        // Given
        todo.setDateCompleted(LocalDateTime.now());
        when(todoRepository.findById(todoId)).thenReturn(Optional.of(todo));

        // When & Then
        assertThatThrownBy(() -> todoService.updateTodo(todoId, todoRequest))
            .isInstanceOf(TodoAlreadyCompletedException.class)
            .hasMessageContaining(todoId.toString());
    }

    @Test
    void shouldDeleteTodo() {
        // Given
        when(todoRepository.existsById(todoId)).thenReturn(true);

        // When
        todoService.deleteTodo(todoId);

        // Then
        verify(todoRepository).existsById(todoId);
        verify(todoRepository).deleteById(todoId);
    }

    @Test
    void shouldThrowExceptionWhenDeletingNonExistentTodo() {
        // Given
        when(todoRepository.existsById(todoId)).thenReturn(false);

        // When & Then
        assertThatThrownBy(() -> todoService.deleteTodo(todoId))
            .isInstanceOf(TodoNotFoundException.class)
            .hasMessageContaining(todoId.toString());
    }

    @Test
    void shouldCompleteTodo() {
        // Given
        when(todoRepository.findById(todoId)).thenReturn(Optional.of(todo));
        when(todoRepository.save(todo)).thenReturn(todo);
        when(todoMapper.toResponse(todo)).thenReturn(todoResponse);

        // When
        TodoResponse result = todoService.completeTodo(todoId);

        // Then
        assertThat(result).isEqualTo(todoResponse);
        verify(todoRepository).save(todo);
    }

    @Test
    void shouldBeIdempotentWhenCompletingAlreadyCompletedTodo() {
        // Given
        todo.setDateCompleted(LocalDateTime.now());
        when(todoRepository.findById(todoId)).thenReturn(Optional.of(todo));
        when(todoMapper.toResponse(todo)).thenReturn(todoResponse);

        // When
        TodoResponse result = todoService.completeTodo(todoId);

        // Then
        assertThat(result).isEqualTo(todoResponse);
        verify(todoRepository, never()).save(any());
    }
}
