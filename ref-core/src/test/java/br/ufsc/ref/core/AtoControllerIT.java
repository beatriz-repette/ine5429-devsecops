package br.ufsc.ref.core;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class AtoControllerIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;

    private String criarServentia(String cns) throws Exception {
        String body = """
                {"cns":"%s","nome":"Cartório API Teste","municipio":"Florianópolis","uf":"SC"}
                """.formatted(cns);
        String resp = mvc.perform(post("/serventias").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return mapper.readTree(resp).get("id").asText();
    }

    private String ato(String serventiaId, String papelMae) {
        return """
                {"serventiaId":"%s","tipoAto":"NASCIMENTO","livro":"A","folha":"01","termo":"001",
                 "dataAto":"2024-06-09","operadorCpf":"12345678901",
                 "participantes":[
                   {"papel":"REGISTRADO","nome":"Ana Registrada","cpf":"11111111111","dataNascimento":"2024-06-09"},
                   {"papel":"%s","nome":"Maria Mãe","cpf":"22222222222","dataNascimento":"1990-01-01"}]}
                """.formatted(serventiaId, papelMae);
    }

    @Test
    void submeteConsultaEVerificaAto() throws Exception {
        String serventiaId = criarServentia("555001");

        String resp = mvc.perform(post("/atos").contentType(MediaType.APPLICATION_JSON).content(ato(serventiaId, "MAE")))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(jsonPath("$.otc.docHash").isNotEmpty())
                .andExpect(jsonPath("$.trilha.hashAtual").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        JsonNode criado = mapper.readTree(resp);
        String id = criado.get("id").asText();

        mvc.perform(get("/atos/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.otc.fingerprint").value(criado.at("/otc/fingerprint").asText()));

        mvc.perform(get("/atos/{id}/verificacao", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hashCanonicoConfere").value(true))
                .andExpect(jsonPath("$.hashNoCertificadoConfere").value(true))
                .andExpect(jsonPath("$.assinaturaDaAcValida").value(true))
                .andExpect(jsonPath("$.registradoNaTrilha").value(true));
    }

    @Test
    void rejeitaEntradaInvalida() throws Exception {
        String serventiaId = criarServentia("555002");

        mvc.perform(post("/atos").contentType(MediaType.APPLICATION_JSON).content(ato(serventiaId, "CONJUGE_1")))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/atos").contentType(MediaType.APPLICATION_JSON).content(ato("00000000-0000-0000-0000-000000000000", "MAE")))
                .andExpect(status().isNotFound());
        mvc.perform(post("/atos").contentType(MediaType.APPLICATION_JSON).content("{\"tipoAto\":\"NASCIMENTO\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/atos/{id}", "00000000-0000-0000-0000-000000000000"))
                .andExpect(status().isNotFound());
        mvc.perform(get("/atos/{id}", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("Invalid UUID"))));
    }
}
