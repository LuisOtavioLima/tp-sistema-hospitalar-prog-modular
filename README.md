# tp-sistema-hospitalar-prog-modular
Trabalho Prático - Programação Modular

# Sistema Hospitalar

Trabalho prático da disciplina **Programação Modular** (POO em Java) — PUC Minas.

Sistema para gerenciar o dia a dia de um hospital: pacientes, profissionais de saúde, consultas, atendimentos de emergência, procedimentos cirúrgicos, internações e quartos.

## Tecnologias

- **Backend:** Java 21, Spring Boot 4.1.2 (Web MVC, Validation e Data JPA), Maven
- **Frontend:** HTML, CSS e JavaScript puro
- **Banco de dados:** H2 (relacional) em arquivo local, acessado pelo Spring Data JPA / Hibernate
- **Testes:** JUnit 5, MockMvc e H2 em memória

## Estrutura do projeto

```
├── backend/     # API REST (Spring Boot)
│   └── src/main/java/br/pucminas/sistema_hospitalar/
│       ├── model/        # Entidades e enums
│       ├── repository/   # Repositórios Spring Data JPA
│       ├── service/      # Regras de negócio
│       ├── controller/   # Endpoints REST
│       └── exception/    # Tratamento global de erros
├── frontend/    # Interface web (páginas, componentes e assets)
└── docs/        # Documentação (ex.: diagrama de classes)
```

## Como executar

### Pré-requisitos

- JDK 21 (o Maven não precisa ser instalado: o projeto traz o Maven Wrapper `mvnw`)
- Um navegador moderno
- Um servidor estático para o frontend: a extensão **Live Server** do VS Code ou o Python 3

Não é preciso instalar banco de dados: o H2 roda dentro da própria aplicação e cria o
arquivo do banco sozinho na primeira execução.

### Backend

```bash
cd backend
./mvnw spring-boot:run        # Linux/macOS
mvnw.cmd spring-boot:run      # Windows
```

A API sobe em `http://localhost:8080`. Na primeira vez o Maven baixa as dependências, o que
pode levar alguns minutos. O banco é criado em `backend/data/` e as tabelas são geradas
automaticamente pelo Hibernate.

> Se aparecer "permission denied" no Linux/macOS, rode `chmod +x mvnw`.

### Frontend

O frontend precisa ser servido por um servidor HTTP: abrir o `index.html` direto do disco
(`file://`) não funciona, porque as páginas são carregadas com `fetch` e módulos JavaScript.
Use uma das opções abaixo, com o backend rodando:

- **Live Server:** abra a pasta `frontend` no VS Code, clique com o botão direito em
  `index.html` e escolha *Open with Live Server*.
- **Python:**

  ```bash
  cd frontend
  python -m http.server 5500
  ```

Depois acesse `http://localhost:5500`. O sistema abre no Dashboard e o menu lateral leva às
outras páginas. O frontend chama a API em `http://localhost:8080` (constante `API_URL` em
`frontend/assets/js/api.js`).

### Testes

```bash
cd backend
./mvnw test          # Linux/macOS
mvnw.cmd test        # Windows
```

Os testes usam um banco H2 em memória (`backend/src/test/resources/application.properties`),
então não alteram os dados do banco de desenvolvimento.

## Endpoints

A API segue o padrão REST e responde em JSON. Datas no formato `AAAA-MM-DD` e horários no
formato `HH:mm`.

| Recurso | Rotas | Responsável |
|---|---|---|
| Pacientes | `GET/POST /pacientes`, `GET/PUT/DELETE /pacientes/{id}` | Luís |
| Histórico do paciente | `GET /pacientes/{id}/atendimentos` (consultas, internações, emergências e procedimentos) | Luís |
| Indicadores | `GET /indicadores?inicio=&fim=` (consultas realizadas no período, atendimentos por modalidade e por profissional, quartos disponíveis e ocupados) | Luís |
| Consultas | `/consultas` e as ações `/confirmar`, `/iniciar`, `/concluir`, `/cancelar`, `/nao-compareceu`, `/reagendar` e `/observacoes` | Pedro |
| Emergências | `/consultas/emergencias`, ordenadas da prioridade mais crítica para a menor | Pedro |
| Profissionais | `GET /profissionais?especialidade=`, `POST /profissionais`, `GET/PUT/DELETE /profissionais/{id}`, `GET /profissionais/{id}/procedimentos` | Caio |
| Quartos | `/quartos?disponiveis=&andar=&tipo=` e CRUD em `/quartos/{id}` | Arthur |
| Internações | `/internacoes?pacienteId=&quartoId=&ativas=`, CRUD e `POST /internacoes/{id}/alta` | Arthur |

As listas completas, com o corpo de cada requisição e os erros, estão em
[`docs/endpoints-pedro.md`](docs/endpoints-pedro.md) e
[`docs/endpoints-arthur.md`](docs/endpoints-arthur.md).

O cadastro de pacientes exige nome, CPF válido (único no sistema), data de nascimento,
telefone, e-mail e endereço.

O cadastro de profissionais exige nome, registro profissional (único), tipo, telefone e
e-mail. A especialidade é obrigatória para o médico especialista; para o clínico geral e o
cirurgião, quando fica em branco, vira "Clínica geral" e "Cirurgia geral". O tipo não muda
depois do cadastro.

### Erros

Os erros passam pelo `GlobalExceptionHandler` e voltam com uma mensagem em texto:

| Status | Quando |
|---|---|
| 400 | Campo obrigatório ausente ou inválido (volta `{ "campo": "mensagem" }`), regra de negócio violada ou profissional incompatível (`ProfissionalIncompativelException`) |
| 404 | Recurso inexistente (`RecursoNaoEncontradoException`) |
| 409 | Horário ocupado (`AtendimentoIndisponivelException`), quarto sem vaga (`QuartoSemVagasException`) ou registro que não pode ser removido por estar ligado a outros dados |

## Banco de dados e justificativa da escolha

O sistema usa um banco **relacional**, o **H2**, acessado pelo **Spring Data JPA**
(Hibernate). A escolha foi feita por estes motivos:

- **Os dados são relacionados entre si.** Uma consulta liga um paciente a um profissional;
  uma internação liga paciente, profissional e quarto; o histórico reúne tudo isso por
  paciente. Num banco relacional essas ligações viram chaves estrangeiras, e o próprio banco
  garante a integridade: por exemplo, não deixa apagar um paciente que tem internações
  (regra 7).
- **As hierarquias do modelo cabem bem no JPA.** `Atendimento` e `ProfissionalSaude` são
  mapeadas com herança em tabela única (`SINGLE_TABLE`), com uma coluna que diz o tipo de
  cada registro.
- **H2 não precisa de instalação.** Ele roda dentro da aplicação, então qualquer integrante
  (ou o professor) sobe o sistema só com o JDK. Em modo arquivo, os dados continuam salvos
  depois de reiniciar a aplicação (`backend/data/sistema-hospitalar.mv.db`).
- **Fácil de trocar.** Como o acesso é feito pelo JPA, trocar para MySQL ou PostgreSQL exige
  apenas mudar a dependência do driver e o `application.properties`; o código não muda.

O arquivo do banco é ignorado pelo Git, então cada máquina começa com o banco vazio. Para
zerar os dados, basta parar o backend e apagar a pasta `backend/data`.

> **Banco criado por uma versão antiga:** a situação da consulta passou a ficar numa coluna
> própria (`situacao_consulta`). Se o backend der erro ao salvar consultas num banco criado
> antes dessa mudança, pare o backend, apague `backend/data/` e suba de novo.

## Modelo de domínio

- `Atendimento` (abstrata) → `Consulta` (abstrata) → `ConsultaRotina` / `ConsultaEspecializada`
- `Atendimento` → `AtendimentoEmergencia`
- `Atendimento` → `ProcedimentoCirurgico`
- `ProfissionalSaude` (abstrata) → `MedicoClinicoGeral`, `MedicoEspecialista`, `Cirurgiao`
- `Paciente`, `Quarto` e `Internacao`

## Documentação

- [`docs/uml/`](docs/uml/): diagrama de classes
- [`docs/endpoints-pedro.md`](docs/endpoints-pedro.md) e [`docs/endpoints-arthur.md`](docs/endpoints-arthur.md): endpoints detalhados
- [`docs/conferencia-bloco-arthur.md`](docs/conferencia-bloco-arthur.md): conferência de quartos, internações e telas
- [`docs/alteracoes-fora-do-bloco-arthur.md`](docs/alteracoes-fora-do-bloco-arthur.md) e
  [`docs/alteracoes-fora-do-bloco-pedro.md`](docs/alteracoes-fora-do-bloco-pedro.md): mudanças feitas fora do próprio bloco e o motivo

## Equipe

- Luís Otávio
- Caio Giovanni
- Pedro Bastos
- Arthur Gabriel 

## Repositório

https://github.com/LuisOtavioLima/tp-sistema-hospitalar-prog-modular
