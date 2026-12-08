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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Testes do cadastro, edição e remoção de profissionais (tela de Profissionais)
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

    // o enunciado pede especialidade para todo profissional
    @Test
    void clinicoECirurgiaoRecebemEspecialidadePadraoEOTipoVaiNoJson() throws Exception {
        post(profissional("CLINICO_GERAL", "CRM-1", null))
                .andExpect(jsonPath("$.especialidade").value("Clínica geral"))
                .andExpect(jsonPath("$.tipo").value("CLINICO_GERAL"));
        post(profissional("CIRURGIAO", "CRM-2", "Cirurgia cardíaca"))
                .andExpect(jsonPath("$.especialidade").value("Cirurgia cardíaca"))
                .andExpect(jsonPath("$.tipo").value("CIRURGIAO"));
    }

    @Test
    void editaOProfissional() throws Exception {
        post(profissional("ESPECIALISTA", "CRM-1", "Cardiologia")).andExpect(status().isCreated());

        mvc.perform(put("/profissionais/1").contentType(MediaType.APPLICATION_JSON)
                        .content(profissional("ESPECIALISTA", "CRM-1", "Neurologia")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.especialidade").value("Neurologia"));

        mvc.perform(get("/profissionais/1")).andExpect(jsonPath("$.especialidade").value("Neurologia"));
    }

    @Test
    void naoMudaOTipoNaEdicao() throws Exception {
        post(profissional("CLINICO_GERAL", "CRM-1", null)).andExpect(status().isCreated());

        mvc.perform(put("/profissionais/1").contentType(MediaType.APPLICATION_JSON)
                        .content(profissional("CIRURGIAO", "CRM-1", null)))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("tipo")));
    }

    @Test
    void removeProfissionalSemAtendimentos() throws Exception {
        post(profissional("CLINICO_GERAL", "CRM-1", null)).andExpect(status().isCreated());

        mvc.perform(delete("/profissionais/1")).andExpect(status().isNoContent());
        mvc.perform(get("/profissionais/1")).andExpect(status().isNotFound());
    }

    @Test
    void naoRemoveProfissionalComInternacaoERetorna409() throws Exception {
        post(profissional("CLINICO_GERAL", "CRM-1", null)).andExpect(status().isCreated());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/pacientes")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Maria\",\"cpf\":\"52998224725\",\"email\":\"m@email.com\","
                        + "\"telefone\":\"3198888\",\"dataNascimento\":\"1990-05-10\",\"endereco\":\"Rua A\"}"))
                .andExpect(status().isCreated());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/quartos")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"numeroIdentificacao\":101,\"andar\":1,\"capacidadeMaxima\":1,\"tipo\":\"UTI\"}"))
                .andExpect(status().isCreated());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/internacoes")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"pacienteId\":1,\"profissionalId\":1,\"quartoId\":1,"
                        + "\"dataEntrada\":\"2026-11-01\",\"dataPrevistaAlta\":\"2026-11-05\"}"))
                .andExpect(status().isCreated());

        mvc.perform(delete("/profissionais/1")).andExpect(status().isConflict());
        mvc.perform(get("/profissionais/1")).andExpect(status().isOk());
    }
}
