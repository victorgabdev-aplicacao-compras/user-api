package com.victorgabdev.user_api.controller;

import com.victorgabdev.user_api.dto.ErrorResponse;
import com.victorgabdev.user_api.dto.PageResponse;
import com.victorgabdev.user_api.dto.UserDTO;
import com.victorgabdev.user_api.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Usuários", description = "Operações de CRUD e consulta de usuários")
@Slf4j
@RestController
@RequestMapping("/users")
public class UserController {

    private final UserService service;

    public UserController(UserService service) {
        this.service = service;
    }

    @Operation(summary = "Cria um usuário")
    @ApiResponse(responseCode = "201", description = "Usuário criado")
    @ApiResponse(responseCode = "400", description = "CPF inválido (deve ter 11 dígitos)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "409", description = "CPF já cadastrado",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserDTO create(@RequestBody UserDTO dto) {
        log.info("POST /users - criando usuário");
        return service.create(dto);
    }

    @Operation(summary = "Lista usuários com paginação")
    @ApiResponse(responseCode = "200", description = "Página de usuários")
    @GetMapping
    public PageResponse<UserDTO> findAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        log.info("GET /users - listando usuários: page={}, size={}", page, size);
        return service.findAll(page, size);
    }

    @Operation(summary = "Busca usuários pelo início do nome",
            description = "Diferencia maiúsculas de minúsculas. Valor vazio retorna lista vazia.")
    @ApiResponse(responseCode = "200", description = "Usuários encontrados (a lista pode ser vazia)")
    @ApiResponse(responseCode = "400", description = "O parâmetro 'nome' não está presente",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/search")
    public List<UserDTO> queryByName(@RequestParam(required = true) String nome) {
        log.info("GET /users/search - buscando usuários por nome");
        return service.queryByName(nome);
    }

    @Operation(summary = "Busca usuário por id")
    @ApiResponse(responseCode = "200", description = "Usuário encontrado")
    @ApiResponse(responseCode = "404", description = "Usuário não encontrado",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/{id}")
    public UserDTO findById(@PathVariable Long id) {
        log.info("GET /users/{} - buscando usuário por id", id);
        return service.findById(id);
    }

    @Operation(summary = "Busca usuário por CPF (aceita com ou sem pontuação)")
    @ApiResponse(responseCode = "200", description = "Usuário encontrado")
    @ApiResponse(responseCode = "400", description = "CPF inválido (deve ter 11 dígitos)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "Usuário não encontrado",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/cpf/{cpf}")
    public UserDTO findByCpf(@PathVariable String cpf) {
        log.info("GET /users/cpf/{cpf} - buscando usuário por CPF");
        return service.findByCpf(cpf);
    }

    @Operation(summary = "Atualiza um usuário")
    @ApiResponse(responseCode = "200", description = "Usuário atualizado")
    @ApiResponse(responseCode = "400", description = "CPF inválido (deve ter 11 dígitos)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "Usuário não encontrado",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "409", description = "CPF já cadastrado em outro usuário",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PutMapping("/{id}")
    public UserDTO update(@PathVariable Long id, @RequestBody UserDTO dto) {
        log.info("PUT /users/{} - atualizando usuário", id);
        return service.update(id, dto);
    }

    @Operation(summary = "Atualiza parcialmente um usuário",
            description = "Altera apenas os campos enviados; campos ausentes ou nulos são mantidos.")
    @ApiResponse(responseCode = "200", description = "Usuário atualizado")
    @ApiResponse(responseCode = "400", description = "CPF inválido (deve ter 11 dígitos)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "Usuário não encontrado",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "409", description = "CPF já cadastrado em outro usuário",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PatchMapping("/{id}")
    public UserDTO patch(@PathVariable Long id, @RequestBody UserDTO dto) {
        log.info("PATCH /users/{} - atualizando parcialmente o usuário", id);
        return service.patch(id, dto);
    }

    @Operation(summary = "Remove um usuário")
    @ApiResponse(responseCode = "204", description = "Usuário removido")
    @ApiResponse(responseCode = "404", description = "Usuário não encontrado",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        log.info("DELETE /users/{} - removendo usuário", id);
        service.delete(id);
    }

    @Operation(summary = "Verifica se o usuário existe")
    @ApiResponse(responseCode = "200", description = "true se existir, false caso contrário")
    @GetMapping("/{id}/exists")
    public boolean exists(@PathVariable Long id) {
        log.info("GET /users/{}/exists - verificando existência", id);
        return service.exists(id);
    }
}
