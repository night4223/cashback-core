# Cashback Core — API demonstrativa

API REST de cashback fictício, construída para portfólio com Java, Spring Boot, PostgreSQL, RabbitMQ, Docker e JUnit. O projeto simula um pequeno núcleo transacional: clientes possuem carteiras demonstrativas, pedidos geram créditos de cashback e eventos são publicados por uma outbox para uma fila RabbitMQ.

> **Aviso:** todos os saldos, pedidos e valores em R$ são dados de demonstração. Não existe dinheiro real, pagamento, saque, transferência, conta bancária ou valor resgatável. Não use este projeto para movimentar recursos reais.

## O que o projeto faz

- Cadastra clientes e cria automaticamente uma carteira fictícia.
- Registra pedidos com percentual de cashback configurável (padrão: 5%).
- Consulta saldo e histórico dos últimos 100 créditos.
- Usa `BigDecimal` e `NUMERIC(19,2)` para evitar erros de ponto flutuante.
- Usa transação de banco e bloqueio pessimista da carteira durante o crédito.
- Aceita chave de idempotência por cliente para impedir créditos duplicados em reenvios.
- Persiste eventos na tabela outbox na mesma transação do pedido; um publicador envia os eventos pendentes ao RabbitMQ.
- Executa bots concorrentes para popular o ambiente de demonstração com clientes e pedidos fictícios.
- Expõe health check do Actuator e possui testes JUnit para valores negativos, zero, escala decimal, cálculo e idempotência.

## Stack

- Java 21
- Spring Boot 4.2.0
- Spring MVC, Spring Data JPA, Bean Validation e Spring AMQP/RabbitMQ
- PostgreSQL 17
- Flyway
- RabbitMQ 4.4
- Maven
- JUnit 5 e Mockito
- Docker Compose

## Requisitos

Para rodar localmente sem Docker: JDK 21+ e Maven 3.9+.
Para o caminho recomendado: Docker Desktop ou Docker Engine com o plugin `docker compose`.

## Como rodar tudo com um comando

1. Clone o repositório:

   ```bash
   git clone https://github.com/SEU-USUARIO/cashback-core.git
   cd cashback-core
   ```

2. Crie o arquivo de ambiente:

   ```bash
   cp .env.example .env
   ```

   No Windows PowerShell, use `Copy-Item .env.example .env`.

3. Suba API, PostgreSQL e RabbitMQ:

   ```bash
   docker compose up --build -d
   ```

   A primeira inicialização baixa as imagens e compila o projeto. A API fica em `http://localhost:8080`, PostgreSQL em `localhost:5432` e o painel de administração do RabbitMQ em `http://localhost:15672`.

   Credenciais locais padrão do RabbitMQ: usuário e senha definidos no `.env` (o exemplo usa `cashback` e `change-this-rabbit-password`). Troque os valores antes de compartilhar o ambiente com outras pessoas.

4. Verifique a API:

   ```bash
   curl http://localhost:8080/actuator/health
   ```

Para acompanhar os logs: `docker compose logs -f api`. Para parar: `docker compose down`. Para apagar também os dados locais do banco e da fila: `docker compose down -v` (isso remove os volumes de demonstração).

## Executar os testes

Com Docker:

```bash
docker compose --profile test run --rm test
```

Com Maven instalado:

```bash
mvn test
```

Os testes unitários não dependem de PostgreSQL nem RabbitMQ. Eles verificam regras de negócio, incluindo valor negativo, zero, mais de duas casas decimais, cálculo de cashback e reuso de chave de idempotência.

## Exemplo de uso da API

### 1. Criar cliente

```bash
curl -X POST http://localhost:8080/api/v1/customers \
  -H "Content-Type: application/json" \
  -d '{"fullName":"Cliente Demonstração","email":"cliente@example.local"}'
```

A resposta contém `customerId`. Copie esse UUID para os próximos exemplos.

### 2. Criar pedido

```bash
curl -X POST http://localhost:8080/api/v1/orders \
  -H "Content-Type: application/json" \
  -d '{
    "customerId":"COLE-O-UUID-AQUI",
    "amount":100.00,
    "idempotencyKey":"pedido-demo-0001"
  }'
```

Com a taxa padrão de 5%, um pedido fictício de R$ 100,00 gera R$ 5,00 de cashback demonstrativo. Repetir a mesma requisição com a mesma chave e o mesmo valor retorna o pedido anterior sem creditar novamente. Usar a mesma chave com valor diferente resulta em conflito HTTP 409.

### 3. Consultar saldo

```bash
curl http://localhost:8080/api/v1/customers/COLE-O-UUID-AQUI/cashback
```

### 4. Consultar histórico

```bash
curl http://localhost:8080/api/v1/customers/COLE-O-UUID-AQUI/cashback/transactions
```

### 5. Rodar os bots de demonstração

O endpoint de simulação é protegido pelo cabeçalho `X-Simulator-Token`. O valor vem de `SIMULATOR_TOKEN` no `.env`.

```bash
curl -X POST http://localhost:8080/api/v1/demo/simulations \
  -H "Content-Type: application/json" \
  -H "X-Simulator-Token: local-demo-token-change-me" \
  -d '{
    "bots":10,
    "ordersPerBot":5,
    "minOrderAmount":10.00,
    "maxOrderAmount":250.00
  }'
```

Limites locais: até 50 bots por execução e até 20 pedidos por bot. Cada bot cria um cliente isolado e pedidos fictícios concorrentes. Ajuste esses limites somente para testes controlados.

## Endpoints

| Método | Endpoint | Descrição |
|---|---|---|
| `POST` | `/api/v1/customers` | Cadastra cliente e carteira fictícia |
| `GET` | `/api/v1/customers/{id}` | Consulta cliente |
| `POST` | `/api/v1/orders` | Cria pedido e credita cashback demonstrativo |
| `GET` | `/api/v1/customers/{id}/cashback` | Consulta saldo |
| `GET` | `/api/v1/customers/{id}/cashback/transactions` | Lista créditos recentes |
| `POST` | `/api/v1/demo/simulations` | Executa bots (requer token) |
| `GET` | `/actuator/health` | Health check |

## Mensageria e confiabilidade

O pedido, a atualização da carteira, o lançamento no livro-razão e o evento outbox são gravados na mesma transação PostgreSQL. Um processo agendado lê eventos pendentes e os publica no exchange `cashback.events`, routing key `cashback.earned`, fila `cashback.notifications`. O consumidor desta demonstração registra a mensagem no log da aplicação. O padrão outbox reduz o risco de perder o evento entre o commit do pedido e o envio da mensagem; em sistemas distribuídos reais, consumidores ainda devem ser idempotentes, pois a entrega pode ocorrer mais de uma vez.

## Variáveis de ambiente principais

| Variável | Padrão | Uso |
|---|---|---|
| `CASHBACK_RATE` | `5.00` | Percentual de cashback |
| `SIMULATOR_TOKEN` | `local-demo-token-change-me` | Protege o endpoint de bots |
| `DB_URL` | URL do serviço Postgres | Conexão JDBC |
| `DB_USERNAME` / `DB_PASSWORD` | valores do compose | Credenciais do Postgres |
| `RABBITMQ_USER` / `RABBITMQ_PASSWORD` | valores do compose | Credenciais RabbitMQ |

## Estrutura

```text
src/main/java/dev/portfolio/cashback/
├── config/       # RabbitMQ e executor limitado dos bots
├── controller/   # Endpoints REST
├── domain/       # Entidades e regras da carteira
├── dto/          # Contratos HTTP
├── exception/    # Tratamento padronizado de erros
├── repository/   # Repositórios Spring Data
└── service/      # Casos de uso e outbox

src/main/resources/db/migration/  # Schema versionado pelo Flyway
src/test/java/                    # Testes JUnit
```

## Segurança e limites conhecidos

Este repositório é um projeto educacional/de portfólio, não um banco e não está pronto para produção financeira. Ele não inclui autenticação de clientes, autorização por papel, KYC/AML, antifraude, conciliação, política de resgate, controles regulatórios, gestão de segredos profissional, observabilidade distribuída, recuperação formal de desastre ou testes de carga de produção. O token do simulador protege somente a rota de demonstração; ele não substitui autenticação da API. Não exponha o serviço à internet com as credenciais de exemplo.

Para evoluir em um ambiente profissional real, seria necessário definir requisitos legais e de negócio, threat modeling, autenticação/autorização robusta, gestão de segredos, auditoria imutável, reconciliação, testes de integração com infraestrutura real, métricas/alertas e revisão de segurança independente.

## Licença

MIT. Consulte `LICENSE`.
