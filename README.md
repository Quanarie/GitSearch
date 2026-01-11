# GitSearch

Application acts as a proxy for GitHub API to fetch user repositories along with their branches, filtering out forked repositories.

## Prerequisites

- Java 25
- Gradle 9.0.0

## Tech Stack

- Java 25
- Spring Boot 4.0.1
- WireMock

## Build

```bash
./gradlew clean build
```

## Run

```bash
./gradlew bootRun
```

Server starts on `http://localhost:8080`

## Test

```bash
./gradlew test
```

## API

### Get User Repositories

```
GET /api/repos/{username}
```

Returns list of non-forked repositories with branches.

**Example:**

```bash
curl http://localhost:8080/api/repos/octocat
```

**Success Response (200):**

```json
[
  {
    "repositoryName": "Hello-World",
    "ownerLogin": "octocat",
    "branches": [
      {
        "name": "main",
        "lastCommitSha": "abc123"
      }
    ]
  }
]
```

**Error Response (404):**

```json
{
  "status": 404,
  "message": "Resource not found"
}
```

## Design

- **Architecture:** Controller/Service/Client pattern
- **Exception Handling:** Custom `NotFoundException` caught by global exception handler
- **Testing:** Integration tests with WireMock stubbing GitHub API
