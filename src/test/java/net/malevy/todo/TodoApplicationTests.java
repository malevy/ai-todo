package net.malevy.todo;

import com.fasterxml.jackson.databind.ObjectMapper;
import net.malevy.todo.dto.TodoRequest;
import net.malevy.todo.dto.TodoResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Import(EmbeddedPostgresConfiguration.class)
class TodoApplicationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Test
	void contextLoads() {
	}

	@Test
	void shouldPerformFullTodoLifecycle() throws Exception {
		// Create a todo
		TodoRequest createRequest = new TodoRequest("Integration Test Todo", "Test Description");
		MvcResult createResult = mockMvc.perform(post("/api/v1/todos")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(createRequest)))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.title").value("Integration Test Todo"))
			.andExpect(jsonPath("$.completed").value(false))
			.andReturn();

		TodoResponse createdTodo = objectMapper.readValue(
			createResult.getResponse().getContentAsString(),
			TodoResponse.class
		);
		assertThat(createdTodo.id()).isNotNull();

		// Get the todo by ID
		mockMvc.perform(get("/api/v1/todos/{id}", createdTodo.id()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.title").value("Integration Test Todo"));

		// Update the todo
		TodoRequest updateRequest = new TodoRequest("Updated Title", "Updated Description");
		mockMvc.perform(put("/api/v1/todos/{id}", createdTodo.id())
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(updateRequest)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.title").value("Updated Title"));

		// Complete the todo
		mockMvc.perform(patch("/api/v1/todos/{id}/complete", createdTodo.id()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.completed").value(true))
			.andExpect(jsonPath("$.dateCompleted").exists());

		// Verify cannot update completed todo
		mockMvc.perform(put("/api/v1/todos/{id}", createdTodo.id())
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(updateRequest)))
			.andExpect(status().isConflict());

		// Get all todos
		mockMvc.perform(get("/api/v1/todos"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$").isArray());

		// Get completed todos
		mockMvc.perform(get("/api/v1/todos?status=complete"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$").isArray());

		// Delete the todo
		mockMvc.perform(delete("/api/v1/todos/{id}", createdTodo.id()))
			.andExpect(status().isNoContent());

		// Verify todo is deleted
		mockMvc.perform(get("/api/v1/todos/{id}", createdTodo.id()))
			.andExpect(status().isNotFound());
	}
}
