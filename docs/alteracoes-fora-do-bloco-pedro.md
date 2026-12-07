# Alterações fora do bloco do Pedro

Este documento lista o que o Pedro precisou mexer em partes que, pela distribuição de
tarefas, são de outros integrantes, e explica o motivo de cada mudança. Seguimos a mesma
regra do Arthur: mexer no código dos outros só quando, sem a mudança, a parte do Pedro não
funcionava, e sempre do menor jeito possível, para facilitar o merge.

## Sprint 3 (branch `sprint03-pedro`)

Quando a Sprint 3 começou, a base que o Luís publicaria primeiro (banco de dados, as três
exceções e o utilitário funcional) ainda não estava na `main`. As mudanças abaixo saíram
disso.

### 1. `AtendimentoIndisponivelException` e `ProfissionalIncompativelException` (parte do Luís)

- **Arquivos:** `exception/AtendimentoIndisponivelException.java` e
  `exception/ProfissionalIncompativelException.java` (novos) e dois métodos novos no fim de
  `exception/GlobalExceptionHandler.java`.
- **O que mudou:** as duas herdam de `RegraNegocioException`, como a
  `QuartoSemVagasException` do Arthur, e recebem só a mensagem no construtor. O handler
  devolve **409 Conflict** para `AtendimentoIndisponivelException` e **400 Bad Request** para
  `ProfissionalIncompativelException`, os status combinados na distribuição de tarefas.
- **Por quê:** as regras de horário do profissional, de atendimentos simultâneos do paciente
  e de compatibilidade de especialidade precisam lançar essas exceções, e elas ainda não
  existiam.
- **Para o Luís:** se você criar as exceções em outro formato, é só manter o nome das classes
  e os status. Os testes `profissionalNaoTemDuasConsultasNoMesmoHorario` e
  `pacienteNaoTemDoisAtendimentosSimultaneos` (em `ConsultaApiTest`) conferem o 409.
- **Para o Caio:** a `ProfissionalIncompativelException` também é a que você lança no
  procedimento cirúrgico com cirurgião não habilitado. Ela recebe a mensagem pronta, então
  serve para os dois casos. Se você também criar esse arquivo, mantenha um só na hora do
  merge.

### 2. Método de compatibilidade `atendeEspecialidade(String)` (parte do Caio)

- **Arquivo:** `model/ProfissionalSaude.java` (um método novo no fim da classe).
- **O que faz:** devolve `true` só se o profissional tem especialidade (implementa
  `PossuiEspecialidade`, como o `MedicoEspecialista`) e ela é igual à pedida, sem
  diferenciar maiúsculas e minúsculas.
- **Por quê:** a distribuição diz que a `ConsultaEspecializada` usa o método de
  compatibilidade do Caio, mas ele ainda não estava na `main`. Usei o nome sugerido no
  documento (`atendeEspecialidade(...)`) para a gente não precisar renomear depois.
- **Para o Caio:** pode trocar a implementação à vontade (por exemplo, sobrescrever em
  `MedicoEspecialista`), desde que a assinatura continue
  `boolean atendeEspecialidade(String especialidade)` em `ProfissionalSaude`. O teste
  `metodoDeCompatibilidadeDoProfissional` (em `ConsultaServiceTest`) confere o comportamento.

### 3. Dependência `jakarta.persistence-api` no `pom.xml` (parte do Luís)

- **O que mudou:** a mesma dependência que o Arthur adicionou, com o mesmo texto e no mesmo
  lugar, para o Git juntar as duas branches sem conflito.
- **Por quê:** o meu item "mapeamento para o banco de `ConsultaRotina`,
  `ConsultaEspecializada` e `SituacaoConsulta`" precisa das anotações (`@Entity`,
  `@Enumerated`...) para compilar. **Não** escolhi banco nem troquei os repositórios em
  memória.
- **Para o Luís:** `Consulta`, `ConsultaRotina` e `ConsultaEspecializada` são `@Entity` e
  têm construtor vazio `protected`. Os campos herdados (id, data, horário, paciente,
  profissional, motivo) e a estratégia de herança (`@Inheritance`) ficam no seu mapeamento
  de `Atendimento`. `SituacaoConsulta` é gravada pelo nome (`EnumType.STRING`).

### 4. Infraestrutura do front-end do Arthur (`api.js`, `helpers.js`, roteador e CORS)

- **O que mudou:** trouxe para a minha branch o commit do Arthur "feat: cliente da api e
  cors" com `git cherry-pick`, sem alterar nada. O conteúdo é idêntico ao da branch dele,
  então não gera conflito quando as duas forem juntadas.
- **Por quê:** a página de consultas precisa chamar a API, e o roteador precisa rodar o
  `consultas.js`. Reescrever esses arquivos criaria duas versões do mesmo código.

### 5. Ordenação das emergências (código do Arthur da Sprint 2)

- **Arquivo:** `service/AtendimentoEmergenciaService.java`.
- **O que mudou:** a ordenação, que estava escrita dentro do `sorted(...)`, virou a constante
  `POR_PRIORIDADE` (um `Comparator`), e a listagem ganhou um método `listar(Predicate,
  Comparator)`. A rota `GET /consultas/emergencias` continua igual, inclusive o padrão
  `situacao=AGUARDANDO`.
- **Por quê:** na Sprint 3 a ordenação das emergências passou para o Pedro. Os testes do
  Arthur (`emergenciasAguardandoSaemOrdenadasPorPrioridade` e os outros de emergência)
  continuam passando sem mudança.

## Observações para os outros blocos (não alterei)

- **Cadastro de profissional:** a página de consultas lista os profissionais de
  `GET /profissionais`, mas só dá para cadastrá-los pelo `POST /profissionais`, que está na
  branch do Arthur. Enquanto ela não for juntada, a agenda aparece vazia com o aviso
  "Nenhum profissional cadastrado".
- **Tipo do profissional no JSON (Caio):** a página descobre o tipo pelos campos, como a do
  Arthur (`especialidade` → especialista, `procedimentosRealizados` → cirurgião,
  `consultasRealizadas` → clínico geral). Um campo `tipo` no JSON deixaria isso mais simples.
- **Atendimentos simultâneos e procedimentos cirúrgicos:** as regras de horário do
  profissional e do paciente conferem as **consultas**. O procedimento cirúrgico (Caio) usa
  `dataHoraPrevista` e o campo `cirurgiao`, e ainda não tem serviço de agendamento. Quando
  tiver, vale combinar se uma consulta deve bloquear uma cirurgia no mesmo horário e
  vice-versa.
- **Layout no celular:** a barra lateral tem 220 px fixos, então a página fica espremida no
  celular. O Arthur já resolveu isso no `global.css` da branch `entregafinal-arthur`.
