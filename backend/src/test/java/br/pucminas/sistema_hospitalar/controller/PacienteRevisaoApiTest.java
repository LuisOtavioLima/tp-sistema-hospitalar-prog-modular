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

// Testes das correções feitas na revisão final do cadastro de pacientes,
// passando pela API inteira e pelo banco H2 em memória dos testes.
@SpringBootTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class PacienteRevisaoApiTest {

    @Autowired
    private WebApplicationContext contexto;

    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto).build();
    }

    private String paciente(String nome, String cpf) {
        return "{\"nome\":\"" + nome + "\",\"cpf\":\"" + cpf + "\",\"email\":\"p@email.com\","
                + "\"telefone\":\"31988887777\",\"dataNascimento\":\"1990-05-10\",\"endereco\":\"Rua A, 10\"}";
    }

    private ResultActions post(String url, String corpo) throws Exception {
        return mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(url)
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo));
    }

    // cria paciente, profissional e quarto e faz uma internação com alta,
    // o que grava um registro no histórico médico do paciente 1
    private void internarEDarAlta() throws Exception {
        post("/pacientes", paciente("Maria", "52998224725")).andExpect(status().isCreated());
        post("/profissionais", "{\"tipo\":\"CLINICO_GERAL\",\"nome\":\"Ana\",\"registroProfissional\":\"CRM-1\","
                + "\"telefone\":\"3199999\",\"email\":\"ana@email.com\"}").andExpect(status().isCreated());
        post("/quartos", "{\"numeroIdentificacao\":101,\"andar\":1,\"capacidadeMaxima\":2,\"tipo\":\"ENFERMARIA\"}")
                .andExpect(status().isCreated());
        post("/internacoes", "{\"pacienteId\":1,\"profissionalId\":1,\"quartoId\":1,"
                + "\"dataEntrada\":\"2026-11-01\",\"dataPrevistaAlta\":\"2026-11-05\"}").andExpect(status().isCreated());
        post("/internacoes/1/alta", "{\"data\":\"2026-11-04\"}").andExpect(status().isOk());
    }

    @Test
    void editarPacienteMantemOHistoricoMedico() throws Exception {
        internarEDarAlta();

        mvc.perform(put("/pacientes/1").contentType(MediaType.APPLICATION_JSON)
                        .content(paciente("Maria Silva", "52998224725")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Maria Silva"))
                .andExpect(jsonPath("$.historicoMedico", hasSize(1)));

        mvc.perform(get("/pacientes/1"))
                .andExpect(jsonPath("$.historicoMedico[0]", containsString("quarto 101")));
    }

    @Test
    void naoCadastraDoisPacientesComOMesmoCpf() throws Exception {
        post("/pacientes", paciente("Maria", "52998224725")).andExpect(status().isCreated());

        // mesmo CPF, mesmo que digitado com pontuação
        post("/pacientes", paciente("Outra", "529.982.247-25"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("CPF")));

        mvc.perform(get("/pacientes")).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void editarSemTrocarOCpfContinuaPermitido() throws Exception {
        post("/pacientes", paciente("Maria", "52998224725")).andExpect(status().isCreated());

        mvc.perform(put("/pacientes/1").contentType(MediaType.APPLICATION_JSON)
                        .content(paciente("Maria Souza", "52998224725")))
                .andExpect(status().isOk());
    }

    @Test
    void naoRemovePacienteComInternacaoERetorna409() throws Exception {
        internarEDarAlta();

        mvc.perform(delete("/pacientes/1"))
                .andExpect(status().isConflict())
                .andExpect(content().string(containsString("ligado a outros dados")));

        mvc.perform(get("/pacientes/1")).andExpect(status().isOk());
    }
}
