package br.pucminas.sistema_hospitalar.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Testes do POST /profissionais usado pela tela de Profissionais
@SpringBootTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class ProfissionalCadastroApiTest {

    @Autowired
    private WebApplicationContext contexto;

    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto).build();
    }

    private ResultActions post(String corpo) throws Exception {
        return mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/profissionais")
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo));
    }

    private String profissional(String tipo, String registro, String especialidade) {
        return "{\"tipo\":\"" + tipo + "\",\"nome\":\"Ana\",\"registroProfissional\":\"" + registro + "\","
                + (especialidade == null ? "" : "\"especialidade\":\"" + especialidade + "\",")
                + "\"telefone\":\"31999999999\",\"email\":\"ana@email.com\"}";
    }

    @Test
    void cadastraEspecialistaEFiltraPelaEspecialidade() throws Exception {
        post(profissional("ESPECIALISTA", "CRM-1", "Cardiologia"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.especialidade").value("Cardiologia"));
        post(profissional("CLINICO_GERAL", "CRM-2", null)).andExpect(status().isCreated());

        mvc.perform(get("/profissionais")).andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(get("/profissionais").param("especialidade", "cardiologia"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].registroProfissional").value("CRM-1"));
    }

    @Test
    void especialistaSemEspecialidadeRetorna400() throws Exception {
        post(profissional("ESPECIALISTA", "CRM-1", null))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("especialidade")));
    }

    @Test
    void registroRepetidoRetorna400() throws Exception {
        post(profissional("CIRURGIAO", "CRM-1", null)).andExpect(status().isCreated());

        post(profissional("CLINICO_GERAL", "crm-1", null))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("registro")));
    }

    @Test
    void camposObrigatoriosRetornam400ComMensagemPorCampo() throws Exception {
        post("{\"tipo\":\"CLINICO_GERAL\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.nome").value(containsString("nome")))
                .andExpect(jsonPath("$.email").exists());
    }
}
