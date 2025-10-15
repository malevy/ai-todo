package net.malevy.todo.service;

import net.malevy.todo.dto.TodoRequest;
import net.malevy.todo.dto.TodoResponse;

import java.util.List;
import java.util.UUID;

public interface TodoService {

    TodoResponse createTodo(TodoRequest request);

    List<TodoResponse> findAllTodos(String status);

    TodoResponse findTodoById(UUID id);

    TodoResponse updateTodo(UUID id, TodoRequest request);

    void deleteTodo(UUID id);

    TodoResponse completeTodo(UUID id);
}
