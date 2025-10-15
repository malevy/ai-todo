# API Examples

This document provides curl examples for all available API endpoints in the Todo application.

## Base URL

```
http://localhost:8080/api/v1/todos
```

## Prerequisites

Make sure the application is running:

```bash
# Start the database
docker-compose up -d

# Run the application with dev profile
./gradlew bootRun --args='--spring.profiles.active=dev'
```

## API Endpoints

### 1. Create a Todo

**Request:**
```bash
curl -X POST http://localhost:8080/api/v1/todos \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Buy groceries",
    "description": "Milk, eggs, bread, cheese"
  }'
```

**Response (201 Created):**
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "title": "Buy groceries",
  "description": "Milk, eggs, bread, cheese",
  "dateCreated": "2025-10-14T19:30:00",
  "dateCompleted": null,
  "completed": false
}
```

### 2. Get All Todos

**Request:**
```bash
curl http://localhost:8080/api/v1/todos
```

**Response (200 OK):**
```json
[
  {
    "id": "550e8400-e29b-41d4-a716-446655440000",
    "title": "Buy groceries",
    "description": "Milk, eggs, bread, cheese",
    "dateCreated": "2025-10-14T19:30:00",
    "dateCompleted": null,
    "completed": false
  },
  {
    "id": "660e8400-e29b-41d4-a716-446655440001",
    "title": "Complete project",
    "description": "Finish the Spring Boot todo application",
    "dateCreated": "2025-10-14T18:15:00",
    "dateCompleted": "2025-10-14T20:00:00",
    "completed": true
  }
]
```

### 3. Get Incomplete Todos Only

**Request:**
```bash
curl http://localhost:8080/api/v1/todos?status=incomplete
```

**Response (200 OK):**
```json
[
  {
    "id": "550e8400-e29b-41d4-a716-446655440000",
    "title": "Buy groceries",
    "description": "Milk, eggs, bread, cheese",
    "dateCreated": "2025-10-14T19:30:00",
    "dateCompleted": null,
    "completed": false
  }
]
```

### 4. Get Complete Todos Only

**Request:**
```bash
curl http://localhost:8080/api/v1/todos?status=complete
```

**Response (200 OK):**
```json
[
  {
    "id": "660e8400-e29b-41d4-a716-446655440001",
    "title": "Complete project",
    "description": "Finish the Spring Boot todo application",
    "dateCreated": "2025-10-14T18:15:00",
    "dateCompleted": "2025-10-14T20:00:00",
    "completed": true
  }
]
```

### 5. Get a Specific Todo

**Request:**
```bash
curl http://localhost:8080/api/v1/todos/550e8400-e29b-41d4-a716-446655440000
```

**Response (200 OK):**
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "title": "Buy groceries",
  "description": "Milk, eggs, bread, cheese",
  "dateCreated": "2025-10-14T19:30:00",
  "dateCompleted": null,
  "completed": false
}
```

**Error Response (404 Not Found):**
```json
{
  "timestamp": "2025-10-14T20:15:30",
  "status": 404,
  "error": "Not Found",
  "message": "Todo not found with id: 550e8400-e29b-41d4-a716-446655440000",
  "path": "/api/v1/todos/550e8400-e29b-41d4-a716-446655440000"
}
```

### 6. Update a Todo

**Request:**
```bash
curl -X PUT http://localhost:8080/api/v1/todos/550e8400-e29b-41d4-a716-446655440000 \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Buy groceries",
    "description": "Milk, eggs, bread, cheese, and apples"
  }'
```

**Response (200 OK):**
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "title": "Buy groceries",
  "description": "Milk, eggs, bread, cheese, and apples",
  "dateCreated": "2025-10-14T19:30:00",
  "dateCompleted": null,
  "completed": false
}
```

**Error Response (409 Conflict) - Cannot update completed todo:**
```json
{
  "timestamp": "2025-10-14T20:15:30",
  "status": 409,
  "error": "Conflict",
  "message": "Todo is already completed and cannot be edited: 550e8400-e29b-41d4-a716-446655440000",
  "path": "/api/v1/todos/550e8400-e29b-41d4-a716-446655440000"
}
```

### 7. Mark Todo as Complete

**Request:**
```bash
curl -X PATCH http://localhost:8080/api/v1/todos/550e8400-e29b-41d4-a716-446655440000/complete
```

**Response (200 OK):**
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "title": "Buy groceries",
  "description": "Milk, eggs, bread, cheese, and apples",
  "dateCreated": "2025-10-14T19:30:00",
  "dateCompleted": "2025-10-14T20:15:30",
  "completed": true
}
```

**Note:** This endpoint is idempotent - calling it multiple times on an already completed todo will return 200 OK without error.

### 8. Delete a Todo

**Request:**
```bash
curl -X DELETE http://localhost:8080/api/v1/todos/550e8400-e29b-41d4-a716-446655440000
```

**Response (204 No Content):**
```
(No response body)
```

**Error Response (404 Not Found):**
```json
{
  "timestamp": "2025-10-14T20:15:30",
  "status": 404,
  "error": "Not Found",
  "message": "Todo not found with id: 550e8400-e29b-41d4-a716-446655440000",
  "path": "/api/v1/todos/550e8400-e29b-41d4-a716-446655440000"
}
```

**Note:** Completed todos can still be deleted.

## Validation Examples

### Invalid Request - Blank Title

**Request:**
```bash
curl -X POST http://localhost:8080/api/v1/todos \
  -H "Content-Type: application/json" \
  -d '{
    "title": "",
    "description": "This should fail"
  }'
```

**Response (400 Bad Request):**
```json
{
  "timestamp": "2025-10-14T20:15:30",
  "status": 400,
  "error": "Bad Request",
  "message": "Title is required",
  "path": "/api/v1/todos"
}
```

### Invalid Request - Title Too Long

**Request:**
```bash
curl -X POST http://localhost:8080/api/v1/todos \
  -H "Content-Type: application/json" \
  -d '{
    "title": "'"$(printf 'a%.0s' {1..256})"'",
    "description": "Title is too long"
  }'
```

**Response (400 Bad Request):**
```json
{
  "timestamp": "2025-10-14T20:15:30",
  "status": 400,
  "error": "Bad Request",
  "message": "Title must be 1-255 characters",
  "path": "/api/v1/todos"
}
```

## Testing the API

You can use these curl commands to test the API, or import them into tools like:
- **Postman**: Create a new collection and import the curl commands
- **Insomnia**: Use the curl import feature
- **HTTPie**: Convert curl commands to HTTPie syntax

## Response Status Codes

| Status Code | Description |
|------------|-------------|
| 200 OK | Successful GET, PUT, or PATCH request |
| 201 Created | Successful POST request (todo created) |
| 204 No Content | Successful DELETE request |
| 400 Bad Request | Validation error in request body |
| 404 Not Found | Todo with specified ID not found |
| 409 Conflict | Attempted to update a completed todo |
| 500 Internal Server Error | Unexpected server error |
