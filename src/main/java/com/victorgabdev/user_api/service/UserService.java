package com.victorgabdev.user_api.service;

import com.victorgabdev.user_api.dto.PageResponse;
import com.victorgabdev.user_api.dto.UserDTO;
import com.victorgabdev.user_api.exception.InvalidCpfException;
import com.victorgabdev.user_api.exception.UserAlreadyExistsException;
import com.victorgabdev.user_api.exception.UserNotFoundException;
import com.victorgabdev.user_api.model.User;
import com.victorgabdev.user_api.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;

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
            throw new UserAlreadyExistsException(dto.getCpf());
        });
        User user = User.convert(dto);
        user.setId(null);
        user.setDataCadastro(new Date());
        return UserDTO.convert(repository.save(user));
    }

    public UserDTO findById(Long id) {
        return UserDTO.convert(getOrThrow(id));
    }

    public UserDTO findByCpf(String cpf) {
        String normalized = normalizeAndValidateCpf(cpf);
        return repository.findByCpf(normalized)
                .map(UserDTO::convert)
                .orElseThrow(() -> new UserNotFoundException(cpf));
    }

    /**
     * Busca usuários cujo nome começa com o valor informado ("Mar" e "Mar%" têm o mesmo efeito).
     * Valor nulo ou vazio retorna lista vazia.
     */
    public List<UserDTO> queryByName(String nome) {
        String prefix = nome == null ? "" : nome.replace("%", "");
        if (prefix.isBlank()) {
            return List.of();
        }
        return repository.queryByNomeLike(prefix + "%").stream()
                .map(UserDTO::convert)
                .toList();
    }

    public PageResponse<UserDTO> findAll(int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = size < 1 ? DEFAULT_PAGE_SIZE : Math.min(size, MAX_PAGE_SIZE);
        Page<User> result = repository.findAll(PageRequest.of(safePage, safeSize, Sort.by("id")));
        List<UserDTO> content = result.getContent().stream()
                .map(UserDTO::convert)
                .toList();
        return new PageResponse<>(content, safePage, safeSize, result.getTotalElements(), result.getTotalPages());
    }

    public UserDTO update(Long id, UserDTO dto) {
        User user = getOrThrow(id);
        dto.setCpf(normalizeAndValidateCpf(dto.getCpf()));
        repository.findByCpf(dto.getCpf()).ifPresent(other -> {
            if (!other.getId().equals(id)) {
                throw new UserAlreadyExistsException(dto.getCpf());
            }
        });
        user.setNome(dto.getNome());
        user.setCpf(dto.getCpf());
        user.setEndereco(dto.getEndereco());
        user.setEmail(dto.getEmail());
        user.setTelefone(dto.getTelefone());
        return UserDTO.convert(repository.save(user));
    }

    /** Atualização parcial: altera apenas os campos informados (não nulos). */
    public UserDTO patch(Long id, UserDTO dto) {
        User user = getOrThrow(id);
        if (dto.getCpf() != null) {
            String cpf = normalizeAndValidateCpf(dto.getCpf());
            repository.findByCpf(cpf).ifPresent(other -> {
                if (!other.getId().equals(id)) {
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
        return UserDTO.convert(repository.save(user));
    }

    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new UserNotFoundException(id);
        }
        repository.deleteById(id);
    }

    public boolean exists(Long id) {
        return repository.existsById(id);
    }

    /** Normaliza o CPF e exige exatamente 11 dígitos; caso contrário lança {@link InvalidCpfException}. */
    private String normalizeAndValidateCpf(String cpf) {
        String normalized = normalizeCpf(cpf);
        if (normalized == null || normalized.length() != CPF_LENGTH) {
            throw new InvalidCpfException(cpf);
        }
        return normalized;
    }

    /** Remove tudo que não for dígito (pontos, traços, espaços). Mantém null como null. */
    private String normalizeCpf(String cpf) {
        return cpf == null ? null : cpf.replaceAll("\\D", "");
    }

    private User getOrThrow(Long id) {
        return repository.findById(id).orElseThrow(() -> new UserNotFoundException(id));
    }
}
