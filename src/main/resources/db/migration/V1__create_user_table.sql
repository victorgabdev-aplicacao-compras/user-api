create schema if not exists users;

CREATE TABLE users.user (
    id             BIGSERIAL    PRIMARY KEY,
    nome           VARCHAR(100) NOT NULL,
    cpf            VARCHAR(14)  NOT NULL,
    endereco       VARCHAR(100),
    email          VARCHAR(100),
    telefone       VARCHAR(20),
    data_cadastro  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_users_cpf UNIQUE (cpf)
);
