package com.victorgabdev.user_api.controller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@ExtendWith(OutputCaptureExtension.class)
class UserControllerTest {

    /** Cada teste roda em uma transação desfeita ao final, para não deixar dados no banco. */
    private static final AtomicLong CPF_SEQ = new AtomicLong(10_000_000_000L);

    @Autowired
    private MockMvc mockMvc;

    private static String newCpf() {
        return String.valueOf(CPF_SEQ.incrementAndGet());
    }

    /** Formata 11 dígitos como 000.000.000-00. */
    private static String format(String cpf) {
        return cpf.substring(0, 3) + "." + cpf.substring(3, 6) + "." + cpf.substring(6, 9) + "-" + cpf.substring(9);
    }

    private String json(String nome, String cpf) {
        return """
                {"nome":"%s","cpf":"%s","endereco":"Rua A, 1","email":"x@email.com","telefone":"11999999999"}
                """.formatted(nome, cpf);
    }

    private long createUser(String nome, String cpf) throws Exception {
        MvcResult result = mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(nome, cpf)))
                .andExpect(status().isCreated())
                .andReturn();
        Matcher m = Pattern.compile("\"id\":(\\d+)").matcher(result.getResponse().getContentAsString());
        if (!m.find()) {
            throw new AssertionError("id não encontrado na resposta");
        }
        return Long.parseLong(m.group(1));
    }

    // ---------- Logs e codificação ----------

    @Test
    void logsSuccessAndErrorWithoutExposingCpf(CapturedOutput output) throws Exception {
        String cpf = newCpf();
        long id = createUser("João Log", cpf);
        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("Dup", cpf)))
                .andExpect(status().isConflict());

        assertThat(output)
                .contains("Usuário criado: id=" + id)
                .contains("POST /users - 409 Conflict")
                .doesNotContain(cpf);
    }

    @Test
    void responsesAreUtf8() throws Exception {
        mockMvc.perform(get("/users/{id}", 0))
                .andExpect(status().isNotFound())
                .andExpect(content().encoding("UTF-8"))
                .andExpect(jsonPath("$.message").value("Usuário não encontrado: 0"));
    }

    // ---------- POST /users ----------

    @Test
    void createReturns201WithIdAndDataCadastro() throws Exception {
        String cpf = newCpf();
        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("Create Test", cpf)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(notNullValue()))
                .andExpect(jsonPath("$.nome").value("Create Test"))
                .andExpect(jsonPath("$.cpf").value(cpf))
                .andExpect(jsonPath("$.dataCadastro").value(notNullValue()));
    }

    @Test
    void createNormalizesFormattedCpf() throws Exception {
        String cpf = newCpf();
        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("Formatted", format(cpf))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.cpf").value(cpf));
    }

    @Test
    void createWithDuplicateCpfReturns409() throws Exception {
        String cpf = newCpf();
        createUser("Dup 1", cpf);
        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("Dup 2", cpf)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void createWithSameCpfInDifferentFormatReturns409() throws Exception {
        String cpf = newCpf();
        createUser("Dup 1", format(cpf));
        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("Dup 2", cpf)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void createWithInvalidCpfReturns400() throws Exception {
        for (String invalid : new String[]{"123", "abc", "", "1234567890", "123456789012", "123.456.789-0"}) {
            mockMvc.perform(post("/users")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json("Invalid", invalid)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").exists());
        }
    }

    @Test
    void createWithoutCpfReturns400() throws Exception {
        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Sem CPF\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    // ---------- GET /users ----------

    @Test
    void findAllReturnsPageWithDefaultSizeOfTen() throws Exception {
        for (int i = 0; i < 12; i++) {
            createUser("Page " + i, newCpf());
        }
        mockMvc.perform(get("/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.content.length()").value(10))
                .andExpect(jsonPath("$.totalElements").value(org.hamcrest.Matchers.greaterThanOrEqualTo(12)));
        mockMvc.perform(get("/users").param("page", "1").param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.content.length()").value(5));
    }

    // ---------- GET /users/search ----------

    @Test
    void searchReturnsOnlyUsersStartingWithName() throws Exception {
        createUser("Qwx Marcela", newCpf());
        createUser("Qwx Marcos", newCpf());
        createUser("Ana Qwx", newCpf());
        mockMvc.perform(get("/users/search").param("nome", "Qwx"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[*].nome").value(
                        org.hamcrest.Matchers.containsInAnyOrder("Qwx Marcela", "Qwx Marcos")));
    }

    @Test
    void searchWithoutMatchOrWithBlankNameReturnsEmptyList() throws Exception {
        for (String nome : new String[]{"Inexistente-qwk", ""}) {
            mockMvc.perform(get("/users/search").param("nome", nome))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(0));
        }
    }

    @Test
    void searchWithoutNameReturns400() throws Exception {
        mockMvc.perform(get("/users/search"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("O parâmetro 'nome' não está presente"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.path").value("/users/search"))
                .andExpect(jsonPath("$.timestamp").value(org.hamcrest.Matchers.matchesPattern(
                        "[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}[.][0-9]{3}[+]0000")));
    }

    // ---------- GET /users/{id} ----------

    @Test
    void findByIdReturnsUser() throws Exception {
        String cpf = newCpf();
        long id = createUser("Find Test", cpf);
        mockMvc.perform(get("/users/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.cpf").value(cpf));
    }

    @Test
    void findByIdNotFoundReturns404() throws Exception {
        mockMvc.perform(get("/users/{id}", 999999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").exists());
    }

    // ---------- GET /users/cpf/{cpf} ----------

    @Test
    void findByCpfWithRawCpfReturnsUser() throws Exception {
        String cpf = newCpf();
        long id = createUser("By Cpf", cpf);
        mockMvc.perform(get("/users/cpf/{cpf}", cpf))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.cpf").value(cpf));
    }

    @Test
    void findByCpfWithFormattedCpfReturnsUser() throws Exception {
        String cpf = newCpf();
        long id = createUser("By Cpf Formatted", cpf);
        mockMvc.perform(get("/users/cpf/{cpf}", format(cpf)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.cpf").value(cpf));
    }

    @Test
    void findByCpfNotFoundReturns404() throws Exception {
        mockMvc.perform(get("/users/cpf/{cpf}", newCpf()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void findByCpfInvalidReturns400() throws Exception {
        mockMvc.perform(get("/users/cpf/{cpf}", "123"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
        mockMvc.perform(get("/users/cpf/{cpf}", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    // ---------- PUT /users/{id} ----------

    @Test
    void updateChangesUser() throws Exception {
        String cpf = newCpf();
        long id = createUser("Before", cpf);
        mockMvc.perform(put("/users/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("After", cpf)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.nome").value("After"));
    }

    @Test
    void updateNormalizesFormattedCpf() throws Exception {
        long id = createUser("Before", newCpf());
        String newCpf = newCpf();
        mockMvc.perform(put("/users/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("After", format(newCpf))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cpf").value(newCpf));
    }

    @Test
    void updateKeepingOwnCpfInDifferentFormatIsAllowed() throws Exception {
        String cpf = newCpf();
        long id = createUser("Same", cpf);
        mockMvc.perform(put("/users/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("Same 2", format(cpf))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cpf").value(cpf));
    }

    @Test
    void updateWithOtherUsersCpfReturns409() throws Exception {
        String ownerCpf = newCpf();
        createUser("Owner", ownerCpf);
        long id = createUser("Other", newCpf());
        mockMvc.perform(put("/users/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("Other", format(ownerCpf))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void updateWithInvalidCpfReturns400() throws Exception {
        long id = createUser("Invalid Upd", newCpf());
        mockMvc.perform(put("/users/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("Invalid Upd", "123")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void updateNotFoundReturns404() throws Exception {
        mockMvc.perform(put("/users/{id}", 999999)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("Nobody", newCpf())))
                .andExpect(status().isNotFound());
    }

    // ---------- PATCH /users/{id} ----------

    private org.springframework.test.web.servlet.ResultActions patchUser(long id, String body) throws Exception {
        return mockMvc.perform(patch("/users/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    @Test
    void patchChangesOnlyInformedFields() throws Exception {
        String cpf = newCpf();
        long id = createUser("Before", cpf);
        patchUser(id, "{\"nome\":\"After\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("After"))
                .andExpect(jsonPath("$.cpf").value(cpf))
                .andExpect(jsonPath("$.email").value("x@email.com"));
    }

    @Test
    void patchWithInvalidCpfReturns400() throws Exception {
        long id = createUser("Patch", newCpf());
        patchUser(id, "{\"cpf\":\"123\"}").andExpect(status().isBadRequest());
    }

    @Test
    void patchWithOtherUsersCpfReturns409() throws Exception {
        String ownerCpf = newCpf();
        createUser("Owner", ownerCpf);
        long id = createUser("Other", newCpf());
        patchUser(id, "{\"cpf\":\"" + ownerCpf + "\"}").andExpect(status().isConflict());
    }

    @Test
    void patchNotFoundReturns404() throws Exception {
        patchUser(999999, "{\"nome\":\"Nobody\"}").andExpect(status().isNotFound());
    }

    // ---------- DELETE /users/{id} ----------

    @Test
    void deleteRemovesUser() throws Exception {
        long id = createUser("Delete Test", newCpf());
        mockMvc.perform(delete("/users/{id}", id))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/users/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteNotFoundReturns404() throws Exception {
        mockMvc.perform(delete("/users/{id}", 999999))
                .andExpect(status().isNotFound());
    }

    // ---------- GET /users/{id}/exists ----------

    @Test
    void existsReflectsUserPresence() throws Exception {
        long id = createUser("Exists Test", newCpf());
        mockMvc.perform(get("/users/{id}/exists", id))
                .andExpect(status().isOk())
                .andExpect(content().string("true"));
        mockMvc.perform(get("/users/{id}/exists", 999999))
                .andExpect(status().isOk())
                .andExpect(content().string("false"));
    }
}
