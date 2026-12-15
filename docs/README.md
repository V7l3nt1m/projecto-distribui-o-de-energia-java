# Sistema de Gestão de Compartilhamento Distribuído de Energia — Execução

Este documento explica como levantar a rede (Kafka, MongoDB, coordinator, central, nós e frontend) e como **criar e arrancar Consumer Nodes** com os scripts `kafka-admin.sh` e o script de arranque de nós.

> O script de arranque de nós é o `./nodeup.sh`. Kafka e MongoDB arrancam com `docker compose up -d`.

---

## 1. Visão geral

| Componente | Porta | Base de dados | Identidade no Kafka |
|---|---|---|---|
| Coordinator | 8080 | MongoDB `coordinator` | utilizador `coordinator` (SASL PLAIN) |
| Reserve Central | 8081 | MongoDB `reserva_central` | utilizador `central` (SASL PLAIN) |
| Consumer Node (N) | 8082, 8083, … | MongoDB `consumer_<NODE_ID>` | utilizador = `NODE_ID` (SASL SCRAM-SHA-256) |
| Frontend Angular | 4200 | — | não usa Kafka |
| Kafka | 9092 | — | corre no contentor Docker `kafka` |

Tópicos:

- `energia.events` (3 partições, 1 réplica): onde nós, coordinator e central **publicam**. Os nós só escrevem aqui.
- `energia.node.<NODE_ID>.commands` (1 partição, 1 réplica): um por nó. Só o coordinator escreve; só o próprio nó lê.

---

## 2. Pré-requisitos

- **Docker**, com um contentor chamado **`kafka`** em execução. O `kafka-admin.sh` usa `docker exec kafka ...` e assume as ferramentas em `/opt/kafka/bin` e o broker em `localhost:9092`.
- O broker tem de estar configurado com:
  - listener `SASL_PLAINTEXT`;
  - mecanismos **PLAIN** (utilizadores `admin`, `coordinator`, `central`) e **SCRAM-SHA-256** (nós);
  - autorizador de ACLs activo.
- **MongoDB** em `localhost:27017` (incluído no `docker-compose.yml`).
- **Java** (a versão definida no `pom.xml`) e **Maven** (`./mvnw`), para compilar e executar.
- **Node.js e Angular CLI**, para o frontend.
- `openssl`, `sudo`, `ss` e `grep -P` na máquina onde corres os scripts.

> A configuração do broker (JAAS, utilizadores PLAIN, autorizador) **não é criada por estes scripts**. Tem de existir antes de correr `kafka-admin.sh base`. As passwords de `coordinator` e `central` configuradas no `application.properties` de cada serviço têm de coincidir com as do broker.

---

## 3. Ordem de arranque

1. Kafka e MongoDB.
2. `./kafka-admin.sh base` (uma única vez).
3. Coordinator (porta 8080).
4. Central (porta 8081).
5. Um ou mais nós (`./nodeup.sh`).
6. Frontend (`ng serve`, porta 4200).
7. Na página **Central** do frontend, criar a central (uma só vez). Sem isto, a central responde com 0 kWh e motivo `central-nao-configurada`.

**Arrancar primeiro o coordinator e a central é importante**: o script dos nós calcula a porta a partir das portas Java já ocupadas (ver secção 5).

---

## 4. `kafka-admin.sh`

Script de administração. Em cada execução, escreve um ficheiro de credenciais de administrador (`/tmp/admin.properties`) dentro do contentor `kafka` e executa o comando pedido.

```
uso: ./kafka-admin.sh base | node <ID> | remove <ID>
```

### 4.1 `base` — executar uma vez

```bash
./kafka-admin.sh base
```

Cria o tópico partilhado e as ACLs do coordinator e da central:

| Principal | Recurso | Operações |
|---|---|---|
| `User:coordinator` | tópico `energia.events` | Read, Write, Describe |
| `User:coordinator` | tópicos com prefixo `energia.node.` | Write, Describe |
| `User:coordinator` | grupo `coordinator` | Read |
| `User:central` | tópico `energia.events` | Read, Write, Describe |
| `User:central` | grupo `reserve-central` | Read |

O tópico `energia.events` é criado com `--if-not-exists`, por isso repetir o comando não dá erro.

### 4.2 `node <ID>` — um por cada nó novo

```bash
./kafka-admin.sh node NODE-007
```

Para o nó indicado, o script:

1. gera uma **password aleatória** (`openssl rand -hex 12`);
2. cria o utilizador **SCRAM-SHA-256** com esse nome;
3. cria o tópico `energia.node.<ID>.commands` (1 partição, 1 réplica);
4. aplica as ACLs abaixo;
5. guarda a password em `credenciais/<ID>.txt`, de onde o `nodeup.sh` a lê.

Se o tópico do nó já existir, sai com o código 10 e não altera nada.

| Principal | Recurso | Operações |
|---|---|---|
| `User:<ID>` | tópico `energia.events` | Write, Describe |
| `User:<ID>` | tópico `energia.node.<ID>.commands` | Read, Describe |
| `User:<ID>` | grupo `consumer-node-<ID>-commands` | Read |

**É aqui que fica garantido que um nó não lê as mensagens de outros:** o nó **não tem ACL de leitura** em `energia.events` nem nos tópicos de comandos de outros nós. Com um autorizador activo, tudo o que não está permitido é negado.

### 4.3 `remove <ID>`

```bash
./kafka-admin.sh remove NODE-007
```

Remove as ACLs, o tópico de comandos, a credencial SCRAM e o ficheiro `credenciais/<ID>.txt`.

---

## 5. Script de arranque de nós (`nodeup.sh`)

Cria o nó no Kafka e arranca o JAR do Consumer Node, tudo num só comando.

```
Uso: ./nodeup.sh [--node-id ID] [--nome "Nome do nó"] [--porta N] [--password SENHA]
```

| Parâmetro | Obrigatório | Descrição | Se omitido |
|---|---|---|---|
| `--node-id ID` | não | Identificador do nó, ex.: `NODE-007`. Aceita letras, números, `.`, `_` e `-`. | Gerado a partir da porta: `NODE-001`, `NODE-002`, … |
| `--nome TEXTO` | não | Nome legível, ex.: `"Escola"`, `"Casa do João"`. | Usa o `node-id` |
| `--porta N` | não | Porta HTTP do nó (1–65535). Aborta se já estiver ocupada. | Última porta Java em uso + 1 |
| `--password S` | não | Password de um nó existente. Ignorada em nó novo. | Lê `credenciais/<ID>.txt`; se falhar, pede |
| `-h`, `--help` | não | Mostra a ajuda. | — |

Todos aceitam também a forma `--nome=Escola`.

### Exemplos

```bash
./nodeup.sh                                   # porta e ID automáticos
./nodeup.sh --nome "Escola"                   # só o nome
./nodeup.sh --porta 8090                      # porta fixa
./nodeup.sh --node-id NODE-010 --nome "Centro de Saúde" --porta 8095
```

### O que o script faz, por ordem

1. Lê e valida os parâmetros.
2. Define a **porta**: a indicada em `--porta` (e verifica se está livre) ou a **maior porta Java em uso + 1**.
3. Define o **node-id**: o indicado ou `NODE-<porta − 8080 − 1>` com 3 dígitos.
4. Define o **nome**: o indicado ou igual ao node-id.
5. Chama `./kafka-admin.sh node <ID>` (utilizador, tópico e ACLs).
6. Obtém a password: ficheiro (nó novo); ou `--password`, ficheiro ou pergunta (nó existente), validando no Kafka.
7. Arranca o JAR `consumernode/target/consumernode-0.0.1-SNAPSHOT.jar` com as variáveis de ambiente abaixo.

### Variáveis de ambiente passadas ao Consumer Node

| Variável | Valor | Uso |
|---|---|---|
| `NODE_ID` | node-id | Identidade do nó: tópico, grupos Kafka, base MongoDB, chave das mensagens |
| `NOME_NODE` | nome legível | Etiqueta mostrada no frontend; gravada na base de dados do nó |
| `SERVER_PORT` | porta | Porta HTTP; é anunciada ao coordinator nos heartbeats |
| `KAFKA_USER` | node-id | Utilizador SASL |
| `KAFKA_PASSWORD` | password gerada | Password SCRAM |

> **Antes de arrancar, compila o JAR:** `cd consumernode && ./mvnw clean package -DskipTests`.

### Como a porta e o ID automáticos funcionam

O script lista os processos Java com portas abertas (`sudo ss -nlpt | grep java`) e soma 1 à maior.

Com o coordinator (8080) e a central (8081) a correr:

| Nó lançado | Porta | Node ID |
|---|---|---|
| 1.º | 8082 | `NODE-001` |
| 2.º | 8083 | `NODE-002` |
| 3.º | 8084 | `NODE-003` |

Se **nenhum processo Java** estiver a correr, a porta será 8081 e o ID `NODE-000`. Por isso arranca primeiro o coordinator e a central, ou passa `--node-id` e `--porta` explicitamente.

---

## 6. Adicionar e remover nós

**Adicionar:** basta voltar a correr o script de arranque. Não é preciso alterar código nem reiniciar mais nada. O coordinator descobre o nó pelos eventos Kafka (`ENERGY_NODE_ONLINE` e heartbeats) e o frontend lista-o através do coordinator.

**Remover:**

1. Pára o processo Java do nó (Ctrl+C). Passados ~15 s sem heartbeat, o coordinator marca-o como indisponível e redistribui a energia.
2. Opcional: `./kafka-admin.sh remove <ID>` para remover o nó no Kafka.

---

## 7. Verificar o isolamento entre nós

Para provar que um nó **não consegue ler** o tópico de outro, cria um ficheiro de cliente com as credenciais do `NODE-001` e tenta ler o tópico do `NODE-002`:

```bash
docker exec kafka bash -c 'cat > /tmp/node001.properties <<EOF
security.protocol=SASL_PLAINTEXT
sasl.mechanism=SCRAM-SHA-256
sasl.jaas.config=org.apache.kafka.common.security.scram.ScramLoginModule required username="NODE-001" password="<password do NODE-001>";
EOF'

# Deve FALHAR com TopicAuthorizationException
docker exec kafka /opt/kafka/bin/kafka-console-consumer.sh \
  --bootstrap-server localhost:9092 --consumer.config /tmp/node001.properties \
  --topic energia.node.NODE-002.commands --from-beginning --timeout-ms 5000

# Também deve FALHAR: o nó não lê o tópico partilhado
docker exec kafka /opt/kafka/bin/kafka-console-consumer.sh \
  --bootstrap-server localhost:9092 --consumer.config /tmp/node001.properties \
  --topic energia.events --from-beginning --timeout-ms 5000
```

Para ver as ACLs de um nó:

```bash
docker exec kafka /opt/kafka/bin/kafka-acls.sh --bootstrap-server localhost:9092 \
  --command-config /tmp/admin.properties --list --principal User:NODE-001
```

---

## 8. Problemas comuns

| Sintoma | Causa provável | Solução |
|---|---|---|
| `ERRO: a porta N já está em uso` | `--porta` aponta para uma porta ocupada | Escolher outra ou omitir `--porta` |
| `ERRO: kafka-admin.sh falhou` | Contentor `kafka` parado ou broker mal configurado | Ver a saída e testar `docker exec kafka ...` |
| Nó criado como `NODE-000` | Nenhum processo Java a correr quando o script calculou a porta | Arrancar coordinator e central primeiro, ou passar `--node-id` e `--porta` |
| Nó não autentica / `SaslAuthenticationException` | Password errada, ou o nó foi recriado (por exemplo, o ficheiro em `credenciais/` é antigo) | Reiniciar o nó com a password nova; para repor, usar `remove <ID>` e voltar a criar |
| Nó arranca mas não recebe comandos | O tópico ou as ACLs do nó não existem | Correr `./kafka-admin.sh remove <ID>` e voltar a arrancar com `nodeup.sh` |
| Coordinator ou central não ligam ao Kafka | Utilizadores `coordinator`/`central` inexistentes no broker, ou passwords diferentes das do `application.properties` | Alinhar a configuração do broker com os serviços |
| Nome do nó aparece como o node-id no menu | `NOME_NODE` não foi passado ou o serviço não foi recompilado | Passar `--nome` e reiniciar o nó |
| `sudo` pede password | O script usa `sudo ss` | Executar com um utilizador com `sudo`, ou ajustar o script para `ss -nlpt` se o seu utilizador ver os processos Java |

---

## 9. Notas de segurança

Esta configuração é adequada a **desenvolvimento e demonstração**, não a produção:

- A password do `admin` (`admin-secret`) está escrita em claro no `kafka-admin.sh` e é gravada em `/tmp/admin.properties` dentro do contentor.
- As passwords de `coordinator` e `central` estão no `application.properties` de cada serviço.
- As passwords dos nós ficam em claro em `credenciais/` (não colocar no Git).
- A comunicação usa `SASL_PLAINTEXT` (sem TLS). Em produção, usa `SASL_SSL` e um gestor de segredos.
- As ACLs controlam **quem pode escrever num tópico**, não **o que escreve**: o `sourceNodeId` das mensagens é declarado pelo emissor.

---

## 10. Testes

Em cada serviço: `./mvnw test`. Arquitectura e contratos: `docs/ARQUITECTURA.md`.
