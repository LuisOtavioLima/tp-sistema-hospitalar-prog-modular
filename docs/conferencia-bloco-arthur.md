# Conferência do bloco do Arthur (entrega final)

Quartos e internações, do banco até a tela, e revisão das páginas de Profissionais, Quartos
e Internações. Cada item da distribuição de tarefas está aqui com o que foi conferido e o
teste que cobre.

## Itens da entrega final

| Item | Situação | Onde está coberto |
|---|---|---|
| Quarto com número, tipo, capacidade e situação | Feito | `Quarto` (`numeroIdentificacao`, `tipo`, `capacidadeMaxima`, `situacao`, além de `andar` e `ocupacaoAtual`); `QuartoTest` |
| Internação com paciente, quarto, entrada, alta e situação | Feito; a situação foi adicionada na entrega final | `Internacao` + `SituacaoInternacao`; `InternacaoTest.situacaoAcompanhaEntradaEAlta` |
| Ocupação nunca acima da capacidade, com aviso de quarto sem vaga na tela | Feito | `QuartoSemVagasException` (409); `QuartoTest.ocupacaoNuncaPassaDaCapacidade`, `InternacaoServiceTest.quartoLotadoLancaQuartoSemVagasENaoSalvaAInternacao`, `QuartoInternacaoEmergenciaApiTest.internacaoEmQuartoLotadoRetorna409`; na tela, o aviso "Quarto sem vaga" no modal de nova internação |
| Sem duas internações simultâneas do mesmo paciente | Feito | `InternacaoServiceTest.pacienteNaoPodeTerDuasInternacoesSimultaneas`; na tela, o paciente já internado aparece bloqueado |
| Alta liberando a vaga e atualizando a situação do quarto | Feito | `InternacaoServiceTest.altaLiberaAVagaEAtualizaASituacaoDoQuarto`, `QuartoInternacaoEmergenciaApiTest.internacaoOcupaEAltaLiberaOQuarto` |
| Alta não pode ser anterior à entrada | Feito | `InternacaoTest.altaAnteriorAEntradaEhRejeitadaENaoLiberaAVaga`, `InternacaoServiceTest.altaAnteriorAEntradaNaoLiberaAVaga`; na tela, o campo de data não aceita antes da entrada e o erro aparece no modal |
| Histórico de internações | Conferido no banco H2 do Luís, inclusive depois de reiniciar o back-end (detalhes abaixo) | `GET /internacoes?pacienteId=`; `InternacaoServiceTest.historicoFiltraPorPacienteEOrdenaDoMaisRecente`, `QuartoInternacaoEmergenciaApiTest.historicoDeInternacoesDoPacienteSaiDoMaisRecenteParaOMaisAntigo` |
| Páginas no desktop e no celular, com estados de erro e de lista vazia | Revisado (detalhes abaixo) | Conferido no navegador |
| Testes de internações revisados | Todos os testes do bloco passam com o banco (o `InternacaoServiceTest` e o `QuartoServiceTest` passaram a usar o H2 em memória) | `InternacaoTest`, `InternacaoServiceTest`, `QuartoTest`, `QuartoServiceTest`, `QuartoInternacaoEmergenciaApiTest`, `ProfissionalCadastroApiTest` |
| Lista de endpoints para o README | Feito | `docs/endpoints-arthur.md` |

## Revisão das páginas

Conferi as três páginas no navegador com a API rodando, numa largura de desktop e numa de
celular (390 px):

- **Dados reais:** nenhuma das três páginas tem mais dados de exemplo. Os indicadores
  mostram "—" até a API responder (antes mostravam "00", que parecia um número de verdade).
- **Lista vazia:** com o back-end sem nenhum cadastro, cada página explica o que fazer
  ("Nenhum quarto cadastrado ainda. Use + Novo quarto…"). No modal de nova internação, os
  campos avisam quando não há paciente, profissional ou quarto.
- **Erro:** com o back-end desligado, as três páginas mostram "Não foi possível conectar ao
  servidor. Verifique se o back-end está rodando." em destaque.
- **Erros de regra:** as mensagens do back-end aparecem dentro do modal: número de quarto
  repetido, capacidade menor que a ocupação, quarto com pacientes, quarto sem vaga, alta
  anterior à entrada, registro profissional repetido e e-mail inválido.
- **Celular:** a barra lateral global ocupava 220 px e deixava só 150 px para as páginas.
  Com o ajuste no `global.css` (explicado em `docs/alteracoes-fora-do-bloco-arthur.md`),
  nada passa da largura da tela. Tabelas largas rolam dentro do próprio card, e os modais
  ficam em uma coluna.
- **Profissionais:** a lista não depende mais de `/consultas`. Se as consultas falharem, os
  profissionais continuam aparecendo, só sem a contagem de consultas do dia e sem a agenda.

## Conferência com o banco (depois do merge com a `main`)

Subi o back-end com um banco H2 em arquivo separado, para não mexer no `./data` de
ninguém, e fiz este roteiro:

1. Cadastrei um profissional, uma paciente e o quarto 101 (capacidade 1).
2. Internei a paciente. Uma segunda internação dela foi recusada ("já possui uma
   internação ativa").
3. Registrei a alta e internei a paciente de novo.
4. **Reiniciei o back-end.**
5. `GET /internacoes?pacienteId=1` devolveu as duas internações, da mais recente
   (`ATIVA`) para a mais antiga (`ENCERRADA`). O quarto continuou com ocupação 1, e o
   registro da alta continuou no histórico da paciente.

Para isso funcionar, foram feitos dois ajustes, explicados em
`docs/alteracoes-fora-do-bloco-arthur.md`: o histórico do paciente passou a ser carregado
junto com o paciente, e o `InternacaoService` passou a salvar o paciente na alta.

## Revisão final do projeto (com tudo mesclado na `main`)

Com o trabalho dos quatro na `main`, refiz a conferência do sistema inteiro. As correções
estão explicadas em `docs/alteracoes-fora-do-bloco-arthur.md` (itens 10 a 13).

- **Testes:** a suíte inteira passa com `./mvnw test`: 148 testes (contando os testes
  aninhados do Pedro), nenhuma falha.
- **Subir do zero pelo README:** subi o backend com um banco novo e servi o frontend com
  `python -m http.server 5500`. Com o banco vazio, as seis páginas mostram mensagens de lista
  vazia.
- **Dados reais:** cadastrei, pela API e pelas telas, pacientes, profissionais dos três
  tipos, quartos em dois andares, consultas (uma concluída), internações (uma com alta) e uma
  emergência. Conferi o dashboard, pacientes (edição mantendo o histórico, CPF repetido e CPF
  inválido), quartos, internações (quarto lotado e paciente internado bloqueados, alta antes
  da entrada recusada, alta liberando o leito), profissionais e consultas (horário ocupado
  mostrando o erro e horário livre agendado).
- **Celular (390 px):** nenhuma das seis páginas passa da largura da tela.
- **Erro:** com o backend desligado, o dashboard e as páginas mostram o aviso de conexão.
- **Regra 7:** reiniciei o backend e todos os dados continuaram iguais: pacientes,
  consultas, internações, ocupação dos quartos, históricos e indicadores.
- **Remoção protegida:** apagar um paciente com internação devolve 409 com mensagem clara,
  e o paciente continua no banco.

## Conferência com o enunciado (`PM_TRABALHOPRATICO-4.pdf`)

As mudanças feitas para fechar as diferenças estão no item 14 de
`docs/alteracoes-fora-do-bloco-arthur.md`. Depois delas, a suíte tem 153 testes, nenhuma falha.

| Escopo do enunciado | Onde está |
|---|---|
| Gerenciamento de pacientes | `/pacientes` e página de pacientes (cadastrar, editar, excluir, buscar) |
| Gerenciamento de profissionais | `/profissionais` e página de profissionais (cadastrar, editar, excluir, filtrar) |
| Agendamento e controle de consultas | `/consultas` e página de consultas (agendar, confirmar, iniciar, concluir, cancelar, reagendar) |
| Controle de internações | `/internacoes` e página de internações (internar, editar, alta) |
| Gerenciamento de quartos | `/quartos` e página de quartos |
| Controle de disponibilidade | horário do profissional e do paciente nas consultas, vagas dos quartos |
| Histórico de atendimentos | `historicoMedico` do paciente e `GET /pacientes/{id}/atendimentos` |
| Informações médicas e administrativas | `GET /indicadores` e dashboard |

| Regra | Como é garantida | Teste |
|---|---|---|
| 1. Várias consultas e internações por paciente | relação de um paciente para vários atendimentos | `ConsultaServiceTest`, `QuartoInternacaoEmergenciaApiTest` (histórico de internações) |
| 2. Consulta com profissional e paciente | campos obrigatórios no `ConsultaRequest` | `ConsultaApiTest` |
| 3. Profissional sem dois atendimentos no mesmo horário | `AtendimentoIndisponivelException` (409) | `ConsultaServiceTest` |
| 4. Internação com paciente e quarto disponível | `InternacaoService.criar` | `InternacaoServiceTest`, `QuartoInternacaoEmergenciaApiTest` |
| 5. Capacidade do quarto | `QuartoSemVagasException` (409) | `QuartoTest`, `QuartoInternacaoEmergenciaApiTest` |
| 6. Histórico | consulta concluída e alta gravam no histórico; editar o paciente não apaga | `PacienteRevisaoApiTest` |
| 7. Disponibilidade e integridade | banco H2 em arquivo; remoção de registro em uso devolve 409 | `PacienteRevisaoApiTest`, `ProfissionalCadastroApiTest` |

Os campos mínimos de cada entidade também batem com o enunciado; o único que faltava era a
especialidade de todo profissional.

Pela tela: editei e excluí profissionais (o que tem consulta mostra o 409), cadastrei um
especialista (a especialidade fica obrigatória), conferi que só o especialista aparece na
consulta especializada e excluí pacientes (o que tem internação mostra o 409). No celular
(390 px) as páginas não passam da largura da tela.

## Pendências de outros blocos

- **Procedimento cirúrgico e sala cirúrgica (Caio):** o modelo existe e tem testes, mas não
  há `SalaCirurgica` nem endpoint para agendar, iniciar ou concluir um procedimento. Não fiz
  porque seria funcionalidade nova num bloco que não é meu.
- **Subir do zero pelo README (Luís):** refazer quando o README final estiver na `main`.
