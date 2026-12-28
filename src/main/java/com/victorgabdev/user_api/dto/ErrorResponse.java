package com.victorgabdev.user_api.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Date;

@Schema(description = "Resposta padrão de erro")
public record ErrorResponse(
        @Schema(description = "Momento do erro (UTC)", type = "string", example = "2020-05-30T01:22:41.581+0000")
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSZ", timezone = "UTC")
        Date timestamp,
        @Schema(description = "Código HTTP", example = "400")
        int status,
        @Schema(description = "Descrição do código HTTP", example = "Bad Request")
        String error,
        @Schema(description = "Detalhe do erro", example = "O parâmetro 'nome' não está presente")
        String message,
        @Schema(description = "Caminho da requisição", example = "/users/search")
        String path) {
}
