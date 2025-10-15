package net.malevy.todo.repository;

import net.malevy.todo.entity.Todo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface TodoRepository extends JpaRepository<Todo, UUID> {

    /**
     * Find all incomplete todos (dateCompleted is null)
     */
    List<Todo> findByDateCompletedIsNull();

    /**
     * Find all completed todos (dateCompleted is not null)
     */
    List<Todo> findByDateCompletedIsNotNull();
}
