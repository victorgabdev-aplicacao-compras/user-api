package com.victorgabdev.user_api.config;

import com.victorgabdev.user_api.dto.UserDTO;
import com.victorgabdev.user_api.service.UserService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Carrega usuários de exemplo, se o banco estiver vazio, para testes manuais (ex.: Postman).
 * Desativado no profile "test".
 */
@Component
@Profile("!test")
public class DataSeeder implements CommandLineRunner {

    private final UserService service;

    public DataSeeder(UserService service) {
        this.service = service;
    }

    @Override
    public void run(String... args) {
        if (service.findAll(0, 1).totalElements() > 0) {
            return;
        }
        List.of(
                user("Maria Silva", "111.111.111-11", "Rua das Flores, 100 - São Paulo/SP", "maria.silva@email.com", "(11) 91111-1111"),
                user("João Souza", "222.222.222-22", "Av. Brasil, 200 - Rio de Janeiro/RJ", "joao.souza@email.com", "(21) 92222-2222"),
                user("Ana Pereira", "333.333.333-33", "Rua da Bahia, 300 - Belo Horizonte/MG", "ana.pereira@email.com", "(31) 93333-3333")
        ).forEach(service::create);
    }

    private UserDTO user(String nome, String cpf, String endereco, String email, String telefone) {
        UserDTO dto = new UserDTO();
        dto.setNome(nome);
        dto.setCpf(cpf);
        dto.setEndereco(endereco);
        dto.setEmail(email);
        dto.setTelefone(telefone);
        return dto;
    }
}
