# Sistema de Gerenciamento de Filas — Poupatempo

Aplicação web desenvolvida para a disciplina de **Desenvolvimento Web** (UFSCar — Campus Sorocaba) seguindo o padrão arquitetural **MVC (Model-View-Controller)** em Java, persistência em **PostgreSQL**, front-end reativo com **Vue.js 3** e atualizações assíncronas via **AJAX (Fetch API)**.

O sistema gerencia todo o ciclo de atendimento presencial de uma unidade do Poupatempo, controlando a emissão de senhas, a fila de espera por serviço/guichê, a chamada inteligente e o painel público em tempo real sem necessidade de recarregamento manual do navegador.

---

## Tecnologias Utilizadas

* **Back-end:** Java, Javax Servlet API 4.0.1, Google Gson 2.11.0
* **Front-end:** HTML5, CSS3, Vue.js 3 (CDN), Fetch API (AJAX), Web Audio API
* **Banco de Dados:** PostgreSQL (Driver JDBC 42.7.4)
* **Build e Servidor:** Apache Maven e Apache Tomcat 9

---

## Funcionalidades e Regras de Negócio

* **Três Interfaces Independentes:**
  * **Totem de Autoatendimento (`totem.html`):** Seleção do serviço desejado, escolha entre atendimento **Normal** ou **Prioritário**, geração automática do código (`[P|N]-[SIGLA]-[000]`) e exibição da quantidade de pessoas aguardando à frente.
  * **Guichê do Atendente (`guiche.html`):** Visualização da fila filtrada conforme os serviços habilitados para o guichê, chamada automática da próxima senha, rechamada no painel, início de atendimento, finalização ou marcação de ausência.
  * **Painel Público (`painel.html`):** Exibição em tempo real (atualização via *polling* AJAX a cada 2 segundos) da senha chamada, número do guichê, histórico das últimas chamadas, destaque visual animado e alerta sonoro.
* **Regra de Proporção 2:1:** O servidor garante preferência às senhas prioritárias, mas limita a chamada a no máximo **2 senhas prioritárias consecutivas** antes de chamar obrigatoriamente **1 senha normal** (caso exista alguma compatível aguardando na fila do guichê).
* **Ciclo de Vida e Auditoria Temporal:** Cada senha transita pelos estados `AGUARDANDO`, `CHAMADA`, `EM ATENDIMENTO`, `FINALIZADA` ou `AUSENTE`, registrando no PostgreSQL os horários (`TIMESTAMP`) de emissão, chamada, início e término.

---

## Estrutura do Projeto (Arquitetura MVC)

```text
Sistema-Poupatempo/
├── database/
│   ├── schema.sql                # Criação das tabelas, chaves e restrições
│   └── info_teste.sql            # Carga inicial de serviços, guichês e senhas
├── src/main/
│   ├── java/
│   │   ├── controller/           # Servlets HTTP e endpoints JSON (/api/*)
│   │   │   ├── GuicheServlet.java
│   │   │   ├── PainelServlet.java
│   │   │   ├── SenhaServlet.java
│   │   │   └── ServicoServlet.java
│   │   ├── database/             # Conexão JDBC e classes DAO (SQL)
│   │   │   ├── ConnectionFactory.java
│   │   │   ├── GuicheDao.java
│   │   │   ├── SenhaDao.java
│   │   │   └── ServicoDao.java
│   │   ├── dto/                  # Objetos de transferência para JSON
│   │   │   ├── PainelDTO.java
│   │   │   └── SenhaDTO.java
│   │   ├── model/                # Entidades do domínio
│   │   │   ├── Guiche.java
│   │   │   ├── Senha.java
│   │   │   └── Servico.java
│   │   └── service/              # Regras de negócio (fila 2:1 e ciclo de vida)
│   │       └── AtendimentoService.java
│   └── webapp/                   # Camada View (Vue.js 3 + CSS3 + AJAX)
│       ├── css/
│       │   └── style.css
│       ├── guiche.html
│       ├── index.html
│       ├── painel.html
│       └── totem.html
└── pom.xml                       # Dependências e configuração do build Maven
```

---

## Como Configurar e Executar

### 1. Configurar o Banco de Dados (PostgreSQL)

Certifique-se de que o serviço do PostgreSQL esteja em execução na porta padrão `5432` e crie o banco `poupatempo`:

```bash
psql -U postgres -c "CREATE DATABASE poupatempo;"
psql -U postgres -d poupatempo -f database/schema.sql
psql -U postgres -d poupatempo -f database/info_teste.sql
```

> **Credenciais padrão (`ConnectionFactory.java`):** URL `jdbc:postgresql://localhost:5432/poupatempo`, usuário `postgres` e senha `postgres`.

### 2. Compilar o Projeto com Maven

Na raiz do repositório, gere o pacote `.war`:

```bash
mvn clean package
```

O arquivo compilado será gerado em `target/poupatempo.war`.

### 3. Implantar no Apache Tomcat 9

Copie o arquivo `target/poupatempo.war` para a pasta `webapps/` da sua instalação do **Apache Tomcat 9** e inicie o servidor.

### 4. Acessar a Aplicação

Abra o navegador em:

* **Menu Principal:** `http://localhost:8080/poupatempo/`
* **Totem de Senhas:** `http://localhost:8080/poupatempo/totem.html`
* **Guichê do Atendente:** `http://localhost:8080/poupatempo/guiche.html`
* **Painel Público (TV):** `http://localhost:8080/poupatempo/painel.html`

---

## Integrantes do Grupo

* **Vinícius Souza Rodrigues** (RA: 833212) — Levantamento de requisitos, modelagem/scripts do banco de dados PostgreSQL e desenvolvimento do back-end Java (Model, DTO, DAO, Service e Servlets).
* **Lívia Thomaz Noritake** — Desenvolvimento do front-end web reativo (Vue.js 3, CSS3 e integração AJAX) e execução dos testes funcionais e de integração.