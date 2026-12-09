package com.victorgabdev.user_api.exception;

public class UserNotFoundException extends RuntimeException {
    public UserNotFoundException(Long id) {
        super("Usuário não encontrado: " + id);
    }

    public UserNotFoundException(String cpf) {
        super("Usuário não encontrado para o CPF: " + cpf);
    }
}
