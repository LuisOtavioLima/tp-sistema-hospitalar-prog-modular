# Endpoints do bloco do Pedro (consultas e emergências)

Lista para o README. A API roda em `http://localhost:8080`. Datas no formato `AAAA-MM-DD`
e horários no formato `HH:mm`.

## Consultas

| Método | Rota | O que faz |
|---|---|---|
| `GET` | `/consultas?profissionalId=&situacao=&pacienteId=&data=` | Lista as consultas por data e horário. Cada filtro é opcional e vira um `Predicate`; os que vierem se somam |
| `GET` | `/consultas/{id}` | Busca uma consulta |
| `POST` | `/consultas` | Agenda uma consulta de rotina ou especializada |
| `PUT` | `/consultas/{id}` | Altera profissional, data, horário e motivo de uma consulta agendada ou confirmada |
| `DELETE` | `/consultas/{id}` | Remove uma consulta que não está em atendimento nem concluída |
| `POST` | `/consultas/{id}/confirmar` | Agendada → confirmada |
| `POST` | `/consultas/{id}/iniciar` | Confirmada → em atendimento |
| `POST` | `/consultas/{id}/concluir` | Em atendimento → concluída; grava as observações e o resumo no histórico do paciente |
| `POST` | `/consultas/{id}/cancelar` | Cancela e libera o horário |
| `POST` | `/consultas/{id}/nao-compareceu` | Registra a falta e libera o horário |
| `POST` | `/consultas/{id}/reagendar` | Volta uma consulta cancelada ou com falta para agendada, em outra data e horário |
| `PUT` | `/consultas/{id}/observacoes` | Registra observações médicas durante ou depois do atendimento |

`situacao` aceita `AGENDADA`, `CONFIRMADA`, `EM_ATENDIMENTO`, `CONCLUIDA`, `CANCELADA` e
`NAO_COMPARECEU`.

### Corpo das requisições

`POST /consultas`

```json
{
  "tipo": "ESPECIALIZADA",
  "pacienteId": 1,
  "profissionalId": 2,
  "data": "2026-12-10",
  "horario": "14:00",
  "motivo": "Dor no peito",
  "especialidade": "Cardiologia"
}
```

`tipo` é `ROTINA` ou `ESPECIALIZADA`; `especialidade` só é usada na especializada.

- `PUT /consultas/{id}`: `{ "profissionalId": 1, "data": "...", "horario": "...", "motivo": "..." }`
- `POST /consultas/{id}/reagendar`: `{ "data": "...", "horario": "..." }`
- `POST /consultas/{id}/concluir` e `PUT /consultas/{id}/observacoes`: `{ "observacoes": "..." }`
  (no concluir o corpo é opcional)

### Erros das regras de negócio

| Situação | Status | Exceção |
|---|---|---|
| Profissional já tem atendimento naquele horário (regra 3) | 409 | `AtendimentoIndisponivelException` |
| Paciente já tem atendimento naquele horário | 409 | `AtendimentoIndisponivelException` |
| Profissional sem a especialidade pedida | 400 | `ProfissionalIncompativelException` |
| Consulta sem paciente, profissional, data, horário ou motivo (regra 2) | 400 | validação / `RegraNegocioException` |
| Horário que já passou, ou mudança de situação não permitida | 400 | `RegraNegocioException` |
| Paciente, profissional ou consulta inexistente | 404 | `RecursoNaoEncontradoException` |

Consultas canceladas ou com falta não ocupam a agenda.

## Emergências

As rotas foram criadas pelo Arthur na Sprint 2; a ordenação passou para o Pedro na Sprint 3.

| Método | Rota | O que faz |
|---|---|---|
| `GET` | `/consultas/emergencias?situacao=` | Lista da prioridade mais crítica para a menos crítica (`CRITICA`, `ALTA`, `MODERADA`, `BAIXA`); empate por ordem de chegada. `situacao` é `AGUARDANDO` (padrão), `INICIADO` ou `CONCLUIDO` |
| `GET` | `/consultas/emergencias/{id}` | Busca um atendimento de emergência |
| `POST` | `/consultas/emergencias` | Registra: `{ "pacienteId": 1, "motivo": "...", "prioridade": "ALTA" }` |
| `POST` | `/consultas/emergencias/{id}/iniciar` | Inicia com um profissional: `{ "profissionalId": 1 }` |
| `POST` | `/consultas/emergencias/{id}/concluir` | Conclui um atendimento iniciado |
