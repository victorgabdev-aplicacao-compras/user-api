# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Stack

Spring Boot 4.2.0, Java 21, Maven (wrapper included), Lombok. Base package: `com.victorgabdev.user_api`.

## Commands

Use the Maven wrapper (on Windows PowerShell: `.\mvnw.cmd`):

- Build: `./mvnw clean package`
- Run: `./mvnw spring-boot:run`
- All tests: `./mvnw test`
- Single test: `./mvnw test -Dtest=UserApiApplicationTests` (or `-Dtest=Class#method`)
- Compile only (offline): `./mvnw -o compile`

No linter is configured.

## Architecture

Layered Controller → Service → Repository, exposing a user CRUD under `/users`:

- `controller/UserController` — REST endpoints; talks only to the service using `UserDTO`.
- `service/UserService` — business rules (CPF must be unique, `dataCadastro` set on create) and DTO ↔ `model/User` mapping (manual, in the service).
- `repository/UserRepository` — interface; `InMemoryUserRepository` is the current `@Repository` implementation (a `ConcurrentHashMap` with an `AtomicLong` id sequence). Data is lost on restart.
- `config/OpenApiConfig` — metadados do Swagger/OpenAPI (springdoc).
- `exception/` — `UserNotFoundException` → 404, `UserAlreadyExistsException` → 409, mapped in `GlobalExceptionHandler`.

## Notes

- A database is planned but not set up yet. The JPA starter dependencies in `pom.xml` are commented out. To migrate, replace `InMemoryUserRepository` with a JPA-backed implementation of `UserRepository` (service/controller should not need changes).
- Lombok annotation processing is configured explicitly in the `maven-compiler-plugin` executions in `pom.xml`; keep it there if editing the build.
- No bean validation dependency is present, so request fields are not validated.

## Documentação da API (Swagger)

springdoc-openapi (`springdoc-openapi-starter-webmvc-ui`) está configurado. Com a aplicação no ar: UI em `/swagger-ui.html`, especificação em `/v3/api-docs`. Endpoints usam `@Tag`/`@Operation`/`@ApiResponse` no controller e `@Schema` nos DTOs.

## Fluxo para novas funcionalidades

Ao adicionar ou alterar um endpoint ou regra de negócio:

1. Crie testes da funcionalidade (service com Mockito; controller com MockMvc), cobrindo sucesso e erros (400/404/409).
2. Atualize o Swagger: `@Operation` e `@ApiResponse` (todos os status possíveis) no controller e `@Schema` em DTOs novos ou alterados.
3. Rode `./mvnw test` e só considere a tarefa concluída com todos os testes passando.
