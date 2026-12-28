package com.victorgabdev.user_api.repository;

import com.victorgabdev.user_api.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByCpf(String cpf);

    /** Busca por nome com LIKE; os curingas (ex.: {@code %Silva%}) são informados por quem chama. */
    List<User> queryByNomeLike(String nome);
}
