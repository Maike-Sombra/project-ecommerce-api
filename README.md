
# 🛒 E-Commerce API

[![Java CI with Maven](https://github.com/Maike-Sombra/project-ecommerce-api/actions/workflows/ci.yml/badge.svg)](https://github.com/Maike-Sombra/project-ecommerce-api/actions/workflows/ci.yml)
![Java](https://img.shields.io/badge/Java-21-555555?style=flat&logo=openjdk&logoColor=white&labelColor=ED8B00)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.3.1-555555?style=flat&logo=springboot&logoColor=white&labelColor=6DB33F)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-555555?style=flat&logo=postgresql&logoColor=white&labelColor=4169E1)
![Docker](https://img.shields.io/badge/Docker-Compose-555555?style=flat&logo=docker&logoColor=white&labelColor=2496ED)

API RESTful de alta performance para gerenciamento de e-commerce, construída com **Java 21** e **Spring Boot**. O projeto aplica práticas modernas de engenharia de software, incluindo segurança *stateless* com JWT, controle de acesso granular (RBAC e prevenção contra IDOR), tratamento padronizado de erros seguindo a **RFC 7807 (Problem Details)**, suíte completa de testes automatizados e orquestração via Docker.

---

## ✨ Principais Funcionalidades e Arquitetura

- **Segurança Stateless e RBAC:** Autenticação via tokens **JWT** (Auth0) e criptografia de senhas com **BCrypt**. Segregação de permissões entre perfis `ADMIN` e `CLIENT`.
- **Autorização Granular (Anti-IDOR):** Camada centralizada (`AuthService`) que valida a posse dos recursos. Clientes autenticados acessam exclusivamente o próprio perfil (`/users/me`) e histórico de pedidos, enquanto administradores possuem visão irrestrita.
- **Fluxo de Vendas Blindado:**
  - Cálculo de preços e subtotais executado integralmente no servidor durante o checkout (`POST /orders`), impedindo adulteração de valores pelo cliente.
  - Máquina de estados rigorosa para pagamentos (`WAITING_PAYMENT` $\rightarrow$ `PAID`), bloqueando cobranças duplicadas.
- **Tratamento Global de Erros (RFC 7807):** Respostas de erro padronizadas com `ProblemDetail` (`application/problem+json`) para falhas de validação (`422`), conflitos de integridade referencial (`409`), acesso negado (`403`), autenticação (`401`), estado inválido (`400`) e recursos não encontrados (`404`).
- **Paginação e Ordenação Dinâmica:** Suporte nativo a `Pageable` com critérios de desempate configurados e documentação interativa via `@ParameterObject`.
- **CI/CD & Containerização:** Build *multi-stage* otimizado com usuário sem privilégios de `root`, *healthcheck* de banco de dados e pipeline de testes automatizados no GitHub Actions.

---

## 🛠️ Tecnologias Utilizadas

- **Linguagem & Framework:** Java 21 (Records, Text Blocks, Pattern Matching), Spring Boot 3.3.1
- **Persistência:** Spring Data JPA, Hibernate ORM 7, PostgreSQL 16 (Produção/Dev), H2 Database (Testes)
- **Segurança:** Spring Security, Auth0 `java-jwt`, `BCryptPasswordEncoder`
- **Documentação:** SpringDoc OpenAPI 3 (Swagger UI)
- **Qualidade & Testes:** JUnit 5, Mockito, MockMvc (`@WebMvcTest`)
- **Infraestrutura:** Docker, Docker Compose, GitHub Actions

---

## 📂 Estrutura do Projeto

```text
src/main/java/com/umbrastack/ecommerce
├── config          # Segurança (JWT, RBAC, CORS), OpenAPI e carga inicial (TestConfig)
├── controllers     # Endpoints REST e @ControllerAdvice (ResourceExceptionHandler)
├── domain          # Entidades JPA, chaves compostas e enums (OrderStatus, UserRole)
├── dto             # Contratos de entrada/saída imutáveis com Java Records e Bean Validation
├── repositories    # Interfaces Spring Data JPA
└── services        # Regras de negócio, AuthService (anti-IDOR) e exceções de domínio

```

---

## 🚀 Como Executar o Projeto

### Pré-requisitos

* Docker e Docker Compose instalados.

### 1. Clonar o repositório

```bash
git clone [https://github.com/Maike-Sombra/project-ecommerce-api.git](https://github.com/Maike-Sombra/project-ecommerce-api.git)
cd project-ecommerce-api
```

### 2. Configurar as variáveis de ambiente

Crie um arquivo `.env` na raiz do projeto baseado no exemplo abaixo:

```env
DB_NAME=ecommerce
DB_USER=postgres
DB_PASSWORD=postgres
JWT_SECRET=sua-chave-secreta-super-segura-aqui
CORS_ORIGINS=http://localhost:5173,http://localhost:3000
```

### 3. Subir os contêineres (API + PostgreSQL)

```bash
docker compose up -d --build
```

A aplicação aguardará o *healthcheck* do PostgreSQL e estará disponível em: **`http://localhost:8080`**

---

## 📖 Documentação Interativa e Credenciais de Teste

Com a aplicação em execução no perfil `dev`, acesse o **Swagger UI** para testar os endpoints:
👉 **`http://localhost:8080/swagger-ui.html`**

O banco de dados é populado automaticamente na inicialização (`TestConfig`) com os seguintes usuários para demonstração:

| Perfil | E-mail | Senha | Permissões |
| --- | --- | --- | --- |
| **ADMIN** | `admin@umbrastack.com` | `123456` | Acesso total ao catálogo, usuários e todos os pedidos |
| **CLIENT** | `maria@gmail.com` | `123456` | Vitrine pública, próprio perfil e próprios pedidos |
| **CLIENT** | `alex@gmail.com` | `123456` | Vitrine pública, próprio perfil e próprios pedidos |

> **Dica:** Utilize o endpoint `POST /auth/login` para gerar seu token JWT, clique no botão **Authorize** no topo do Swagger e cole o token para liberar as rotas protegidas.

---

## 🗺️ Visão Geral dos Endpoints

| Método | Rota | Acesso | Descrição |
| --- | --- | --- | --- |
| `POST` | `/auth/login` | Público | Autentica credenciais e retorna o Token JWT |
| `POST` | `/users` | Público | Cadastro de novo cliente |
| `GET` | `/users/me` | Autenticado | Retorna os dados do usuário logado |
| `GET / PUT` | `/users/{id}` | Próprio / ADMIN | Consulta ou atualiza perfil por ID (protegido contra IDOR) |
| `GET / DELETE` | `/users` · `/users/{id}` | ADMIN | Listagem paginada e remoção de usuários |
| `GET` | `/products` | Público | Lista produtos paginados e ordenados |
| `POST / PUT / DELETE` | `/products` | ADMIN | Gerenciamento completo do catálogo |
| `GET / POST / PUT / DELETE` | `/categories` | Público (GET) / ADMIN | Gerenciamento de categorias |
| `GET` | `/orders` | Autenticado | Lista pedidos (filtrados para `CLIENT`, todos para `ADMIN`) |
| `GET` | `/orders/{id}` | Próprio / ADMIN | Detalhes de um pedido específico (protegido contra IDOR) |
| `POST` | `/orders` | Autenticado | Realiza o checkout vinculando ao usuário do token |
| `PUT` | `/orders/{id}/pay` | Próprio / ADMIN | Registra o pagamento e atualiza o status para `PAID` |

### Exemplo de Resposta de Erro (RFC 7807)

```json
{
  "type": "[https://umbrastack.com/errors/validation-failed](https://umbrastack.com/errors/validation-failed)",
  "title": "Validation Error",
  "status": 422,
  "detail": "A Validação de um ou mais campos falhou.",
  "timestamp": "2026-11-21T15:10:00Z",
  "path": "/products",
  "errors": {
    "price": "O preço deve ser positivo"
  }
}

```

---

## 🧪 Testes Automatizados

O projeto conta com **31 testes automatizados** divididos entre testes unitários isolados (camada de negócio) e testes de integração web (contratos HTTP e validação RFC 7807). Para executá-los localmente sem Docker:

```bash
./mvnw test
```

---

## 👨‍💻 Autor

Desenvolvido por **Maike Sombra**

[![GitHub](https://img.shields.io/badge/GitHub-Maike--Sombra-181717?style=for-the-badge&logo=github&logoColor=white)](https://github.com/Maike-Sombra)


