package com.victorgabdev.user_api.service;

import com.victorgabdev.user_api.dto.PageResponse;
import com.victorgabdev.user_api.dto.UserDTO;
import com.victorgabdev.user_api.exception.InvalidCpfException;
import com.victorgabdev.user_api.exception.UserAlreadyExistsException;
import com.victorgabdev.user_api.exception.UserNotFoundException;
import com.victorgabdev.user_api.model.User;
import com.victorgabdev.user_api.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.ArrayList;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicLong;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(OutputCaptureExtension.class)
class UserServiceTest {

    private static final String CPF_A = "11111111111";
    private static final String CPF_B = "22222222222";

    private UserService service;

    @BeforeEach
    void setUp() {
        service = new UserService(repositoryMock());
    }

    /** Mock do repositório que guarda os usuários em um mapa ordenado por id. */
    private UserRepository repositoryMock() {
        Map<Long, User> users = new TreeMap<>();
        AtomicLong sequence = new AtomicLong();
        UserRepository repository = mock(UserRepository.class);
        when(repository.save(any(User.class))).thenAnswer(call -> {
            User user = call.getArgument(0);
            if (user.getId() == null) {
                user.setId(sequence.incrementAndGet());
            }
            users.put(user.getId(), user);
            return user;
        });
        when(repository.findById(any())).thenAnswer(call -> Optional.ofNullable(users.get(call.<Long>getArgument(0))));
        when(repository.findByCpf(any())).thenAnswer(call -> users.values().stream()
                .filter(u -> u.getCpf().equals(call.getArgument(0)))
                .findFirst());
        when(repository.queryByNomeLike(any())).thenAnswer(call -> {
            String prefix = call.<String>getArgument(0).replace("%", "");
            return users.values().stream()
                    .filter(u -> u.getNome().startsWith(prefix))
                    .toList();
        });
        when(repository.findAll(any(Pageable.class))).thenAnswer(call -> {
            Pageable pageable = call.getArgument(0);
            var content = users.values().stream()
                    .skip(pageable.getOffset())
                    .limit(pageable.getPageSize())
                    .toList();
            return new PageImpl<>(new ArrayList<>(content), pageable, users.size());
        });
        when(repository.existsById(any())).thenAnswer(call -> users.containsKey(call.<Long>getArgument(0)));
        doAnswer(call -> users.remove(call.<Long>getArgument(0))).when(repository).deleteById(any());
        return repository;
    }

    private UserDTO dto(String nome, String cpf) {
        UserDTO dto = new UserDTO();
        dto.setNome(nome);
        dto.setCpf(cpf);
        return dto;
    }

    /** CPF de 11 dígitos distinto para o índice informado. */
    private String cpf(int i) {
        return String.format("%011d", i);
    }

    // ---------- create ----------

    @Test
    void createAssignsSequentialIdsAndDate() {
        UserDTO a = service.create(dto("A", CPF_A));
        UserDTO b = service.create(dto("B", CPF_B));
        assertEquals(1L, a.getId());
        assertEquals(2L, b.getId());
        assertNotNull(a.getDataCadastro());
    }

    @Test
    void createIgnoresClientProvidedId() {
        UserDTO input = dto("A", CPF_A);
        input.setId(99L);
        assertEquals(1L, service.create(input).getId());
    }

    @Test
    void createDuplicateCpfThrows() {
        service.create(dto("A", CPF_A));
        assertThrows(UserAlreadyExistsException.class, () -> service.create(dto("B", CPF_A)));
    }

    @Test
    void createNormalizesFormattedCpf() {
        UserDTO created = service.create(dto("A", "111.111.111-11"));
        assertEquals(CPF_A, created.getCpf());
        assertEquals(CPF_A, service.findById(created.getId()).getCpf());
    }

    @Test
    void createDuplicateDetectedAcrossFormats() {
        service.create(dto("A", "111.111.111-11"));
        assertThrows(UserAlreadyExistsException.class, () -> service.create(dto("B", CPF_A)));
        assertThrows(UserAlreadyExistsException.class, () -> service.create(dto("B", " 111 111 111 11 ")));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "abc", "123", "1111111111", "111111111111", "111.111.111-1", "111.111.111-111"})
    void createWithInvalidCpfThrows(String cpf) {
        assertThrows(InvalidCpfException.class, () -> service.create(dto("A", cpf)));
        assertEquals(0, service.findAll(0, 10).totalElements());
    }

    // ---------- findByCpf ----------

    @Test
    void findByCpfAcceptsFormattedAndRawCpf() {
        UserDTO created = service.create(dto("A", CPF_A));
        assertEquals(created.getId(), service.findByCpf(CPF_A).getId());
        assertEquals(created.getId(), service.findByCpf("111.111.111-11").getId());
    }

    @Test
    void findByCpfNotFoundThrows() {
        assertThrows(UserNotFoundException.class, () -> service.findByCpf(CPF_B));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "123", "abc", "111.111.111-111"})
    void findByCpfWithInvalidCpfThrows(String cpf) {
        assertThrows(InvalidCpfException.class, () -> service.findByCpf(cpf));
    }

    // ---------- queryByName ----------

    @ParameterizedTest
    @ValueSource(strings = {"Mar", "Mar%"})
    void queryByNameReturnsUsersStartingWithPrefix(String nome) {
        service.create(dto("Marcela", cpf(1)));
        service.create(dto("Marcos", cpf(2)));
        service.create(dto("Ana Maria", cpf(3)));

        var names = service.queryByName(nome).stream().map(UserDTO::getNome).toList();

        assertEquals(java.util.List.of("Marcela", "Marcos"), names);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "  ", "%"})
    void queryByNameWithBlankValueReturnsEmptyList(String nome) {
        service.create(dto("Marcela", CPF_A));
        assertTrue(service.queryByName(nome).isEmpty());
    }

    // ---------- findById ----------

    @Test
    void findByIdReturnsUser() {
        UserDTO created = service.create(dto("A", CPF_A));
        assertEquals("A", service.findById(created.getId()).getNome());
    }

    @Test
    void findByIdMissingThrows() {
        assertThrows(UserNotFoundException.class, () -> service.findById(42L));
    }

    // ---------- update ----------

    @Test
    void updateKeepsIdAndDataCadastro() {
        UserDTO created = service.create(dto("A", CPF_A));
        UserDTO updated = service.update(created.getId(), dto("A2", CPF_A));
        assertEquals(created.getId(), updated.getId());
        assertEquals(created.getDataCadastro(), updated.getDataCadastro());
        assertEquals("A2", updated.getNome());
    }

    @Test
    void updateNormalizesFormattedCpf() {
        UserDTO created = service.create(dto("A", CPF_A));
        UserDTO updated = service.update(created.getId(), dto("A", "222.222.222-22"));
        assertEquals(CPF_B, updated.getCpf());
        assertEquals(created.getId(), service.findByCpf(CPF_B).getId());
    }

    @Test
    void updateKeepingOwnCpfInDifferentFormatIsAllowed() {
        UserDTO created = service.create(dto("A", CPF_A));
        UserDTO updated = service.update(created.getId(), dto("A2", "111.111.111-11"));
        assertEquals(CPF_A, updated.getCpf());
        assertEquals("A2", updated.getNome());
    }

    @Test
    void updateWithCpfOfAnotherUserThrows() {
        service.create(dto("A", CPF_A));
        UserDTO b = service.create(dto("B", CPF_B));
        assertThrows(UserAlreadyExistsException.class, () -> service.update(b.getId(), dto("B", CPF_A)));
        assertThrows(UserAlreadyExistsException.class, () -> service.update(b.getId(), dto("B", "111.111.111-11")));
    }

    @Test
    void updateMissingUserThrows() {
        assertThrows(UserNotFoundException.class, () -> service.update(42L, dto("X", CPF_A)));
    }

    @Test
    void updateWithInvalidCpfThrowsAndKeepsOriginal() {
        UserDTO created = service.create(dto("A", CPF_A));
        assertThrows(InvalidCpfException.class, () -> service.update(created.getId(), dto("A2", "123")));
        assertThrows(InvalidCpfException.class, () -> service.update(created.getId(), dto("A2", null)));
        UserDTO stored = service.findById(created.getId());
        assertEquals("A", stored.getNome());
        assertEquals(CPF_A, stored.getCpf());
    }

    // ---------- patch ----------

    @Test
    void patchChangesOnlyInformedFields() {
        UserDTO input = dto("A", CPF_A);
        input.setEmail("a@email.com");
        UserDTO created = service.create(input);

        UserDTO patched = service.patch(created.getId(), dto("A2", null));

        assertEquals("A2", patched.getNome());
        assertEquals(CPF_A, patched.getCpf());
        assertEquals("a@email.com", patched.getEmail());
        assertEquals(created.getDataCadastro(), patched.getDataCadastro());
    }

    @Test
    void patchNormalizesCpf() {
        UserDTO created = service.create(dto("A", CPF_A));
        assertEquals(CPF_B, service.patch(created.getId(), dto(null, "222.222.222-22")).getCpf());
    }

    @Test
    void patchWithInvalidCpfThrows() {
        UserDTO created = service.create(dto("A", CPF_A));
        assertThrows(InvalidCpfException.class, () -> service.patch(created.getId(), dto(null, "123")));
    }

    @Test
    void patchWithCpfOfAnotherUserThrows() {
        service.create(dto("A", CPF_A));
        UserDTO b = service.create(dto("B", CPF_B));
        assertThrows(UserAlreadyExistsException.class, () -> service.patch(b.getId(), dto(null, CPF_A)));
    }

    @Test
    void patchMissingUserThrows() {
        assertThrows(UserNotFoundException.class, () -> service.patch(42L, dto("X", null)));
    }

    // ---------- findAll ----------

    @Test
    void findAllPaginatesTenPerPage() {
        for (int i = 1; i <= 25; i++) {
            service.create(dto("U" + i, cpf(i)));
        }
        PageResponse<UserDTO> p0 = service.findAll(0, 10);
        PageResponse<UserDTO> p2 = service.findAll(2, 10);
        assertEquals(10, p0.content().size());
        assertEquals(1L, p0.content().get(0).getId());
        assertEquals(5, p2.content().size());
        assertEquals(21L, p2.content().get(0).getId());
        assertEquals(25, p0.totalElements());
        assertEquals(3, p0.totalPages());
        assertTrue(service.findAll(3, 10).content().isEmpty());
    }

    @Test
    void findAllNormalizesInvalidParams() {
        service.create(dto("A", CPF_A));
        PageResponse<UserDTO> r = service.findAll(-5, 0);
        assertEquals(0, r.page());
        assertEquals(10, r.size());
        assertEquals(100, service.findAll(0, 1000).size());
    }

    // ---------- delete / exists ----------

    @Test
    void deleteAndExists() {
        UserDTO created = service.create(dto("A", CPF_A));
        assertTrue(service.exists(created.getId()));
        service.delete(created.getId());
        assertFalse(service.exists(created.getId()));
        assertThrows(UserNotFoundException.class, () -> service.delete(created.getId()));
    }

    @Test
    void deletedUserCpfCanBeReused() {
        UserDTO created = service.create(dto("A", CPF_A));
        service.delete(created.getId());
        assertDoesNotThrow(() -> service.create(dto("B", "111.111.111-11")));
    }

    // ---------- logs ----------

    @Test
    void logsOperationsAndRejectionsWithoutPersonalData(CapturedOutput output) {
        UserDTO dto = new UserDTO();
        dto.setNome("Nome Sigiloso");
        dto.setCpf(CPF_A);
        Long id = service.create(dto).getId();

        assertThrows(UserAlreadyExistsException.class, () -> service.create(dto));
        assertThrows(UserNotFoundException.class, () -> service.findByCpf(CPF_B));
        assertThrows(UserNotFoundException.class, () -> service.delete(999L));

        assertThat(output)
                .contains("Usuário criado: id=" + id)
                .contains("Cadastro recusado: CPF já pertence ao usuário id=" + id)
                .contains("Nenhum usuário encontrado para o CPF informado")
                .contains("Remoção recusada: usuário id=999 não encontrado")
                .doesNotContain(CPF_A, CPF_B, "Nome Sigiloso");
    }
}
