package br.pucminas.sistema_hospitalar.service;

import br.pucminas.sistema_hospitalar.model.Consulta;
import br.pucminas.sistema_hospitalar.model.SituacaoConsulta;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;
import java.util.function.Predicate;

// Critérios de busca de consultas, cada um como um Predicate.
// Em vez de um método para cada combinação (por profissional, por profissional e situação...),
// o serviço recebe um critério e quem chama combina os que quiser com and(), or() e negate().
// Um valor nulo significa "sem esse filtro" e aceita todas as consultas.
public final class FiltrosConsulta {

    private FiltrosConsulta() {
    }

    public static Predicate<Consulta> todas() {
        return consulta -> true;
    }

    public static Predicate<Consulta> porSituacao(SituacaoConsulta situacao) {
        return situacao == null ? todas() : consulta -> consulta.getSituacao() == situacao;
    }

    public static Predicate<Consulta> porProfissional(Long profissionalId) {
        return profissionalId == null ? todas()
                : consulta -> Objects.equals(consulta.getProfissional().getId(), profissionalId);
    }

    public static Predicate<Consulta> porPaciente(Long pacienteId) {
        return pacienteId == null ? todas()
                : consulta -> Objects.equals(consulta.getPaciente().getId(), pacienteId);
    }

    public static Predicate<Consulta> porData(LocalDate data) {
        return data == null ? todas() : consulta -> data.equals(consulta.getData());
    }

    public static Predicate<Consulta> noHorario(LocalDate data, LocalTime horario) {
        return porData(data).and(consulta -> horario.equals(consulta.getHorario()));
    }

    // cancelada e "não compareceu" liberam o horário; as outras situações ocupam a agenda
    public static Predicate<Consulta> ocupandoAgenda() {
        return Consulta::ocupaAgenda;
    }

    // usado ao editar ou reagendar, para a consulta não entrar em conflito com ela mesma
    public static Predicate<Consulta> exceto(Long consultaId) {
        return consultaId == null ? todas() : consulta -> !Objects.equals(consulta.getId(), consultaId);
    }
}
