package com.victorgabdev.user_api.exception;

public class InvalidCpfException extends RuntimeException {
    public InvalidCpfException(String cpf) {
        super("CPF inválido: deve conter 11 dígitos (informado: " + cpf + ")");
    }
}
