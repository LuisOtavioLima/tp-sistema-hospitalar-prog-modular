# Alterações fora do bloco do Arthur

Este documento lista o que o Arthur precisou mexer em partes que, pela distribuição de
tarefas, são de outros integrantes, e explica o motivo de cada mudança. A regra que
seguimos foi mexer no código dos outros só quando, sem a mudança, a parte do Arthur não
funcionava. Cada mudança foi feita do menor jeito possível, para facilitar o merge.

## Sprint 3 (branch `sprint3-arthur`)

Quando a Sprint 3 começou, a base que o Luís publicaria primeiro (banco de dados, as três
exceções e o utilitário funcional) ainda não estava na `main`. As mudanças abaixo
saíram disso.

### 1. `QuartoSemVagasException` e o tratamento dela (parte do Luís)

- **Arquivos:** `exception/QuartoSemVagasException.java` (novo) e um método novo em
  `exception/GlobalExceptionHandler.java`.
- **O que mudou:** criei só a exceção que é minha de lançar. Ela herda de
  `RegraNegocioException` e o handler devolve **409 Conflict** com a mensagem.
- **Por quê:** a regra "quarto sem vaga" e o aviso na tela de internações dependem dessa
  exceção, e ela ainda não existia. Não criei as outras duas exceções
  (`AtendimentoIndisponivelException` e `ProfissionalIncompativelException`), porque
  não são usadas no meu bloco.
- **Para o Luís:** se você criar as exceções com outro formato (por exemplo, sem herdar de
  `RegraNegocioException`), é só manter o nome da classe e o status 409. O teste
  `internacaoEmQuartoLotadoRetorna409` confere isso.

### 2. Dependência `jakarta.persistence-api` no `pom.xml` (parte do Luís)

- **O que mudou:** adicionei só a API de anotações do JPA (`@Entity`, `@Id`,
  `@ManyToOne`...). A versão vem do Spring Boot.
- **Por quê:** o meu item "mapeamento para o banco de `Quarto`, `Internacao` e
  `AtendimentoEmergencia`" precisa dessas anotações para compilar. **Não** escolhi banco,
  **não** adicionei o `spring-boot-starter-data-jpa` nem driver e **não** troquei os
  repositórios em memória: isso continua sendo do Luís.
- **Para o Luís:** quando entrar o `spring-boot-starter-data-jpa`, ele já traz essa API e
  esta dependência pode ser removida. O mapeamento das minhas classes depende do seu:
  - `Internacao` usa `@ManyToOne` para `Paciente` e `ProfissionalSaude`, que precisam ser
    `@Entity`;
  - `AtendimentoEmergencia` herda `id`, data, horário, paciente e profissional de
    `Atendimento`, então a estratégia de herança (`@Inheritance`) fica no seu mapeamento.

### 3. Liberação de CORS no back-end (sem dono)

- **Arquivo:** `config/CorsConfig.java` (novo).
- **Por quê:** o front-end roda no Live Server (porta 5500) e a API na 8080. Sem essa
  configuração o navegador bloqueia todas as chamadas, e nenhuma página consegue falar com
  a API. Vale para as páginas de todo mundo.

### 4. Roteador do front-end carregando o JS de cada página (arquivo compartilhado)

- **Arquivo:** `frontend/assets/js/utils.js`.
- **O que mudou:** depois de colocar o HTML da página em `#content`, o roteador importa
  `pages/<rota>/<rota>.js` e chama a função `init()` exportada por ele, se houver.
- **Por quê:** scripts colocados com `innerHTML` não são executados pelo navegador, então
  nenhum `.js` de página rodava. Páginas cujo `.js` ainda está vazio continuam funcionando
  como antes.
- **Para Luís, Pedro e Caio:** no `.js` da sua página, basta exportar
  `export async function init() { ... }`, que ela é chamada toda vez que a página abre.

### 5. Arquivos novos de apoio no front-end (compartilhados)

- `frontend/assets/js/api.js`: `api.get/post/put/delete`, que já devolvem o JSON e
  transformam a resposta de erro do `GlobalExceptionHandler` em mensagem para a tela
  (`erro.message`) e status HTTP (`erro.status`).
- `frontend/assets/js/helpers.js`: formatação de data, escape de HTML e fechamento de
  modais.
- Criei esses arquivos para as minhas três páginas, mas qualquer página pode importar.

### 6. Cadastro de profissional: `POST /profissionais` (parte do Caio)

- **Arquivos:** `dto/ProfissionalRequest.java` (novo), método `cadastrar` em
  `service/ProfissionalService.java` e método `cadastrar` em
  `controller/ProfissionalController.java`. Testes em `ProfissionalCadastroApiTest`.
- **Por quê:** a API não tinha como criar profissionais. Sem isso, a página de
  Profissionais (que é minha) não consegue cadastrar, e nenhuma internação pode ser
  registrada, porque toda internação exige um profissional responsável.
- **O que faz:** recebe `tipo` (`CLINICO_GERAL`, `ESPECIALISTA` ou `CIRURGIAO`), cria a
  classe filha certa, exige especialidade só para o especialista e não aceita registro
  profissional repetido. Não mexi no modelo nem no filtro por especialidade do Caio.
- **Para o Caio:** a edição (`PUT`) não foi feita, então o botão "Editar" saiu da tabela
  de profissionais. Se quiser assumir o cadastro, pode substituir à vontade, mantendo o
  mesmo corpo da requisição.

## Merge com a `main` (depois do PR #12 do Luís)

O Luís colocou o banco H2 com Spring Data JPA. Os conflitos foram resolvidos assim:

- **Mapeamento de `Quarto`, `Internacao` e `AtendimentoEmergencia`:** nós dois anotamos as
  mesmas classes. Ficou a versão desta branch (com imports e comentários). Os nomes de
  tabela passaram a ser os do Luís: `quartos` e `internacoes`. O
  `@DiscriminatorValue("EMERGENCIA")` dele também entrou.
- **`AtendimentoEmergencia` sem `nullable = false`:** todos os atendimentos ficam numa
  tabela só (`SINGLE_TABLE`). Por isso, as colunas de prioridade e situação precisam
  aceitar vazio, porque as consultas comuns não as preenchem.
- **`QuartoSemVagasException`:** ficou a versão desta branch, que já monta a mensagem com o
  número e a capacidade do quarto. O meu handler 409 saiu, porque o handler do Luís
  (`tratarConflitoDeDisponibilidade`) já trata essa exceção com 409, e o Spring não sobe com
  dois handlers para a mesma exceção.
- **`pom.xml`:** saiu a dependência `jakarta.persistence-api` do item 2, porque agora ela
  vem pelo `spring-boot-starter-data-jpa`.
- **`utils.js`:** nós dois fizemos o roteador carregar o JS da página. Ficou a versão desta
  branch, que também funciona para páginas sem `init()`.

### 7. Histórico do paciente carregado junto (`Paciente`, parte do Luís)

- **O que mudou:** `@ElementCollection(fetch = FetchType.EAGER)` no `historicoMedico`.
- **Por quê:** a coleção vinha do banco só quando era usada (lazy). Na hora de montar o
  JSON de um paciente, ou de uma internação que mostra o paciente, a conexão já estava
  fechada e a API devolvia 500 (`LazyInitializationException`). Isso também acontecia no
  `GET /pacientes`.

### 8. Configuração de banco só para os testes (`src/test/resources`)

- **O que mudou:** foi criado `backend/src/test/resources/application.properties`, com H2
  em memória e o banco recriado a cada contexto.
- **Por quê:** sem isso, os testes com `@SpringBootTest` gravavam no banco de
  desenvolvimento (`./data`) e dependiam do que já estava lá.

### Testes do meu bloco ajustados para o banco

- O `InternacaoServiceTest` sobe o Spring com o banco de teste, e o
  `QuartoInternacaoEmergenciaApiTest` cadastra o profissional pela API. Classes anônimas de
  `ProfissionalSaude` não são entidades JPA.
- O `InternacaoService` ganhou `@Transactional` nos métodos que gravam e passou a salvar o
  paciente depois de escrever a alta no histórico.

### Testes de outros blocos que quebraram com o banco (não alterei)

- **`ConsultaApiTest`:** cadastra o profissional como classe anônima de
  `ProfissionalSaude`, o que o JPA não aceita (16 erros). Dá para usar `new
  MedicoClinicoGeral()` com os setters ou o `POST /profissionais`.
- **`PacienteControllerTest` (Luís):** `deveCriarPacienteComSucesso` não envia telefone,
  data de nascimento e endereço, que agora são obrigatórios, e recebe 400.

## Observações para os outros blocos (não alterei)

- **JSON de `ProfissionalSaude` (Caio):** a resposta não diz qual é a classe filha. A tela
  de profissionais descobre o tipo pelos campos (`especialidade` → especialista,
  `procedimentosRealizados` → cirurgião). Um campo `tipo` no JSON deixaria isso mais
  simples.
- **`Cirurgiao` ↔ `ProcedimentoCirurgico` (Caio):** o cirurgião guarda a lista de
  procedimentos e cada procedimento aponta para o cirurgião. Quando essa lista tiver itens,
  o JSON entra em loop infinito. Um `@JsonIgnore` em um dos lados resolve.
- **Porta 8080:** o front-end chama `http://localhost:8080` (constante `API_URL` em
  `api.js`).

## Endpoints do bloco do Arthur (para o README)

| Método | Rota | O que faz |
|---|---|---|
| `GET` | `/quartos?disponiveis=&andar=&tipo=` | Lista os quartos; os filtros são opcionais e se somam |
| `GET` | `/quartos/disponiveis` | Atalho para `/quartos?disponiveis=true` |
| `GET` | `/quartos/{id}` | Busca um quarto |
| `POST` | `/quartos` | Cadastra um quarto |
| `PUT` | `/quartos/{id}` | Atualiza número, andar, capacidade e tipo |
| `DELETE` | `/quartos/{id}` | Remove um quarto sem pacientes internados |
| `GET` | `/internacoes?pacienteId=&quartoId=&ativas=` | Histórico de internações, da mais recente para a mais antiga |
| `GET` | `/internacoes/{id}` | Busca uma internação |
| `POST` | `/internacoes` | Interna um paciente (409 se o quarto estiver lotado) |
| `PUT` | `/internacoes/{id}` | Altera a alta prevista e as observações |
| `POST` | `/internacoes/{id}/alta` | Registra a alta e libera o leito |
| `DELETE` | `/internacoes/{id}` | Remove uma internação (libera o leito se estava ativa) |
| `POST` | `/consultas/emergencias` | Registra um atendimento de emergência |
| `GET` | `/consultas/emergencias?situacao=` | Lista as emergências, da prioridade mais crítica para a menor |
| `POST` | `/consultas/emergencias/{id}/iniciar` | Inicia o atendimento com um profissional |
| `POST` | `/consultas/emergencias/{id}/concluir` | Conclui o atendimento |
| `POST` | `/profissionais` | Cadastra um profissional (ver item 6) |

As rotas de `/consultas/emergencias` foram criadas pelo Arthur na Sprint 2. Na Sprint 3, a
ordenação das emergências passou para o Pedro, então ele confirma essas linhas na lista dele.

## Entrega final

### 9. Layout do celular no `global.css` (Luís / Pedro)

- **O que mudou:** foi adicionado um `@media (max-width: 768px)` no fim de
  `frontend/assets/css/global.css`. Nele:
  - a `.layout-principal` vira coluna;
  - a `#sidebar` ocupa a largura toda, com os links em uma linha que rola para o lado;
  - o título da barra lateral, a busca e o usuário do cabeçalho somem.
- **Por quê:** a entrega final pede a revisão das páginas no celular. A barra lateral tinha
  220 px fixos e deixava só uns 150 px de conteúdo numa tela de 390 px, então nenhuma
  página cabia. Fora do celular nada mudou.
- **Para o Luís e o Pedro:** como o layout é compartilhado, as outras páginas também ganham
  esse ajuste. Se preferirem outro visual para o menu no celular, podem trocar, desde que a
  barra lateral não fique com largura fixa nessa faixa de tela.

A lista de endpoints atualizada, com os campos de cada requisição, está em
`docs/endpoints-arthur.md`.
