# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

This is a **complete RESTful Todo API** built with Spring Boot 3.5.6, Java 21, PostgreSQL, and Liquibase. The application is production-ready with comprehensive test coverage, Docker support, and database migration management.

The base package is `net.malevy.todo` and follows a standard layered architecture (Controller → Service → Repository → Entity).

## Build System

This project uses Gradle 8.14.3 with the Gradle wrapper. All Gradle commands should be run via the wrapper scripts.

### Common Commands

**Build the project:**
```bash
./gradlew build
```

**Run tests (does NOT require Docker):**
```bash
./gradlew test
```

**Run the application (requires PostgreSQL):**
```bash
# Start PostgreSQL first
docker-compose up -d postgres

# Run with dev profile
./gradlew bootRun --args='--spring.profiles.active=dev'
```

**Clean build artifacts:**
```bash
./gradlew clean
```

**Run a single test class:**
```bash
./gradlew test --tests net.malevy.todo.repository.TodoRepositoryTest
```

**Run a specific test method:**
```bash
./gradlew test --tests "net.malevy.todo.repository.TodoRepositoryTest.shouldSaveTodo"
```

## Architecture

### Layered Architecture

```
Controller → Service → Repository → Entity
```

- **Controllers** (`net.malevy.todo.controller`): REST API endpoints at `/api/v1/todos`
- **Services** (`net.malevy.todo.service`): Business logic layer with interface and implementation
- **Repositories** (`net.malevy.todo.repository`): JPA data access layer
- **Entities** (`net.malevy.todo.entity`): JPA entities with UUID primary keys
- **DTOs** (`net.malevy.todo.dto`): Request/Response objects for API
- **Mappers** (`net.malevy.todo.mapper`): Entity ↔ DTO conversion
- **Exceptions** (`net.malevy.todo.exception`): Custom exceptions with global exception handler

### Key Design Decisions

1. **UUID Primary Keys**: Uses JPA 3.1+ native UUID generation (not @GeneratedValue)
2. **Liquibase for Schema**: Database schema managed by Liquibase, Hibernate DDL set to `validate`
3. **EmbeddedPostgres for Tests**: All tests use EmbeddedPostgres - **NO Docker required for testing**
4. **YAML Configuration**: Uses `.yml` files (not `.properties`)
5. **Entity Manager Flush**: Service layer uses `entityManager.flush()` and `refresh()` after save to ensure @CreationTimestamp is populated

## Configuration Files

All configuration uses **YAML format**:

- `src/main/resources/application.yml` - Main application configuration
- `src/main/resources/application-dev.yml` - Development profile (PostgreSQL connection)
- `src/test/resources/application-test.yml` - Test profile (overridden by EmbeddedPostgres)

**IMPORTANT**: Do NOT create `.properties` files. This project uses YAML exclusively.

## Database

### PostgreSQL via Docker

```bash
# Start PostgreSQL
docker-compose up -d postgres

# Stop PostgreSQL
docker-compose down
```

Database connection (dev profile):
- URL: `jdbc:postgresql://localhost:5432/tododb`
- Username: `todouser`
- Password: `todopass`

### Schema Management

- **Liquibase** manages all schema changes
- Changelog: `src/main/resources/db/changelog/db.changelog-master.yaml`
- Hibernate DDL mode: `validate` (Liquibase is the source of truth)
- Liquibase runs automatically on application startup

## Testing Strategy

### IMPORTANT: Tests Do NOT Require Docker

All tests use **EmbeddedPostgres**, which provides a fast, in-process PostgreSQL instance. Tests will run on any machine with Java 21, even without Docker.

### Test Layers

1. **Repository Tests** (`@DataJpaTest`):
   - Tests JPA repositories with EmbeddedPostgres
   - Example: `TodoRepositoryTest.java`

2. **Service Tests** (Unit tests):
   - Tests business logic with Mockito mocks
   - Example: `TodoServiceTest.java`

3. **Controller Tests** (`@WebMvcTest`):
   - Tests REST API endpoints with MockMvc
   - Uses `@MockitoBean` (NOT deprecated `@MockBean`)
   - Example: `TodoControllerTest.java`

4. **Integration Tests** (`@SpringBootTest`):
   - Full application context tests
   - Uses EmbeddedPostgres with Liquibase migrations
   - Example: `TodoIntegrationTest.java`

### Test Configuration

- **EmbeddedPostgresConfiguration.java**: Provides EmbeddedPostgres DataSource
- Spring Boot automatically runs Liquibase migrations against EmbeddedPostgres
- All 41 tests pass in ~12 seconds

## Docker Support

### Building Docker Image

The project includes a multi-stage Dockerfile:

```bash
# Build with default user (1000:1000)
docker build -t todo-app:latest .

# Build with current user's UID/GID (recommended)
./build-jar.sh
```

**Important Docker Details:**
- Dockerfile uses `ARG CURRENT_USER` in `UID:GID` format (e.g., `1000:1000`)
- Build process runs `gradle clean build test` - all tests must pass
- Final image runs as non-root user `appuser` with specified UID/GID
- Image size: ~510MB (alpine-based JRE)

### Docker Build Script

`build-jar.sh` automatically detects your user's UID/GID and builds the image with matching permissions.

## Dependencies

### Key Libraries

- **Spring Boot 3.5.6**
  - spring-boot-starter-web
  - spring-boot-starter-data-jpa
  - spring-boot-starter-validation
- **PostgreSQL Driver** (runtime)
- **Liquibase** (database migrations)
- **EmbeddedPostgres 2.0.7** (test-only, no Docker dependency)
- **JUnit 5** (testing framework)
- **AssertJ** (test assertions)
- **Mockito** (mocking framework)

**IMPORTANT**: This project does NOT use Testcontainers. All Testcontainers dependencies have been removed.

## Business Rules

1. **Todo Creation**: `dateCreated` is auto-set via `@CreationTimestamp`
2. **Todo Completion**: `dateCompleted` is set when marking complete
3. **Completed Todos**: CANNOT be updated (returns 409 Conflict)
4. **Completed Todos**: CAN be deleted
5. **Complete Endpoint**: PATCH `/api/v1/todos/{id}/complete` is idempotent
6. **No Uncomplete**: There is no operation to mark a todo as incomplete

## API Endpoints

All endpoints are prefixed with `/api/v1/todos`:

- `GET /api/v1/todos` - Get all todos
- `GET /api/v1/todos?status=incomplete` - Filter incomplete
- `GET /api/v1/todos?status=complete` - Filter complete
- `GET /api/v1/todos/{id}` - Get by ID
- `POST /api/v1/todos` - Create todo
- `PUT /api/v1/todos/{id}` - Update todo (fails if completed)
- `PATCH /api/v1/todos/{id}/complete` - Mark as complete
- `DELETE /api/v1/todos/{id}` - Delete todo

## Common Issues & Solutions

### Issue: @CreationTimestamp not populating in tests

**Solution**: The service layer uses `entityManager.flush()` and `entityManager.refresh()` after saving entities. This ensures JPA callbacks like `@CreationTimestamp` are triggered.

```java
Todo savedTodo = todoRepository.save(todo);
entityManager.flush();
entityManager.refresh(savedTodo);
```

### Issue: Test failures about Docker

**Solution**: Tests do NOT require Docker. They use EmbeddedPostgres. If you see Docker-related errors, ensure you're using `EmbeddedPostgresConfiguration`, not `TestcontainersConfiguration`.

### Issue: Deprecated @MockBean warning

**Solution**: Use `@MockitoBean` from `org.springframework.test.context.bean.override.mockito`, not the deprecated `@MockBean`.

## Java Version

The project uses **Java 21** via Gradle toolchain configuration. Ensure you have JDK 21 installed or the Gradle toolchain will automatically provision it.

## Future Enhancements

See `plan.md` for potential enhancements like pagination, search, authentication, API documentation (OpenAPI/Swagger), and caching.

## Important Notes for AI Agents

1. **Always use YAML** for configuration files, never `.properties`
2. **Tests don't need Docker** - use EmbeddedPostgres exclusively
3. **Use @MockitoBean** not @MockBean in tests
4. **EntityManager flush/refresh** is required after save operations in the service layer
5. **Liquibase is the source of truth** for schema - never modify entity schema without a Liquibase changeset
6. **UUID generation** uses JPA 3.1+ native approach, not @GeneratedValue
7. **Docker builds run tests** - the build will fail if tests don't pass
