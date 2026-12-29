# User API

API REST de cadastro e consulta de usuários.

## Tecnologias

- Java 21
- Spring Boot 4.2.0 (Web MVC e Data JPA)
- PostgreSQL com migrations Flyway
- springdoc-openapi 3.2.1 (Swagger UI)
- Lombok
- Maven (wrapper incluído)

## Pré-requisitos

- JDK 21
- PostgreSQL em execução

## Configuração

A conexão com o banco é definida por variáveis de ambiente:

| Variável      | Valor padrão                           |
|---------------|----------------------------------------|
| `DB_URL`      | `jdbc:postgresql://localhost:5432/dev` |
| `DB_USER`     | `postgres`                             |
| `DB_PASSWORD` | `postgres`                             |

O banco informado em `DB_URL` precisa existir. O schema `users` e a tabela são criados pelo Flyway na inicialização.

## Como executar

```bash
./mvnw spring-boot:run
```

No Windows (PowerShell), use `.\mvnw.cmd` no lugar de `./mvnw`.

A aplicação sobe em `http://localhost:8080`.

Fora do profile `test`, três usuários de exemplo são inseridos quando não há nenhum usuário cadastrado.

## Documentação da API

Com a aplicação no ar:

- Swagger UI: http://localhost:8080/swagger-ui.html
- Especificação OpenAPI: http://localhost:8080/v3/api-docs

## Testando com o Postman

O arquivo [`user-api.postman_collection.json`](user-api.postman_collection.json), na raiz do projeto, contém requisições para todos os endpoints, com cenários de sucesso e de erro.

1. Inicie a aplicação.
2. No Postman, clique em **Import** e selecione o arquivo.
3. Execute a collection inteira com **Run collection**, ou envie as requisições uma a uma, começando pela pasta de criação.

A variável `baseUrl` aponta para `http://localhost:8080`. A collection cria dois usuários para os testes e os remove no final.

## Endpoints

| Método   | Caminho                | Descrição                        | Sucesso | Erros         |
|----------|------------------------|----------------------------------|---------|---------------|
| `POST`   | `/users`               | Cria um usuário                  | 201     | 400, 409      |
| `GET`    | `/users?page=0&size=10`| Lista usuários com paginação     | 200     |               |
| `GET`    | `/users/search?nome=Ma`| Busca pelo início do nome        | 200     | 400           |
| `GET`    | `/users/{id}`          | Busca por id                     | 200     | 404           |
| `GET`    | `/users/cpf/{cpf}`     | Busca por CPF                    | 200     | 400, 404      |
| `PUT`    | `/users/{id}`          | Atualiza um usuário              | 200     | 400, 404, 409 |
| `PATCH`  | `/users/{id}`          | Atualiza apenas os campos enviados | 200   | 400, 404, 409 |
| `DELETE` | `/users/{id}`          | Remove um usuário                | 204     | 404           |
| `GET`    | `/users/{id}/exists`   | Retorna `true` ou `false`        | 200     |               |

## Dados do usuário

```json
{
  "nome": "Maria Silva",
  "cpf": "123.456.789-00",
  "endereco": "Rua das Flores, 100",
  "email": "maria@email.com",
  "telefone": "11999999999"
}
```

`id` e `dataCadastro` são definidos pelo servidor e aparecem nas respostas.

## Regras de negócio

- O CPF deve ter 11 dígitos. Caracteres não numéricos são removidos antes de salvar ou consultar. Os dígitos verificadores não são validados.
- O CPF é único.
- No `PUT`, campos omitidos são gravados como nulos; `nome` e `cpf` são obrigatórios. No `PATCH`, campos ausentes ou nulos são mantidos.
- A busca por nome diferencia maiúsculas de minúsculas e retorna lista vazia se o valor for vazio.
- A paginação começa na página 0 e é ordenada por `id`. O tamanho padrão é 10 e o máximo é 100.
- Os demais campos não têm validação na aplicação; valem apenas as restrições do banco.

### Limites dos campos no banco

| Campo      | Tamanho máximo | Obrigatório |
|------------|----------------|-------------|
| `nome`     | 100            | Sim         |
| `cpf`      | 11 dígitos     | Sim         |
| `endereco` | 100            | Não         |
| `email`    | 100            | Não         |
| `telefone` | 20             | Não         |

## Respostas

Listagem paginada:

```json
{
  "content": [],
  "page": 0,
  "size": 10,
  "totalElements": 0,
  "totalPages": 0
}
```

Erro (400 de CPF ou parâmetro ausente, 404 e 409):

```json
{
  "timestamp": "2020-05-30T01:22:41.581+0000",
  "status": 400,
  "error": "Bad Request",
  "message": "O parâmetro 'nome' não está presente",
  "path": "/users/search"
}
```

## Testes

```bash
./mvnw test
```

Os testes que sobem o contexto do Spring precisam do PostgreSQL em execução.

## Build

```bash
./mvnw clean package
```

O pacote é gerado em `target/`. Os testes são executados durante o build.

## Convenções de contribuição

O uso das convenções abaixo é obrigatório neste projeto.

- **Commits:** todo commit deve seguir o [Conventional Commits 1.0.0](https://www.conventionalcommits.org/pt-br/v1.0.0/), no formato `<tipo>[escopo opcional]: <descrição>`. Exemplo: `feat: adiciona busca por CPF`.
- **Branches:** toda nova branch deve seguir o [Conventional Branch](https://conventionalbranch.org/), no formato `<tipo>/<descrição>`. Exemplo: `feature/busca-por-cpf`.

## Estrutura

```
src/main/java/com/victorgabdev/user_api/
├── config/       # OpenAPI e carga de dados de exemplo
├── controller/   # Endpoints REST
├── dto/          # Objetos de entrada e saída
├── exception/    # Exceções e tratamento global de erros
├── model/        # Entidade JPA
├── repository/   # Acesso a dados
└── service/      # Regras de negócio
```
