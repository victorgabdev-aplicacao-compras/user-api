package com.victorgabdev.user_api.service;

import com.victorgabdev.user_api.dto.PageResponse;
import com.victorgabdev.user_api.dto.UserDTO;
import com.victorgabdev.user_api.exception.InvalidCpfException;
import com.victorgabdev.user_api.exception.UserAlreadyExistsException;
import com.victorgabdev.user_api.exception.UserNotFoundException;
import com.victorgabdev.user_api.model.User;
import com.victorgabdev.user_api.repository.UserRepository;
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
        return toDTO(repository.save(user));
    }

    public UserDTO findById(Long id) {
        return toDTO(getOrThrow(id));
    }

    public UserDTO findByCpf(String cpf) {
        String normalized = normalizeAndValidateCpf(cpf);
        return repository.findByCpf(normalized)
                .map(this::toDTO)
                .orElseThrow(() -> new UserNotFoundException(cpf));
    }

    public PageResponse<UserDTO> findAll(int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = size < 1 ? DEFAULT_PAGE_SIZE : Math.min(size, MAX_PAGE_SIZE);
        long total = repository.count();
        List<UserDTO> content = repository.findAll(safePage * safeSize, safeSize).stream()
                .map(this::toDTO)
                .toList();
        int totalPages = (int) Math.ceil((double) total / safeSize);
        return new PageResponse<>(content, safePage, safeSize, total, totalPages);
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
        return toDTO(repository.save(user));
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

    private UserDTO toDTO(User user) {
        UserDTO dto = new UserDTO();
        dto.setId(user.getId());
        dto.setNome(user.getNome());
        dto.setCpf(user.getCpf());
        dto.setEndereco(user.getEndereco());
        dto.setEmail(user.getEmail());
        dto.setTelefone(user.getTelefone());
        dto.setDataCadastro(user.getDataCadastro());
        return dto;
    }
}
