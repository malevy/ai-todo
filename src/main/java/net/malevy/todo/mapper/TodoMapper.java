package net.malevy.todo.mapper;

import net.malevy.todo.dto.TodoRequest;
import net.malevy.todo.dto.TodoResponse;
import net.malevy.todo.entity.Todo;
import org.springframework.stereotype.Component;

@Component
public class TodoMapper {

    public TodoResponse toResponse(Todo entity) {
        return new TodoResponse(
            entity.getId(),
            entity.getTitle(),
            entity.getDescription(),
            entity.getDateCreated(),
            entity.getDateCompleted(),
            entity.getDateCompleted() != null
        );
    }

    public Todo toEntity(TodoRequest request) {
        Todo todo = new Todo();
        todo.setTitle(request.title().strip());
        todo.setDescription(request.description() != null ?
            request.description().strip() : null);
        return todo;
    }

    public void updateEntity(Todo entity, TodoRequest request) {
        entity.setTitle(request.title().strip());
        entity.setDescription(request.description() != null ?
            request.description().strip() : null);
    }
}
