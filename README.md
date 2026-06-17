# Mini Autorizador — VR Benefícios

API REST para autorização de transações com cartão de benefícios, construída com Java 25 e Spring Boot.

---

## Sumário

- [Tecnologias](#tecnologias)
- [Como executar](#como-executar)
- [Endpoints e exemplos](#endpoints-e-exemplos)
- [Idempotência](#idempotência)
- [Virtual Threads](#virtual-threads)
- [Decisões arquiteturais](#decisões-arquiteturais)
- [Estratégia de concorrência](#estratégia-de-concorrência)
- [Segurança](#segurança)
- [Design patterns](#design-patterns)
- [Suposições](#suposições)
- [Melhorias futuras](#melhorias-futuras)

---

## Tecnologias

- Java 25
- Spring Boot 3.5
- MySQL 5.7
- Flyway (migrations)
- BCrypt com custo 12 + pepper configurável (hash de senhas)
- Bucket4j (rate limiting)
- Spring Retry (retry com backoff exponencial em conflitos de concorrência)
- Testcontainers (testes de integração)
- JUnit 5 + Mockito

---

## Como executar

### Pré-requisitos

- Docker e Docker Compose instalados
- JDK 25
- Maven 3.9+

### 1. Suba o banco de dados

```bash
docker compose up -d
```

### 2. Execute a aplicação

```bash
./mvnw spring-boot:run
```

A aplicação estará disponível em `http://localhost:8080`.

### Variáveis de ambiente

| Variável           | Padrão                                              | Descrição                                   |
|--------------------|-----------------------------------------------------|---------------------------------------------|
| `DB_URL`           | `jdbc:mysql://localhost:3306/miniautorizador?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC` | URL do banco |
| `DB_USERNAME`      | `root`                                              | Usuário do banco                            |
| `DB_PASSWORD`      | *(vazio)*                                           | Senha do banco                              |
| `PORT`             | `8080`                                              | Porta da aplicação                          |
| `DB_POOL_SIZE`     | `10`                                                | Tamanho do pool HikariCP                    |
| `IDEMPOTENCY_TTL`  | `PT24H`                                             | TTL das chaves de idempotência (ISO 8601)   |
| `PASSWORD_PEPPER`  | *(valor padrão inseguro — obrigatório em produção)* | Segredo concatenado à senha antes do BCrypt |

---

## Como rodar os testes

```bash
# Todos os testes (requer Docker para Testcontainers)
./mvnw test
```

---

## Endpoints e exemplos

### Criar cartão

```bash
curl -s -X POST http://localhost:8080/cartoes \
  -H "Content-Type: application/json" \
  -d '{"numeroCartao":"6549873025634501","senha":"1234"}'
```

**Sucesso (201):**
```json
{"numeroCartao":"6549873025634501","senha":"1234"}
```

**Cartão já existe (422):**
```json
{"numeroCartao":"6549873025634501","senha":"1234"}
```

---

### Consultar saldo

```bash
curl -s http://localhost:8080/cartoes/6549873025634501
```

**Sucesso (200):**
```json
{"balance": 500.00}
```

**Cartão inexistente (404):** sem body.

---

### Realizar transação

```bash
curl -s -X POST http://localhost:8080/transacoes \
  -H "Content-Type: application/json" \
  -d '{"numeroCartao":"6549873025634501","senhaCartao":"1234","valor":10.00}'
```

**Aprovada (201):**
```
OK
```

**Negada (422):**
```
CARTAO_INEXISTENTE
SENHA_INVALIDA
SALDO_INSUFICIENTE
```

---

### Consultar histórico de transações

```bash
# Página padrão (20 por página, ordenado por data desc)
curl -s http://localhost:8080/transacoes/6549873025634501

# Com paginação
curl -s "http://localhost:8080/transacoes/6549873025634501?page=0&size=10"
```

**Sucesso (200):**
```json
{
  "content": [
    {
      "id": 1,
      "numeroCartao": "6549873025634501",
      "valor": 10.00,
      "status": "APPROVED",
      "motivoNegacao": null,
      "saldoAntes": 500.00,
      "saldoDepois": 490.00,
      "clienteIp": "192.168.1.10",
      "userAgent": "curl/8.1.2",
      "chaveIdempotencia": "550e8400-e29b-41d4-a716-446655440000",
      "criadoEm": "2025-06-16T14:32:00.123456Z"
    }
  ],
  "totalElements": 1,
  "totalPages": 1,
  "size": 20,
  "number": 0
}
```

**Cartão inexistente (404):** sem body.

---

## Idempotência

Os endpoints `POST /cartoes` e `POST /transacoes` suportam idempotência via header `Idempotency-Key`.

### Como usar

```bash
curl -s -X POST http://localhost:8080/transacoes \
  -H "Content-Type: application/json" \
  -H "Idempotency-Key: 550e8400-e29b-41d4-a716-446655440000" \
  -d '{"numeroCartao":"6549873025634501","senhaCartao":"1234","valor":10.00}'
```

- O header é **opcional**. Sem ele, a requisição é processada normalmente.
- Com o header, a primeira requisição é processada e a resposta é armazenada no banco por **24h** (configurável via `IDEMPOTENCY_TTL`).
- Requisições subsequentes com o mesmo `Idempotency-Key` + mesmo endpoint recebem a resposta original sem reprocessar — inclusive respostas de erro (ex: `SALDO_INSUFICIENTE`).
- A chave é isolada por path: o mesmo UUID pode ser usado em `/cartoes` e `/transacoes` sem conflito.
- Chaves expiradas são limpas automaticamente a cada hora.
- Chaves acima de 255 caracteres ou em branco retornam 400.

### Implementação

| Componente                         | Papel                                                                          |
|------------------------------------|--------------------------------------------------------------------------------|
| `V2__create_idempotency_keys_table.sql` | Tabela com `UNIQUE (idempotency_key, request_path)` e índice em `expires_at` |
| `IdempotencyFilter`                | `OncePerRequestFilter` — intercepta POSTs com o header; usa `ContentCachingResponseWrapper` para capturar a resposta antes de persistir |
| `IdempotencyService`               | Consulta e persiste chaves; usa `REQUIRES_NEW` para isolar a gravação da transação principal; purge agendado a cada hora |
| `IdempotencyKeyRepository`         | Consulta com filtro de `expires_at` e delete em lote de expirados             |

**Por que banco de dados e não memória/Redis?**

- Já temos PostgreSQL; nenhuma dependência extra.
- Sobrevive a restart da aplicação — sem perda de chaves ativas.
- Funciona em multi-instância sem Redis (todas as instâncias enxergam o mesmo banco).
- `expires_at` com índice garante buscas e limpeza eficientes.

---

## Virtual Threads

A aplicação usa **Java Virtual Threads** (Project Loom, GA desde JDK 21, aprimorado no JDK 25) para maximizar a concorrência em operações I/O-bound sem custo de threads de SO.

### O que foi habilitado

#### `spring.threads.virtual.enabled=true` (application.yml)

Esta propriedade do Spring Boot 3.2+ ativa automaticamente:

- **Tomcat** — cada requisição HTTP é despachada para uma virtual thread em vez de uma thread de plataforma. O servidor processa tantas requisições simultâneas quanto houver virtual threads criáveis (ordens de grandeza acima de um pool fixo de 200).
- **`AsyncTaskExecutor` padrão** — tarefas `@Async` passam a usar virtual threads.

#### `VirtualThreadConfig`

| Bean                   | O que faz                                                                                          |
|------------------------|----------------------------------------------------------------------------------------------------|
| `TaskScheduler`        | Substitui o scheduler padrão por `SimpleAsyncTaskScheduler` com virtual threads, cobrindo `@Scheduled` (o property acima não cobre schedulers). |
| `virtualThreadExecutor`| Executor explícito para uso em componentes que precisem criar tarefas paralelas I/O-bound ad-hoc. |

### Onde virtual threads trazem ganho real neste projeto

| Ponto                     | Situação                                                                                                                    |
|---------------------------|-----------------------------------------------------------------------------------------------------------------------------|
| Requisições HTTP          | O maior ganho. Cada request faz I/O de banco (Flyway, JPA). Com VTs, o servidor escala para milhares de conexões simultâneas sem aumentar threads de SO. |
| `IdempotencyFilter`       | Faz duas operações de banco por request (lookup + store). Com VTs, a thread é suspensa no I/O sem bloquear o carrier thread. |
| `IdempotencyService.purgeExpired()` | Roda via `@Scheduled` — agora em VT, não ocupa uma thread de plataforma do pool enquanto aguarda resposta do banco. |
| Consulta de saldo (`GET /cartoes/{n}`) | Leitura simples de banco. Beneficia-se do Tomcat com VTs sem nenhuma mudança de código. |

### Por que BCrypt não foi movido para thread separada

BCrypt com custo 12 é **CPU-bound** por design — é lento intencionalmente para resistir a ataques de força bruta. Virtual threads não aceleram código CPU-bound; apenas melhoram a utilização de threads durante esperas de I/O. Mover BCrypt para um executor separado adicionaria complexidade sem ganho.

Além disso, no **Java 25** (via [JEP 491](https://openjdk.org/jeps/491), entregue no JDK 24), blocos `synchronized` não mais "pinnam" virtual threads ao carrier thread. Isso significa que mesmo que `BCryptPasswordEncoder` use `synchronized` internamente (ex: `SecureRandom`), não há regressão de desempenho.

### Tamanho do pool HikariCP com Virtual Threads

Com virtual threads, a tendência é aumentar o pool de conexões achando que há mais threads — mas o correto é o oposto. As conexões de banco de dados são o recurso escasso, não as threads. O pool continua dimensionado para a capacidade do banco (`DB_POOL_SIZE`, padrão 10). As virtual threads aguardam uma conexão disponível de forma não-bloqueante do ponto de vista do SO.

---

## Decisões arquiteturais

### Arquitetura Hexagonal (Ports & Adapters)

O projeto segue arquitetura hexagonal com separação estrita entre:

- **`domain`** — entidades, value objects e interfaces de repositório (sem dependências de framework)
- **`application`** — casos de uso, comandos, resultados e exceções de negócio
- **`infrastructure`** — adaptadores concretos: persistência JPA, BCrypt, rate limiting, idempotência, configurações
- **`interfaces`** — controllers REST, DTOs e handler global de erros

O domínio é totalmente agnóstico de framework e testável de forma isolada.

### BigDecimal para valores monetários

Todos os valores monetários usam `BigDecimal` para evitar erros de ponto flutuante, com precisão `DECIMAL(19,2)` no banco.

### Value Objects

`CardNumber` e `Money` são value objects imutáveis com validação embutida no construtor — garantem invariantes de domínio sem depender de validações externas.

---

## Estratégia de concorrência

**Optimistic Locking com `@Version`**

A entidade `CardJpaEntity` possui campo `version` mapeado com `@Version`. Ao tentar persistir uma atualização de saldo, o Hibernate verifica que a versão no banco não mudou desde a leitura. Se mudou (outra transação ganhou a corrida), lança `ObjectOptimisticLockingFailureException`, capturada pelo `GlobalExceptionHandler`, que retorna `SALDO_INSUFICIENTE` com status 422.

**Por que Optimistic Locking?**

- Menor contenção em cargas normais (sem locks de banco durante toda a transação).
- O cenário de conflito (dois débitos simultâneos no mesmo cartão) é incomum — penalizar todos com pessimistic lock seria desproporcional.
- Funciona especialmente bem com virtual threads: threads suspensas enquanto aguardam o banco não consomem carrier threads.

**Retry em conflitos de versão**

Ao detectar um `ObjectOptimisticLockingFailureException`, o use case tenta novamente até **3 vezes** com backoff exponencial (50ms → 100ms). Cada tentativa abre uma nova transação e relê o saldo atualizado do banco. Se após todas as tentativas ainda houver conflito, a transação é negada com `SALDO_INSUFICIENTE` e registrada no histórico.

| Tentativa | Delay antes da tentativa |
|-----------|--------------------------|
| 1ª (inicial) | — |
| 2ª | 50 ms |
| 3ª | 100 ms |
| Esgotado | `SALDO_INSUFICIENTE` |

**Fluxo garantido:**
1. Thread A lê cartão com `version=0`, saldo=R$10
2. Thread B lê cartão com `version=0`, saldo=R$10
3. Thread A grava com `version=1` → sucesso
4. Thread B tenta gravar com `version=0` → conflito → **retry** → relê `version=1`, saldo=R$0 → `SALDO_INSUFICIENTE`

---

## Segurança

| Aspecto                         | Implementação                                             |
|---------------------------------|-----------------------------------------------------------|
| Hash de senha                   | BCrypt com custo 12 + pepper via `PASSWORD_PEPPER`        |
| Senha nunca logada              | Logs não incluem campos de senha                          |
| Senha nunca retornada como hash | Resposta retorna a senha original informada (contrato)    |
| Stack trace não exposto         | `server.error.include-stacktrace: never`                  |
| Rate limiting                   | Bucket4j: 20 req/min por IP em `/transacoes`              |
| Validação de entrada            | Bean Validation em todos os DTOs                          |
| Valores monetários              | `BigDecimal` com `@DecimalMin` e `@Digits`                |
| CSRF                            | Desabilitado (API stateless)                              |
| Sessão                          | Stateless (`SessionCreationPolicy.STATELESS`)             |
| Configurações sensíveis         | Via variáveis de ambiente                                 |
| Idempotency-Key                 | Validada: não-nula, não-branca, máximo 255 caracteres     |

---

## Design patterns

| Pattern                  | Onde                                                                    |
|--------------------------|-------------------------------------------------------------------------|
| Repository               | `CardRepository` (porta) + `CardRepositoryAdapter` (adaptador)         |
| Adapter                  | `CardRepositoryAdapter` adapta JPA ao domínio                          |
| Use Case / Interactor    | `CreateCardUseCase`, `GetCardBalanceUseCase`, `AuthorizeTransactionUseCase` |
| Value Object             | `CardNumber`, `Money`                                                  |
| DTO                      | `CreateCardRequest/Response`, `TransactionRequest`                     |
| Global Exception Handler | `GlobalExceptionHandler` com `@RestControllerAdvice`                   |
| Dependency Inversion     | Domínio depende de interfaces; infraestrutura implementa               |
| Strategy                 | `PasswordHasher` / `PasswordVerifier` — desacoplam BCrypt do domínio  |
| Filter Chain             | `IdempotencyFilter`, `RateLimitFilter` — `OncePerRequestFilter`        |

---

## Suposições

1. **Número do cartão** é sempre uma string de exatamente 16 dígitos numéricos.
2. **Senha** tem entre 4 e 8 caracteres (ajustável).
3. A resposta de criação retorna a senha em texto puro conforme o contrato — a senha nunca é persistida em texto puro.
4. Não é necessário autenticar o caller da API (sem JWT/OAuth).
5. Rate limiting é por IP (sem autenticação de usuário para identificação mais granular).
6. Não há endpoint de listagem de cartões.
7. A idempotência replica a resposta exata (status + body), inclusive erros de negócio. Uma requisição que falhou com `SALDO_INSUFICIENTE` e é reenviada com a mesma chave recebe `SALDO_INSUFICIENTE` novamente — o cliente deve gerar uma nova chave se quiser tentar novamente com um saldo diferente.

---

## Melhorias futuras

- **Autenticação** — JWT ou API Key para proteger os endpoints
- **Cache de leitura** — Redis para consulta de saldo com invalidação em escrita
- **Observabilidade** — Micrometer + Prometheus + tracing distribuído (OpenTelemetry)
- **Rate limiting distribuído** — Bucket4j com Redis para ambientes multi-instância
- **Circuit Breaker** — Resilience4j para chamadas externas futuras
- **Testes de carga** — Gatling ou k6 para validar comportamento sob concorrência real e medir o ganho efetivo dos virtual threads
