# Endpoints do bloco do Arthur

Lista para o Luís colocar no README. A API roda em `http://localhost:8080`.
Erros voltam com a mensagem em texto, ou com um objeto `{ "campo": "mensagem" }` quando um
campo obrigatório falta ou é inválido.

## Quartos

| Método | Rota | O que faz |
|---|---|---|
| `GET` | `/quartos` | Lista os quartos ordenados por andar e número |
| `GET` | `/quartos?disponiveis=true` | Só os quartos com vaga (`false` traz só os lotados) |
| `GET` | `/quartos?andar=1&tipo=UTI` | Filtra por andar e por tipo (`ENFERMARIA`, `APARTAMENTO`, `UTI`); os filtros se somam |
| `GET` | `/quartos/disponiveis` | Atalho para `/quartos?disponiveis=true` |
| `GET` | `/quartos/{id}` | Busca um quarto |
| `POST` | `/quartos` | Cadastra: `numeroIdentificacao`, `andar`, `capacidadeMaxima`, `tipo` |
| `PUT` | `/quartos/{id}` | Atualiza os mesmos campos (a capacidade não pode ficar menor que a ocupação) |
| `DELETE` | `/quartos/{id}` | Remove um quarto sem pacientes internados |

A ocupação (`ocupacaoAtual`) e a situação (`DISPONIVEL` ou `OCUPADO`) são calculadas pelo
sistema; o cliente não envia esses campos.

## Internações

| Método | Rota | O que faz |
|---|---|---|
| `GET` | `/internacoes` | Lista as internações, da entrada mais recente para a mais antiga |
| `GET` | `/internacoes?pacienteId=1` | Histórico de internações de um paciente |
| `GET` | `/internacoes?quartoId=1&ativas=true` | Filtra por quarto e por situação; os filtros se somam |
| `GET` | `/internacoes/{id}` | Busca uma internação |
| `POST` | `/internacoes` | Interna: `pacienteId`, `profissionalId`, `quartoId`, `dataEntrada`, `dataPrevistaAlta`, `observacoes` |
| `PUT` | `/internacoes/{id}` | Altera `dataPrevistaAlta` e `observacoes` |
| `POST` | `/internacoes/{id}/alta` | Registra a alta: `data`, `observacoes`; libera o leito |
| `DELETE` | `/internacoes/{id}` | Remove a internação (se estava ativa, libera o leito) |

Cada internação volta com `situacao`: `ATIVA` ou `ENCERRADA`.

Respostas de erro mais comuns:

- **409:** quarto sem vaga (`QuartoSemVagasException`).
- **400:** paciente com internação ativa, alta anterior à entrada ou alta prevista anterior à entrada.
- **404:** paciente, profissional, quarto ou internação inexistente.

## Profissionais (só o cadastro)

| Método | Rota | O que faz |
|---|---|---|
| `POST` | `/profissionais` | Cadastra: `tipo` (`CLINICO_GERAL`, `ESPECIALISTA`, `CIRURGIAO`), `nome`, `registroProfissional`, `especialidade` (só especialista), `telefone`, `email` |

As outras rotas de `/profissionais` são do Caio. Esse cadastro foi adicionado na Sprint 3
porque não existia; o motivo está em `docs/alteracoes-fora-do-bloco-arthur.md`.

## Emergências

As rotas de `/consultas/emergencias` foram criadas pelo Arthur na Sprint 2. Na Sprint 3, a
ordenação passou para o Pedro, então elas entram na lista dele.
