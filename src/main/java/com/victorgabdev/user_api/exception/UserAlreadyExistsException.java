package com.victorgabdev.user_api.exception;

public class UserAlreadyExistsException extends RuntimeException {
    public UserAlreadyExistsException(String cpf) {
        super("Já existe um usuário com o CPF: " + cpf);
    }
}
