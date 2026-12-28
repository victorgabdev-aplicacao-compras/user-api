package com.victorgabdev.user_api.repository;

import com.victorgabdev.user_api.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class UserRepositoryTest {

    @Autowired
    private UserRepository repository;

    private void save(String nome, String cpf) {
        User user = new User();
        user.setNome(nome);
        user.setCpf(cpf);
        user.setDataCadastro(new Date());
        repository.save(user);
    }

    @Test
    void queryByNomeLikeReturnsOnlyMatchingUsers() {
        save("Zyx Primeiro", "90000000001");
        save("Zyx Segundo", "90000000002");
        save("Outro Nome", "90000000003");

        assertEquals(2, repository.queryByNomeLike("Zyx%").size());
        assertEquals("Zyx Segundo", repository.queryByNomeLike("%x Seg%").get(0).getNome());
    }

    @Test
    void queryByNomeLikeWithoutMatchReturnsEmptyList() {
        assertTrue(repository.queryByNomeLike("%inexistente-qwk%").isEmpty());
    }
}
