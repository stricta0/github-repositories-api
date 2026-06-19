# github-repositories-api

A small REST service that lists a GitHub user's **non-fork** repositories together with each
repository's branches and the SHA of the last commit on each branch. The application acts as a
thin proxy over the public GitHub REST API.

## Requirements

- Java 25
- Internet access (the service calls `https://api.github.com`)

The Gradle wrapper is included, so Gradle does not need to be installed.

## Tech stack

- Java 25
- Spring Boot 4 (Spring MVC, synchronous `RestClient` — no WebFlux)
- Gradle (Kotlin DSL)

## Endpoint

```
GET /users/{username}/repositories
```

### Success — `200 OK`

Lists every repository that is not a fork:

```json
[
  {
    "repositoryName": "hello-world",
    "ownerLogin": "octocat",
    "branches": [
      { "name": "main", "lastCommitSha": "f5a1b2c3..." },
      { "name": "develop", "lastCommitSha": "9d8e7f6a..." }
    ]
  }
]
```

### Unknown user — `404 Not Found`

```json
{
  "status": 404,
  "message": "GitHub user 'ghost-user' was not found"
}
```

## Run

```bash
./gradlew bootRun
```

Then:

```bash
curl http://localhost:8080/users/octocat/repositories
```

The backing GitHub URL is configurable via `github.base-url` (see `application.yml`).

## Test

```bash
./gradlew test
```

Tests are **integration tests only** — no mocking frameworks. A WireMock server emulates the
GitHub API, the application is started on a random port, and requests are made through the real
HTTP stack. Two business cases are covered:

1. Non-fork repositories are returned with their branches and last-commit SHAs (forks excluded).
2. A non-existing GitHub user produces the required `404` body.

## Design notes

- **Layers:** `GithubController` → `GithubService` → `GithubClient`. The client talks to GitHub,
  the service filters forks and maps to the response model, the controller exposes the endpoint.
- **Two model kinds:** DTOs that mirror the GitHub payloads (`Github*Dto`) and the business
  responses returned by this API (`RepositoryResponse`, `BranchResponse`, `ErrorResponse`).
- All classes live in a single package; only the Spring Boot entry point is `public`.
- No pagination, no security, no DDD/hexagonal layering — kept to the scope of the task.
