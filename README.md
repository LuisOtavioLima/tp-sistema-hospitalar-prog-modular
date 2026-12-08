# tp-sistema-hospitalar-prog-modular
Trabalho Prático - Programação Modular

# Sistema Hospitalar

Trabalho prático da disciplina **Programação Modular** (POO em Java) — PUC Minas.

Sistema para gerenciar o dia a dia de um hospital: pacientes, profissionais de saúde, consultas, atendimentos de emergência, procedimentos cirúrgicos, internações e quartos.

## Tecnologias

- **Backend:** Java 21, Spring Boot 4.1.2 (Web MVC e Validation), Maven
- **Frontend:** HTML, CSS e JavaScript puro
- **Armazenamento:** H2 relacional em arquivo local, com persistência entre reinícios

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

- JDK 21
- Um navegador moderno
- Extensão Live Server do VS Code para servir o frontend em `localhost:5500`

### Backend

```bash
cd backend
./mvnw spring-boot:run        # Linux/macOS
mvnw.cmd spring-boot:run      # Windows
```

A API sobe em `http://localhost:8080`.

> Se aparecer "permission denied" no Linux/macOS, rode `chmod +x mvnw`.

### Frontend

Abra a pasta `frontend` no VS Code e inicie o `index.html` com o **Live Server**
(ou abra o arquivo diretamente no navegador). Mantenha o backend rodando.

### Testes

```bash
cd backend
./mvnw test
```

## Endpoints principais

| Recurso | Rota base |
|---|---|
| Pacientes | `/pacientes` |
| Profissionais | `/profissionais` |
| Consultas | `/consultas` |
| Emergências | `/consultas/emergencias` |
| Internações | `/internacoes` |
| Quartos | `/quartos` |
| Indicadores | `/indicadores` |

Os recursos seguem o padrão REST (`GET`, `POST`, `PUT`, `DELETE`), com ações adicionais como
`/consultas/{id}/confirmar`, `/iniciar`, `/concluir`, `/cancelar`, `/reagendar`
e `/internacoes/{id}/alta`.

O histórico consolidado de um paciente pode ser consultado em
`GET /pacientes/{id}/atendimentos`. Os indicadores ficam disponíveis em
`GET /indicadores?inicio=AAAA-MM-DD&fim=AAAA-MM-DD`; o período é opcional e, quando
informado, aplica-se às consultas concluídas.

O cadastro de pacientes exige nome, CPF válido, data de nascimento, telefone,
e-mail e endereço. O front-end de pacientes deve ser servido em `localhost:5500`
ou `127.0.0.1:5500` para acessar a API local.

### Persistência

Foi escolhido o H2 por ser um banco relacional embutido: a equipe não precisa instalar
um servidor separado para executar ou demonstrar o sistema. A aplicação persiste os
dados em `backend/data/sistema-hospitalar.mv.db`; o Hibernate atualiza o esquema
automaticamente. O arquivo local do banco está ignorado pelo Git, então cada integrante
inicia com seu próprio banco e precisa cadastrar os dados necessários.

## Modelo de domínio

- `Atendimento` (abstrata) → `Consulta` (abstrata) → `ConsultaRotina` / `ConsultaEspecializada`
- `Atendimento` → `AtendimentoEmergencia`
- `Atendimento` → `ProcedimentoCirurgico`
- `ProfissionalSaude` (abstrata) → `MedicoClinicoGeral`, `MedicoEspecialista`, `Cirurgiao`
- `Paciente`, `Quarto` e `Internacao`

## Equipe

- Luís Otávio
- Caio Giovanni
- Pedro Bastos
- Arthur Gabriel 

## Repositório

https://github.com/LuisOtavioLima/tp-sistema-hospitalar-prog-modular
