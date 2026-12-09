package com.victorgabdev.user_api.model;

import com.victorgabdev.user_api.dto.UserDTO;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;

import java.util.Date;

@Data
@Entity
@Table(name = "\"user\"")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nome;

    @Column(unique = true)
    private String cpf;

    private String endereco;
    private String email;
    private String telefone;
    private Date dataCadastro;

    public static User convert(UserDTO dto) {
        User user = new User();
        user.setId(dto.getId());
        user.setNome(dto.getNome());
        user.setCpf(dto.getCpf());
        user.setEndereco(dto.getEndereco());
        user.setEmail(dto.getEmail());
        user.setTelefone(dto.getTelefone());
        user.setDataCadastro(dto.getDataCadastro());
        return user;
    }
}
