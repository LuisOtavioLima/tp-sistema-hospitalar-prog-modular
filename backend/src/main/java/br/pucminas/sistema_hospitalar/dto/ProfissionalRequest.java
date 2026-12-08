package br.pucminas.sistema_hospitalar.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

// Dados para cadastrar um profissional pela tela de Profissionais.
// O tipo diz qual classe filha de ProfissionalSaude vai ser criada.
public record ProfissionalRequest(
        @NotNull(message = "O tipo do profissional é obrigatório")
        Tipo tipo,

        @NotBlank(message = "O nome é obrigatório")
        String nome,

        @NotBlank(message = "O registro profissional é obrigatório")
        String registroProfissional,

        // obrigatória para ESPECIALISTA; nos outros tipos, se vier vazia, o service usa um padrão
        String especialidade,

        @NotBlank(message = "O telefone é obrigatório")
        String telefone,

        @NotBlank(message = "O e-mail é obrigatório")
        @Email(message = "Formato de e-mail inválido")
        String email) {

    public enum Tipo {
        CLINICO_GERAL,
        ESPECIALISTA,
        CIRURGIAO
    }
}
