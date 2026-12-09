package com.victorgabdev.user_api.repository;

import com.victorgabdev.user_api.model.User;

import java.util.List;
import java.util.Optional;

public interface UserRepository {
    User save(User user);

    Optional<User> findById(Long id);

    Optional<User> findByCpf(String cpf);

    /** Retorna os usuários ordenados por id, a partir de {@code offset}, até {@code limit} itens. */
    List<User> findAll(int offset, int limit);

    long count();

    boolean existsById(Long id);

    void deleteById(Long id);
}
