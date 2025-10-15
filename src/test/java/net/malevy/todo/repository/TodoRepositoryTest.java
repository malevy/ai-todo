package net.malevy.todo.repository;

import jakarta.persistence.EntityManager;
import net.malevy.todo.EmbeddedPostgresConfiguration;
import net.malevy.todo.entity.Todo;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(EmbeddedPostgresConfiguration.class)
class TodoRepositoryTest {

    @Autowired
    private TodoRepository todoRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldSaveTodo() {
        // Given
        Todo todo = new Todo("Test Todo", "Test Description");

        // When
        Todo savedTodo = todoRepository.save(todo);
        entityManager.flush();
        entityManager.refresh(savedTodo);

        // Then
        assertThat(savedTodo.getId()).isNotNull();
        assertThat(savedTodo.getTitle()).isEqualTo("Test Todo");
        assertThat(savedTodo.getDescription()).isEqualTo("Test Description");
        assertThat(savedTodo.getDateCreated()).isNotNull();
        assertThat(savedTodo.getDateCompleted()).isNull();
    }

    @Test
    void shouldFindTodoById() {
        // Given
        Todo todo = new Todo("Find Me", "Description");
        Todo savedTodo = todoRepository.save(todo);

        // When
        Optional<Todo> foundTodo = todoRepository.findById(savedTodo.getId());

        // Then
        assertThat(foundTodo).isPresent();
        assertThat(foundTodo.get().getTitle()).isEqualTo("Find Me");
    }

    @Test
    void shouldFindIncompleteTodos() {
        // Given
        Todo incompleteTodo1 = new Todo("Incomplete 1", "Description 1");
        Todo incompleteTodo2 = new Todo("Incomplete 2", "Description 2");
        Todo completedTodo = new Todo("Completed", "Description 3");
        completedTodo.setDateCompleted(LocalDateTime.now());

        todoRepository.save(incompleteTodo1);
        todoRepository.save(incompleteTodo2);
        todoRepository.save(completedTodo);

        // When
        List<Todo> incompleteTodos = todoRepository.findByDateCompletedIsNull();

        // Then
        assertThat(incompleteTodos).hasSize(2);
        assertThat(incompleteTodos)
            .extracting(Todo::getTitle)
            .containsExactlyInAnyOrder("Incomplete 1", "Incomplete 2");
    }

    @Test
    void shouldFindCompletedTodos() {
        // Given
        Todo incompleteTodo = new Todo("Incomplete", "Description 1");
        Todo completedTodo1 = new Todo("Completed 1", "Description 2");
        completedTodo1.setDateCompleted(LocalDateTime.now());
        Todo completedTodo2 = new Todo("Completed 2", "Description 3");
        completedTodo2.setDateCompleted(LocalDateTime.now());

        todoRepository.save(incompleteTodo);
        todoRepository.save(completedTodo1);
        todoRepository.save(completedTodo2);

        // When
        List<Todo> completedTodos = todoRepository.findByDateCompletedIsNotNull();

        // Then
        assertThat(completedTodos).hasSize(2);
        assertThat(completedTodos)
            .extracting(Todo::getTitle)
            .containsExactlyInAnyOrder("Completed 1", "Completed 2");
    }

    @Test
    void shouldDeleteTodo() {
        // Given
        Todo todo = new Todo("Delete Me", "Description");
        Todo savedTodo = todoRepository.save(todo);

        // When
        todoRepository.deleteById(savedTodo.getId());

        // Then
        Optional<Todo> deletedTodo = todoRepository.findById(savedTodo.getId());
        assertThat(deletedTodo).isEmpty();
    }

    @Test
    void shouldUpdateTodo() {
        // Given
        Todo todo = new Todo("Original Title", "Original Description");
        Todo savedTodo = todoRepository.save(todo);

        // When
        savedTodo.setTitle("Updated Title");
        savedTodo.setDescription("Updated Description");
        Todo updatedTodo = todoRepository.save(savedTodo);

        // Then
        assertThat(updatedTodo.getTitle()).isEqualTo("Updated Title");
        assertThat(updatedTodo.getDescription()).isEqualTo("Updated Description");
    }
}
