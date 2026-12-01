package com.cardgame;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "app.seed.enabled=false")
@AutoConfigureMockMvc
class CartaControllerTest {

    @Autowired
    private MockMvc mvc;

    private int criarColecao(String nome) throws Exception {
        MvcResult r = mvc.perform(post("/api/colecoes").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"" + nome + "\",\"descricao\":\"teste\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        return JsonPath.read(r.getResponse().getContentAsString(), "$.id");
    }

    private String cartaJson(String nome, String raridade, int colecaoId) {
        return """
                {"nome":"%s","tipo":"CRIATURA","raridade":"%s",
                 "custoMana":5,"ataque":6,"defesa":4,"descricao":"Teste","colecaoId":%d}
                """.formatted(nome, raridade, colecaoId);
    }

    @Test
    void fluxoCompletoDoCrudComRelacionamento() throws Exception {
        int colecaoId = criarColecao("Colecao CRUD");

        MvcResult criada = mvc.perform(post("/api/cartas").contentType(MediaType.APPLICATION_JSON)
                        .content(cartaJson("Cavaleiro Sombrio", "EPICA", colecaoId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.colecao.id").value(colecaoId))
                .andExpect(jsonPath("$.colecao.nome").value("Colecao CRUD"))
                .andReturn();
        int id = JsonPath.read(criada.getResponse().getContentAsString(), "$.id");

        mvc.perform(get("/api/cartas/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Cavaleiro Sombrio"))
                .andExpect(jsonPath("$.colecao.nome").value("Colecao CRUD"));

        mvc.perform(patch("/api/cartas/" + id)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"ataque\":9}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ataque").value(9))
                .andExpect(jsonPath("$.defesa").value(4));

        mvc.perform(delete("/api/cartas/" + id)).andExpect(status().isNoContent());
        mvc.perform(get("/api/cartas/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void nomeDuplicadoRetorna409() throws Exception {
        int colecaoId = criarColecao("Colecao Duplicada");
        String json = cartaJson("Carta Duplicada", "COMUM", colecaoId);
        mvc.perform(post("/api/cartas").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/cartas").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isConflict());
    }

    @Test
    void dadosInvalidosRetornam400() throws Exception {
        String invalido = "{\"nome\":\"\",\"tipo\":\"CRIATURA\",\"raridade\":\"COMUM\",\"custoMana\":99}";
        mvc.perform(post("/api/cartas").contentType(MediaType.APPLICATION_JSON).content(invalido))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.nome").exists())
                .andExpect(jsonPath("$.campos.custoMana").exists())
                .andExpect(jsonPath("$.campos.colecaoId").exists());
    }

    @Test
    void raridadeInexistenteRetorna400() throws Exception {
        int colecaoId = criarColecao("Colecao Raridade");
        mvc.perform(post("/api/cartas").contentType(MediaType.APPLICATION_JSON)
                        .content(cartaJson("Carta X", "MITICA", colecaoId)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void colecaoInexistenteRetorna404() throws Exception {
        mvc.perform(post("/api/cartas").contentType(MediaType.APPLICATION_JSON)
                        .content(cartaJson("Carta Orfa", "COMUM", 99999)))
                .andExpect(status().isNotFound());
    }

    @Test
    void idInexistenteRetorna404() throws Exception {
        mvc.perform(get("/api/cartas/99999")).andExpect(status().isNotFound());
        mvc.perform(delete("/api/cartas/99999")).andExpect(status().isNotFound());
    }

    @Test
    void naoPermiteExcluirColecaoComCartas() throws Exception {
        int colecaoId = criarColecao("Colecao Com Cartas");
        mvc.perform(post("/api/cartas").contentType(MediaType.APPLICATION_JSON)
                        .content(cartaJson("Carta Vinculada", "RARA", colecaoId)))
                .andExpect(status().isCreated());

        mvc.perform(delete("/api/colecoes/" + colecaoId)).andExpect(status().isConflict());
    }

    @Test
    void excluiColecaoSemCartas() throws Exception {
        int colecaoId = criarColecao("Colecao Vazia");
        mvc.perform(delete("/api/colecoes/" + colecaoId)).andExpect(status().isNoContent());
        mvc.perform(get("/api/colecoes/" + colecaoId)).andExpect(status().isNotFound());
    }

    @Test
    void colecaoComNomeVazioRetorna400() throws Exception {
        mvc.perform(post("/api/colecoes").contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.nome").exists());
    }
}
