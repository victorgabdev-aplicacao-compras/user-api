package com.victorgabdev.user_api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;

@Data
@Schema(description = "Dados de um usuário")
public class UserDTO {
    @Schema(description = "Identificador gerado pelo servidor", accessMode = Schema.AccessMode.READ_ONLY, example = "1")
    private Long id;

    @Schema(description = "Nome completo", example = "Maria Silva")
    private String nome;

    @Schema(description = "CPF com 11 dígitos; pontos e traço são aceitos e removidos", example = "123.456.789-00")
    private String cpf;

    @Schema(description = "Endereço", example = "Rua das Flores, 100")
    private String endereco;

    @Schema(description = "E-mail", example = "maria@email.com")
    private String email;

    @Schema(description = "Telefone", example = "11999999999")
    private String telefone;

    @Schema(description = "Data de cadastro, definida pelo servidor", accessMode = Schema.AccessMode.READ_ONLY)
    private Date dataCadastro;
}
