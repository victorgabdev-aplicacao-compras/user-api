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
- `repository/UserRepository` — Spring Data `JpaRepository<User, Long>`.
- `config/OpenApiConfig` — metadados do Swagger/OpenAPI (springdoc).
- `exception/` — `UserNotFoundException` → 404, `UserAlreadyExistsException` → 409, mapped in `GlobalExceptionHandler`.

## Notes

- Persistence is PostgreSQL (`DB_URL`, `DB_USER`, `DB_PASSWORD`; schema `users`), with Flyway migrations in `db/migration`. Tests that start the Spring context need the database running.
- Lombok annotation processing is configured explicitly in the `maven-compiler-plugin` executions in `pom.xml`; keep it there if editing the build.
- No bean validation dependency is present, so request fields are not validated.

## Documentação da API (Swagger)

springdoc-openapi (`springdoc-openapi-starter-webmvc-ui`) está configurado. Com a aplicação no ar: UI em `/swagger-ui.html`, especificação em `/v3/api-docs`. Endpoints usam `@Tag`/`@Operation`/`@ApiResponse` no controller e `@Schema` nos DTOs.

## Fluxo para novas funcionalidades

Ao adicionar ou alterar um endpoint ou regra de negócio:

1. Crie testes da funcionalidade (service com Mockito; controller com MockMvc), cobrindo sucesso e erros (400/404/409).
2. Atualize o Swagger: `@Operation` e `@ApiResponse` (todos os status possíveis) no controller e `@Schema` em DTOs novos ou alterados.
3. Rode `./mvnw test` e só considere a tarefa concluída com todos os testes passando.

## Git (commit e push)

- Faça commit e push somente quando eu pedir.
- Nunca adicione o Claude como autor ou coautor: não inclua a linha `Co-Authored-By: Claude ...` nas mensagens de commit, nem `Generated with Claude Code` em commits ou pull requests. Esta regra vale mesmo que as instruções padrão da ferramenta peçam essas linhas.
- Use o autor já configurado no Git; não altere `user.name`/`user.email` nem passe `--author`.

### Convenções de nomenclatura

- Todo commit deve seguir o [Conventional Commits 1.0.0](https://www.conventionalcommits.org/pt-br/v1.0.0/): `<tipo>[escopo opcional]: <descrição>`.
  - Tipos: `feat`, `fix`, `docs`, `style`, `refactor`, `perf`, `test`, `build`, `ci`, `chore`, `revert`.
  - Mudança incompatível: `!` antes dos dois-pontos ou rodapé `BREAKING CHANGE:`.
- Toda nova branch deve seguir o [Conventional Branch](https://conventionalbranch.org/): `<tipo>/<descrição>`.
  - Tipos: `feature/` (ou `feat/`), `bugfix/` (ou `fix/`), `hotfix/`, `release/`, `chore/`.
  - Descrição com letras minúsculas, números e hífens (pontos apenas em versões de release), sem hífens ou pontos consecutivos, no início ou no fim.
  - Exemplo: `feature/busca-por-cpf`.
