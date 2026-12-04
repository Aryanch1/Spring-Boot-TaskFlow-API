# TaskFlow API

A REST API for managing **projects** and their **tasks**, built with Spring Boot 3 and Java 17. It supports full CRUD for projects and tasks, task filtering by status, priority and project, status transitions, per-project progress summaries, bean validation, and a consistent JSON error format.

## Tech stack

- **Java 17**
- **Spring Boot 3.3.5** (Spring Web, Spring Data JPA, Spring Validation)
- **H2** in-memory database (no external database to install; data resets on restart)
- **Maven** build
- **JUnit 5 + MockMvc** integration tests

## How to run

Prerequisites: **JDK 17+** and **Maven 3.9+**.

```bash
mvn spring-boot:run
```

Or build a runnable jar first:

```bash
mvn clean package
java -jar target/taskflow-api-1.0.0.jar
```

The API is then available at **http://localhost:8080**. The H2 web console is at http://localhost:8080/h2-console (JDBC URL `jdbc:h2:mem:taskflowdb`, user `sa`, empty password).

### Seed data

On startup the API seeds itself with demo data, so it answers real queries immediately:

- **Project 1 "Website Redesign"** with 3 tasks (one TODO, one IN_PROGRESS, one DONE)
- **Project 2 "Mobile App Launch"** with 3 tasks (two TODO, one IN_PROGRESS)

## Endpoints

| Method | Path | Description | Success code |
|---|---|---|---|
| POST | `/api/projects` | Create a project | 201 |
| GET | `/api/projects` | List all projects | 200 |
| GET | `/api/projects/{id}` | Get one project | 200 |
| PUT | `/api/projects/{id}` | Update a project | 200 |
| DELETE | `/api/projects/{id}` | Delete a project and all its tasks | 204 |
| GET | `/api/projects/{id}/summary` | Task counts by status for a project | 200 |
| POST | `/api/projects/{projectId}/tasks` | Create a task in a project | 201 |
| GET | `/api/projects/{projectId}/tasks` | List a project's tasks | 200 |
| GET | `/api/projects/{projectId}/tasks/{taskId}` | Get one task | 200 |
| PUT | `/api/projects/{projectId}/tasks/{taskId}` | Update a task | 200 |
| PATCH | `/api/projects/{projectId}/tasks/{taskId}/status` | Change a task's status | 200 |
| DELETE | `/api/projects/{projectId}/tasks/{taskId}` | Delete a task | 204 |
| GET | `/api/tasks` | Search tasks; optional filters `status`, `priority`, `projectId` | 200 |

Task fields: `status` is one of `TODO`, `IN_PROGRESS`, `DONE`; `priority` is one of `LOW`, `MEDIUM`, `HIGH`. When creating a task, `status` defaults to `TODO` and `priority` to `MEDIUM`.

Errors are consistent: missing resources return **404**, invalid input returns **400** with per-field messages, both in the same error body shape (see examples below).

## Examples (real responses from a running instance)

### List projects

```bash
curl http://localhost:8080/api/projects
```

```json
[
  {
    "id": 1,
    "name": "Website Redesign",
    "description": "Rebuild the marketing site with the new brand and a faster checkout flow",
    "createdAt": "2026-12-04T23:27:25.895848"
  },
  {
    "id": 2,
    "name": "Mobile App Launch",
    "description": "Ship the first iOS and Android release of the customer app",
    "createdAt": "2026-12-04T23:27:27.475915"
  }
]
```

### Create a project (201)

```bash
curl -X POST http://localhost:8080/api/projects \
  -H "Content-Type: application/json" \
  -d '{"name":"Home Renovation","description":"Kitchen and bathroom remodel"}'
```

```json
{"id":3,"name":"Home Renovation","description":"Kitchen and bathroom remodel","createdAt":"2026-12-04T23:27:34.486355607"}
```

### Project summary

```bash
curl http://localhost:8080/api/projects/1/summary
```

```json
{
  "projectId": 1,
  "projectName": "Website Redesign",
  "totalTasks": 3,
  "todo": 1,
  "inProgress": 1,
  "done": 1
}
```

### Filter tasks by status

```bash
curl "http://localhost:8080/api/tasks?status=DONE"
```

```json
[
  {
    "id": 3,
    "projectId": 1,
    "title": "Set up analytics",
    "details": "Page views, signup funnel and checkout conversion events",
    "status": "DONE",
    "priority": "LOW",
    "dueDate": "2026-12-02",
    "createdAt": "2026-12-04T23:27:27.576943",
    "updatedAt": "2026-12-04T23:27:27.576943"
  }
]
```

### Move a task through the workflow (PATCH)

```bash
curl -X PATCH http://localhost:8080/api/projects/1/tasks/2/status \
  -H "Content-Type: application/json" \
  -d '{"status":"IN_PROGRESS"}'
```

```json
{"id":2,"projectId":1,"title":"Migrate blog content","details":"Move 120 posts from the old CMS and set up redirects","status":"IN_PROGRESS","priority":"MEDIUM","dueDate":"2026-12-16","createdAt":"2026-12-04T23:27:27.567199","updatedAt":"2026-12-04T23:27:40.384026543"}
```

### Not found (404)

```bash
curl http://localhost:8080/api/projects/999
```

```json
{"timestamp":"2026-12-04T23:27:36.094504558","status":404,"error":"Not Found","message":"Project not found with id 999","path":"/api/projects/999"}
```

### Validation failure (400)

```bash
curl -X POST http://localhost:8080/api/projects \
  -H "Content-Type: application/json" \
  -d '{"name":""}'
```

```json
{"timestamp":"2026-12-04T23:27:40.577793493","status":400,"error":"Bad Request","message":"Validation failed","path":"/api/projects","fieldErrors":{"name":"name is required"}}
```

## How it works

The code follows the standard layered Spring Boot structure:

- **Controller** (`controller/`) — HTTP layer only. Maps requests to service calls, returns DTOs, sets status codes (201 on create, 204 on delete).
- **Service** (`service/`) — the business rules live here:
  - a task can only be created under a project that exists (otherwise 404),
  - deleting a project deletes all of its tasks,
  - the project summary counts are computed from the stored tasks by status,
  - a task fetched or changed through the wrong project id is a 404.
- **Repository** (`repository/`) — Spring Data JPA interfaces, including a JPQL query behind `GET /api/tasks` that applies whichever of the status / priority / projectId filters were provided.
- **Entity** (`model/`) — JPA entities `Project` and `Task` (a task belongs to exactly one project) plus the `TaskStatus` and `TaskPriority` enums. `createdAt` / `updatedAt` are maintained by JPA lifecycle callbacks.
- **DTO** (`dto/`) — request/response records keep the API shape separate from the entities. Requests carry bean-validation annotations (`@NotBlank`, `@Size`); responses are built from entities in one place.
- **Error handling** (`exception/`) — a single `@RestControllerAdvice` turns "not found" exceptions into 404 bodies, validation failures into 400 bodies with a `fieldErrors` map, and malformed values (for example an unknown status name) into clean 400s.
- **Seed data** (`config/DataSeeder`) — a `CommandLineRunner` that inserts the two demo projects and six tasks on startup.

## Tests

28 integration tests (JUnit 5 + MockMvc against the full Spring context) cover project and task CRUD, validation failures (400), missing projects and tasks (404), the status / priority / projectId filters, status transitions, the project summary counts, and cascade deletion of tasks with their project.

```bash
mvn test
```

Real result:

```
[INFO] Tests run: 28, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

## Project structure

```
src/main/java/com/aryanmouli/taskflow/
├── TaskflowApplication.java      # entry point
├── config/
│   └── DataSeeder.java           # demo data on startup
├── controller/
│   ├── ProjectController.java    # /api/projects CRUD + summary
│   └── TaskController.java       # /api/projects/{id}/tasks + /api/tasks search
├── dto/                          # request/response records + error body
├── exception/
│   ├── GlobalExceptionHandler.java
│   └── ResourceNotFoundException.java
├── model/                        # Project, Task, TaskStatus, TaskPriority
├── repository/                   # Spring Data JPA repositories
└── service/                      # business rules
src/main/resources/
└── application.properties        # H2 + JPA configuration
src/test/java/com/aryanmouli/taskflow/
├── ProjectControllerTests.java   # 12 tests
└── TaskControllerTests.java      # 16 tests
```

## License

MIT — see [LICENSE](LICENSE). Copyright (c) 2026 Aryanmouli Cherupalli.
