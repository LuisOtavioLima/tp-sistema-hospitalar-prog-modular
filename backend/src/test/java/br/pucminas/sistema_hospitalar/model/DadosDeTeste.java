package br.pucminas.sistema_hospitalar.model;

import java.time.LocalDate;

// Monta objetos que o banco aceita gravar, para os testes que usam o H2 em memória:
// - profissionais das classes concretas (classes anônimas e o EspecialistaDeTeste não são entidades);
// - pacientes com todos os campos obrigatórios, que o Bean Validation confere ao salvar.
public final class DadosDeTeste {

    private DadosDeTeste() {
    }

    public static Paciente paciente(String nome, String cpf) {
        Paciente paciente = new Paciente(null, nome, cpf, "paciente@email.com", "31988887777",
                LocalDate.of(1990, 5, 10));
        paciente.setEndereco("Rua A, 10");
        return paciente;
    }

    public static MedicoClinicoGeral clinico(String nome) {
        MedicoClinicoGeral medico = new MedicoClinicoGeral();
        preencher(medico, nome);
        return medico;
    }

    public static MedicoEspecialista especialista(String nome, String especialidade) {
        MedicoEspecialista medico = new MedicoEspecialista();
        preencher(medico, nome);
        medico.setEspecialidade(especialidade);
        return medico;
    }

    private static void preencher(ProfissionalSaude profissional, String nome) {
        profissional.setNome(nome);
        profissional.setRegistroProfissional("CRM-" + nome);
        profissional.setTelefone("3199999");
        profissional.setEmail(nome.toLowerCase() + "@email.com");
    }
}
