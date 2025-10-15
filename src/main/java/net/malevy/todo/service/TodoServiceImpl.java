package net.malevy.todo.service;

import jakarta.persistence.EntityManager;
import net.malevy.todo.dto.TodoRequest;
import net.malevy.todo.dto.TodoResponse;
import net.malevy.todo.entity.Todo;
import net.malevy.todo.exception.TodoAlreadyCompletedException;
import net.malevy.todo.exception.TodoNotFoundException;
import net.malevy.todo.mapper.TodoMapper;
import net.malevy.todo.repository.TodoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class TodoServiceImpl implements TodoService {

    private final TodoRepository todoRepository;
    private final TodoMapper todoMapper;
    private final EntityManager entityManager;

    public TodoServiceImpl(TodoRepository todoRepository, TodoMapper todoMapper, EntityManager entityManager) {
        this.todoRepository = todoRepository;
        this.todoMapper = todoMapper;
        this.entityManager = entityManager;
    }

    @Override
    public TodoResponse createTodo(TodoRequest request) {
        Todo todo = todoMapper.toEntity(request);
        Todo savedTodo = todoRepository.save(todo);
        entityManager.flush();
        entityManager.refresh(savedTodo);
        return todoMapper.toResponse(savedTodo);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TodoResponse> findAllTodos(String status) {
        List<Todo> todos;

        if (status == null) {
            todos = todoRepository.findAll();
        } else if ("incomplete".equalsIgnoreCase(status)) {
            todos = todoRepository.findByDateCompletedIsNull();
        } else if ("complete".equalsIgnoreCase(status)) {
            todos = todoRepository.findByDateCompletedIsNotNull();
        } else {
            todos = todoRepository.findAll();
        }

        return todos.stream()
                .map(todoMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public TodoResponse findTodoById(UUID id) {
        Todo todo = todoRepository.findById(id)
                .orElseThrow(() -> new TodoNotFoundException(id));
        return todoMapper.toResponse(todo);
    }

    @Override
    public TodoResponse updateTodo(UUID id, TodoRequest request) {
        Todo todo = todoRepository.findById(id)
                .orElseThrow(() -> new TodoNotFoundException(id));

        if (todo.getDateCompleted() != null) {
            throw new TodoAlreadyCompletedException(id);
        }

        todoMapper.updateEntity(todo, request);
        Todo updatedTodo = todoRepository.save(todo);
        return todoMapper.toResponse(updatedTodo);
    }

    @Override
    public void deleteTodo(UUID id) {
        if (!todoRepository.existsById(id)) {
            throw new TodoNotFoundException(id);
        }
        todoRepository.deleteById(id);
    }

    @Override
    public TodoResponse completeTodo(UUID id) {
        Todo todo = todoRepository.findById(id)
                .orElseThrow(() -> new TodoNotFoundException(id));

        // Idempotent: if already completed, just return it
        if (todo.getDateCompleted() == null) {
            todo.setDateCompleted(LocalDateTime.now());
            todo = todoRepository.save(todo);
        }

        return todoMapper.toResponse(todo);
    }
}
