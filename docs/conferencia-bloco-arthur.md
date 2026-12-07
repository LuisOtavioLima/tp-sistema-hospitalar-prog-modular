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
| Histórico de internações | Feito com os repositórios em memória; falta conferir no banco | `GET /internacoes?pacienteId=`; `InternacaoServiceTest.historicoFiltraPorPacienteEOrdenaDoMaisRecente`, `QuartoInternacaoEmergenciaApiTest.historicoDeInternacoesDoPacienteSaiDoMaisRecenteParaOMaisAntigo` |
| Páginas no desktop e no celular, com estados de erro e de lista vazia | Revisado (detalhes abaixo) | Conferido no navegador |
| Testes de internações revisados | 115 testes passando em `./mvnw test`, nenhuma falha | `InternacaoTest`, `InternacaoServiceTest`, `QuartoTest`, `QuartoServiceTest`, `QuartoInternacaoEmergenciaApiTest`, `ProfissionalCadastroApiTest` |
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

## Depende de outros blocos

- **Banco de dados (Luís):** o mapeamento JPA de `Quarto`, `Internacao` e
  `AtendimentoEmergencia` está pronto. Falta conferir o histórico de internações e a regra 7
  (dados continuam lá depois de reiniciar) quando a configuração do banco estiver na `main`.
- **Subir do zero pelo README (Luís):** refazer quando o README final estiver na `main`.
