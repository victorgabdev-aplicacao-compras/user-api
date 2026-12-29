package com.victorgabdev.user_api.service;

import com.victorgabdev.user_api.dto.PageResponse;
import com.victorgabdev.user_api.dto.UserDTO;
import com.victorgabdev.user_api.exception.InvalidCpfException;
import com.victorgabdev.user_api.exception.UserAlreadyExistsException;
import com.victorgabdev.user_api.exception.UserNotFoundException;
import com.victorgabdev.user_api.model.User;
import com.victorgabdev.user_api.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;

@Slf4j
@Service
public class UserService {

    public static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 100;
    private static final int CPF_LENGTH = 11;

    private final UserRepository repository;

    public UserService(UserRepository repository) {
        this.repository = repository;
    }

    public UserDTO create(UserDTO dto) {
        dto.setCpf(normalizeAndValidateCpf(dto.getCpf()));
        repository.findByCpf(dto.getCpf()).ifPresent(u -> {
            log.warn("Cadastro recusado: CPF já pertence ao usuário id={}", u.getId());
            throw new UserAlreadyExistsException(dto.getCpf());
        });
        User user = User.convert(dto);
        user.setId(null);
        user.setDataCadastro(new Date());
        User saved = repository.save(user);
        log.info("Usuário criado: id={}", saved.getId());
        return UserDTO.convert(saved);
    }

    public UserDTO findById(Long id) {
        User user = getOrThrow(id);
        log.info("Usuário encontrado: id={}", id);
        return UserDTO.convert(user);
    }

    public UserDTO findByCpf(String cpf) {
        String normalized = normalizeAndValidateCpf(cpf);
        User user = repository.findByCpf(normalized).orElseThrow(() -> {
            log.warn("Nenhum usuário encontrado para o CPF informado");
            return new UserNotFoundException(cpf);
        });
        log.info("Usuário encontrado por CPF: id={}", user.getId());
        return UserDTO.convert(user);
    }

    /**
     * Busca usuários cujo nome começa com o valor informado ("Mar" e "Mar%" têm o mesmo efeito).
     * Valor nulo ou vazio retorna lista vazia.
     */
    public List<UserDTO> queryByName(String nome) {
        String prefix = nome == null ? "" : nome.replace("%", "");
        if (prefix.isBlank()) {
            log.info("Busca por nome ignorada: valor vazio");
            return List.of();
        }
        List<UserDTO> users = repository.queryByNomeLike(prefix + "%").stream()
                .map(UserDTO::convert)
                .toList();
        log.info("Busca por nome concluída: {} usuário(s)", users.size());
        return users;
    }

    public PageResponse<UserDTO> findAll(int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = size < 1 ? DEFAULT_PAGE_SIZE : Math.min(size, MAX_PAGE_SIZE);
        Page<User> result = repository.findAll(PageRequest.of(safePage, safeSize, Sort.by("id")));
        List<UserDTO> content = result.getContent().stream()
                .map(UserDTO::convert)
                .toList();
        log.info("Listagem concluída: page={}, size={}, total={}", safePage, safeSize, result.getTotalElements());
        return new PageResponse<>(content, safePage, safeSize, result.getTotalElements(), result.getTotalPages());
    }

    public UserDTO update(Long id, UserDTO dto) {
        User user = getOrThrow(id);
        dto.setCpf(normalizeAndValidateCpf(dto.getCpf()));
        repository.findByCpf(dto.getCpf()).ifPresent(other -> {
            if (!other.getId().equals(id)) {
                log.warn("Atualização recusada para id={}: CPF já pertence ao usuário id={}", id, other.getId());
                throw new UserAlreadyExistsException(dto.getCpf());
            }
        });
        user.setNome(dto.getNome());
        user.setCpf(dto.getCpf());
        user.setEndereco(dto.getEndereco());
        user.setEmail(dto.getEmail());
        user.setTelefone(dto.getTelefone());
        User saved = repository.save(user);
        log.info("Usuário atualizado: id={}", id);
        return UserDTO.convert(saved);
    }

    /** Atualização parcial: altera apenas os campos informados (não nulos). */
    public UserDTO patch(Long id, UserDTO dto) {
        User user = getOrThrow(id);
        if (dto.getCpf() != null) {
            String cpf = normalizeAndValidateCpf(dto.getCpf());
            repository.findByCpf(cpf).ifPresent(other -> {
                if (!other.getId().equals(id)) {
                    log.warn("Atualização parcial recusada para id={}: CPF já pertence ao usuário id={}", id, other.getId());
                    throw new UserAlreadyExistsException(cpf);
                }
            });
            user.setCpf(cpf);
        }
        if (dto.getNome() != null) {
            user.setNome(dto.getNome());
        }
        if (dto.getEndereco() != null) {
            user.setEndereco(dto.getEndereco());
        }
        if (dto.getEmail() != null) {
            user.setEmail(dto.getEmail());
        }
        if (dto.getTelefone() != null) {
            user.setTelefone(dto.getTelefone());
        }
        User saved = repository.save(user);
        log.info("Usuário atualizado parcialmente: id={}", id);
        return UserDTO.convert(saved);
    }

    public void delete(Long id) {
        if (!repository.existsById(id)) {
            log.warn("Remoção recusada: usuário id={} não encontrado", id);
            throw new UserNotFoundException(id);
        }
        repository.deleteById(id);
        log.info("Usuário removido: id={}", id);
    }

    public boolean exists(Long id) {
        boolean exists = repository.existsById(id);
        log.info("Verificação de existência: id={}, existe={}", id, exists);
        return exists;
    }

    /** Normaliza o CPF e exige exatamente 11 dígitos; caso contrário lança {@link InvalidCpfException}. */
    private String normalizeAndValidateCpf(String cpf) {
        String normalized = normalizeCpf(cpf);
        if (normalized == null || normalized.length() != CPF_LENGTH) {
            log.warn("CPF inválido informado: quantidade de dígitos diferente de {}", CPF_LENGTH);
            throw new InvalidCpfException(cpf);
        }
        return normalized;
    }

    /** Remove tudo que não for dígito (pontos, traços, espaços). Mantém null como null. */
    private String normalizeCpf(String cpf) {
        return cpf == null ? null : cpf.replaceAll("\\D", "");
    }

    private User getOrThrow(Long id) {
        return repository.findById(id).orElseThrow(() -> {
            log.warn("Usuário não encontrado: id={}", id);
            return new UserNotFoundException(id);
        });
    }
}
