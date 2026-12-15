# Guia de comandos: Compartilhamento Distribuído de Energia (SDP II)

Referência rápida para execução, diagnóstico e defesa. Todos os nomes (tópicos, grupos, bases Mongo, endpoints) vêm do código do projecto.

**Arquitectura em resumo**

| Componente | Porta | Base MongoDB | Identidade no Kafka |
|---|---|---|---|
| Coordinator | 8080 | `coordinator` | `coordinator` (SASL PLAIN) |
| Reserve Central | 8081 | `reserva_central` | `central` (SASL PLAIN) |
| Consumer Node N | 8082, 8083, ... | `consumer_<NODE_ID>` | `<NODE_ID>` (SASL SCRAM-SHA-256) |
| Frontend Angular | 4200 | n/a | n/a |
| Kafka | 9092 | n/a | contentor `kafka` |
| MongoDB | 27017 | n/a | contentor `mongo` |

**Tópicos**

- `energia.events`: 3 partições. Nós, coordinator e central escrevem; coordinator e central leem.
- `energia.node.<ID>.commands`: 1 partição por nó. Só o coordinator escreve; só o próprio nó lê.

---

## 0. Preparação do terminal (fazer primeiro)

```bash
cd aux

# Atalhos (valem apenas nesta sessão de terminal)
K="docker exec kafka /opt/kafka/bin"
BS="--bootstrap-server localhost:9092"
CC="--command-config /tmp/admin.properties"

# Ficheiro de credenciais admin dentro do contentor
# (o kafka-admin.sh também o cria sempre que corre)
docker exec kafka bash -c 'cat > /tmp/admin.properties <<EOF
security.protocol=SASL_PLAINTEXT
sasl.mechanism=PLAIN
sasl.jaas.config=org.apache.kafka.common.security.plain.PlainLoginModule required username="admin" password="admin-secret";
EOF'
```

---

## 1. Arranque e build

### 1.1 Ordem de arranque

1. Kafka e MongoDB
2. `./kafka-admin.sh base` (uma única vez)
3. Coordinator (8080)
4. Reserve Central (8081)
5. Consumer Nodes (`./nodeup.sh`)
6. Frontend (4200)
7. Na página **Central** do frontend, criar a central (uma só vez). Sem isto responde `central-nao-configurada`.

### 1.2 Infraestrutura

```bash
docker compose up -d                 # Kafka + MongoDB
docker ps                            # confirmar contentores "kafka" e "mongo"
docker compose logs -f kafka         # logs do broker
docker compose logs -f mongo
./kafka-admin.sh base                # tópico energia.events + ACLs do coordinator e da central
```

### 1.3 Serviços Spring Boot

```bash
cd coordinator     && ./mvnw spring-boot:run        # :8080
cd reservecentral  && ./mvnw spring-boot:run        # :8081

# Compilar o JAR dos nós (obrigatório antes do nodeup.sh)
cd consumernode && ./mvnw clean package -DskipTests
```

### 1.4 Consumer Nodes

```bash
./nodeup.sh --node-id NODE-001 --nome "Casa A"  --porta 8082
./nodeup.sh --node-id NODE-002 --nome "Escola"  --porta 8083
./nodeup.sh                                    # ID e porta automáticos
./nodeup.sh --nome "Centro de Saúde"           # só o nome
./nodeup.sh --help

# Nó já existente: password por parâmetro (senão lê credenciais/<ID>.txt, senão pergunta)
./nodeup.sh --node-id NODE-001 --password <senha>
```

Variáveis que o `nodeup.sh` passa ao JAR: `NODE_ID`, `NOME_NODE`, `SERVER_PORT`, `KAFKA_USER`, `KAFKA_PASSWORD`.
Variáveis opcionais dos serviços: `INTERVALO_HORAS` (todos) e `JANELA_SEGUNDOS` (central).

Se não houver nenhum processo Java a correr, o `nodeup.sh` calcula a porta 8081 e o ID `NODE-000`. Arranca primeiro o coordinator e a central, ou passa `--node-id` e `--porta`.

### 1.5 Frontend

```bash
cd frontend
npm install
ng serve                              # http://localhost:4200
```

### 1.6 Reset do ambiente (cuidado: apaga dados)

```bash
docker compose down                   # pára, mantém volumes
docker compose down -v                # pára e APAGA volumes (Kafka e Mongo)
rm -rf credenciais/                   # passwords dos nós (ficam inválidas após down -v)
```

---

## 2. Tópicos Kafka

```bash
$K/kafka-topics.sh $BS $CC --list
$K/kafka-topics.sh $BS $CC --describe                                    # todos
$K/kafka-topics.sh $BS $CC --describe --topic energia.events
$K/kafka-topics.sh $BS $CC --describe --topic energia.node.NODE-001.commands

# Criar / apagar / aumentar partições (só aumenta, nunca diminui)
$K/kafka-topics.sh $BS $CC --create --topic teste --partitions 3 --replication-factor 1
$K/kafka-topics.sh $BS $CC --delete --topic teste
$K/kafka-topics.sh $BS $CC --alter --topic energia.events --partitions 6

# Configuração / retenção de um tópico
$K/kafka-configs.sh $BS $CC --entity-type topics --entity-name energia.events --describe
$K/kafka-configs.sh $BS $CC --entity-type topics --entity-name energia.events \
  --alter --add-config retention.ms=3600000
```

---

## 3. Ler mensagens de um tópico

Usa sempre o utilizador `admin` para espiar.

```bash
# Tudo desde o início, com chave, partição, offset e timestamp
$K/kafka-console-consumer.sh $BS --consumer.config /tmp/admin.properties \
  --topic energia.events --from-beginning --timeout-ms 5000 \
  --property print.key=true --property print.partition=true \
  --property print.offset=true --property print.timestamp=true \
  --property key.separator=" | "

# Em tempo real (Ctrl+C para sair). Deixar aberto durante a demonstração
$K/kafka-console-consumer.sh $BS --consumer.config /tmp/admin.properties \
  --topic energia.events --property print.key=true --property print.partition=true

# Só uma partição, a partir de um offset, N mensagens
$K/kafka-console-consumer.sh $BS --consumer.config /tmp/admin.properties \
  --topic energia.events --partition 0 --offset 10 --max-messages 5

# Filtrar por tipo de evento (grep no host)
$K/kafka-console-consumer.sh $BS --consumer.config /tmp/admin.properties \
  --topic energia.events --from-beginning --timeout-ms 5000 | grep ENERGY_DEFICIT_DETECTED

# Filtrar vários tipos
... | grep -E 'REQUEST_CREATED|OFFER_CREATED|ALLOCATION_'

# Contar mensagens por tipo
$K/kafka-console-consumer.sh $BS --consumer.config /tmp/admin.properties \
  --topic energia.events --from-beginning --timeout-ms 5000 \
  | grep -o 'ENERGY_[A-Z_]*' | sort | uniq -c

# Comandos enviados pelo coordinator a um nó
$K/kafka-console-consumer.sh $BS --consumer.config /tmp/admin.properties \
  --topic energia.node.NODE-001.commands --from-beginning --timeout-ms 5000 \
  --property print.key=true --property print.timestamp=true

# Offsets finais por partição (quantas mensagens existem)
$K/kafka-get-offsets.sh $BS --command-config /tmp/admin.properties --topic energia.events
```

Tipos de evento no código: `ENERGY_NODE_ONLINE`, `ENERGY_NODE_HEARTBEAT`, `ENERGY_NODE_UNAVAILABLE`, `ENERGY_SURPLUS_DETECTED`, `ENERGY_DEFICIT_DETECTED`, `ENERGY_EQUILIBRIUM`, `ENERGY_PRODUCTION_UPDATED`, `ENERGY_CONSUMPTION_UPDATED`, `ENERGY_STORAGE_UPDATED`, `ENERGY_REQUEST_CREATED`, `ENERGY_OFFER_CREATED`, `ENERGY_ALLOCATION_PROPOSED`, `ENERGY_ALLOCATION_CONFIRMED`, `ENERGY_STORAGE_CHARGE`, `ENERGY_STORAGE_DISCHARGE`, `ENERGY_STATE_REQUEST`.

---

## 4. Consumer groups (concorrência, lag, reprocessamento)

```bash
$K/kafka-consumer-groups.sh $BS $CC --list
$K/kafka-consumer-groups.sh $BS $CC --describe --group coordinator        # lag por partição
$K/kafka-consumer-groups.sh $BS $CC --describe --group reserve-central
$K/kafka-consumer-groups.sh $BS $CC --describe --all-groups
$K/kafka-consumer-groups.sh $BS $CC --describe --group coordinator --members --verbose

# Reprocessar tudo (demonstra idempotência). PARAR o coordinator antes!
$K/kafka-consumer-groups.sh $BS $CC --group coordinator --topic energia.events \
  --reset-offsets --to-earliest --dry-run        # trocar por --execute para aplicar

# Outras formas de reposicionar
#   --to-latest | --to-offset <n> | --shift-by -10 | --to-datetime 2026-12-15T10:00:00.000
```

Nota: o `application.properties` do nó define `group-id=consumer-node-<ID>`, mas a ACL e o script usam `consumer-node-<ID>-commands`. Confirma com `--list` qual é o nome real e que está coberto pela ACL.

---

## 5. Utilizadores, ACLs e isolamento entre nós

```bash
# ACLs
$K/kafka-acls.sh $BS $CC --list
$K/kafka-acls.sh $BS $CC --list --principal User:NODE-001
$K/kafka-acls.sh $BS $CC --list --principal User:coordinator
$K/kafka-acls.sh $BS $CC --list --topic energia.events

# Utilizadores SCRAM
$K/kafka-configs.sh $BS $CC --entity-type users --describe
$K/kafka-configs.sh $BS $CC --entity-type users --entity-name NODE-001 --describe

# Gestão de nós
./kafka-admin.sh node NODE-007          # cria utilizador + tópico + ACLs (password em credenciais/NODE-007.txt)
./kafka-admin.sh remove NODE-007        # remove ACLs, tópico, credencial SCRAM e ficheiro
```

### Provar o isolamento (deve FALHAR com TopicAuthorizationException)

```bash
# Ficheiro de cliente do NODE-001
docker exec kafka bash -c 'cat > /tmp/node001.properties <<EOF
security.protocol=SASL_PLAINTEXT
sasl.mechanism=SCRAM-SHA-256
sasl.jaas.config=org.apache.kafka.common.security.scram.ScramLoginModule required username="NODE-001" password="'$(cat credenciais/NODE-001.txt)'";
EOF'

# Ler o tópico de OUTRO nó: NEGADO
$K/kafka-console-consumer.sh $BS --consumer.config /tmp/node001.properties \
  --topic energia.node.NODE-002.commands --from-beginning --timeout-ms 5000

# Ler o tópico partilhado: NEGADO
$K/kafka-console-consumer.sh $BS --consumer.config /tmp/node001.properties \
  --topic energia.events --from-beginning --timeout-ms 5000

# Listar tópicos como NODE-001: só vê o seu
$K/kafka-topics.sh $BS --command-config /tmp/node001.properties --list

# Apagar o ficheiro temporário
docker exec kafka rm -f /tmp/node001.properties
```

---

## 6. Produzir mensagens à mão (duplicados, atrasados, fora de ordem, lixo)

Envelope: `eventId`, `correlationId`, `tipo`, `sourceNodeId`, `timestamp`, `dados`, `versao`, `incarnationId`.

Regras de processamento do projecto:

- Duplicados: por `eventId` (comandos também por `allocationId`; central por `correlationId`).
- Ordem: `incarnationId` e depois `versao`.
- Atrasados: pedidos à central com mais de 15 s e comandos de bateria com mais de 30 s são ignorados.

```bash
# 1) Apanhar uma mensagem real com a respectiva chave
$K/kafka-console-consumer.sh $BS --consumer.config /tmp/admin.properties \
  --topic energia.events --partition 0 --offset 0 --max-messages 1 \
  --property print.key=true --property key.separator="#"

# 2) Reenviá-la IGUAL (duplicado: mesmo eventId, deve ser ignorada)
echo 'NODE-001#{...JSON copiado...}' | docker exec -i kafka /opt/kafka/bin/kafka-console-producer.sh \
  $BS --producer.config /tmp/admin.properties --topic energia.events \
  --property parse.key=true --property key.separator="#"

# 3) Fora de ordem: reenviar com "versao" mais baixa
# 4) Atrasado: reenviar com "timestamp" antigo
# 5) Nova encarnação: alterar "incarnationId"

# Poison pill: o ErrorHandlingDeserializer não deve derrubar o consumidor
echo 'NODE-001#isto-nao-e-json' | docker exec -i kafka /opt/kafka/bin/kafka-console-producer.sh \
  $BS --producer.config /tmp/admin.properties --topic energia.events \
  --property parse.key=true --property key.separator="#"
```

Na defesa, mostra no log do coordinator que o segundo evento foi descartado.

---

## 7. REST (curl)

### 7.1 Coordinator (:8080)

```bash
curl localhost:8080/api/coordinator                          # estado de todos os nós
curl localhost:8080/api/coordinator/alocacao                 # último resultado global
curl -X POST localhost:8080/api/coordinator/alocacao/recalcular
curl localhost:8080/api/coordinator/somaExcedentes
curl localhost:8080/api/coordinator/somaDeficit
curl localhost:8080/api/coordinator/somaEnergiaDisp
curl localhost:8080/api/coordinator/somaEspacoDisp
curl localhost:8080/api/coordinator/historico
```

### 7.2 Central (:8081)

```bash
curl localhost:8081/api/central/status
curl localhost:8081/api/central                              # dados da central
curl localhost:8081/api/central/energia                      # energia disponível

# Criar a central (uma vez)
curl -X POST localhost:8081/api/central -H 'Content-Type: application/json' \
  -d '{"capProd":50,"capStorage":200,"prodAtual":20,"energiaArmaz":150,"reservaMin":20,"limitFornecimento":30}'

# Actualizar
curl -X PUT localhost:8081/api/central/<id> -H 'Content-Type: application/json' -d '{...mesmo corpo...}'
```

### 7.3 Consumer Node (trocar a porta: 8082, 8083, ...)

```bash
curl localhost:8082/api/consumernode/status
curl localhost:8082/api/consumernode/balanco                 # balanço energético do nó
curl localhost:8082/api/consumernode/getAll                  # todos os dispositivos
curl localhost:8082/api/consumernode/info
```

**Dispositivos de consumo** (`prioridade` de 1 a 5)

```bash
curl -X POST localhost:8082/api/consumodevice/create -H 'Content-Type: application/json' \
  -d '{"nome":"Ar condicionado","potencia":1.5,"prioridade":3,"perfilUtilInicio":"08:00","perfilUtilFim":"18:00"}'

curl localhost:8082/api/consumodevice                        # listar
curl localhost:8082/api/consumodevice/<id>                   # um
curl -X PUT    localhost:8082/api/consumodevice/<id> -H 'Content-Type: application/json' -d '{...}'
curl -X PATCH  localhost:8082/api/consumodevice/estado/<id> -H 'Content-Type: application/json' -d '{"estado":"DESLIGADO"}'
curl -X DELETE localhost:8082/api/consumodevice/<id>
```

**Dispositivos de produção**

```bash
curl -X POST localhost:8082/api/producaodevice/create -H 'Content-Type: application/json' \
  -d '{"nome":"Painel solar","capacidade":2,"perfilInicio":"06:00","perfilFim":"18:00"}'

curl localhost:8082/api/producaodevice
curl -X PATCH  localhost:8082/api/producaodevice/estado/<id> -H 'Content-Type: application/json' -d '{"estado":"INACTIVO"}'
curl -X DELETE localhost:8082/api/producaodevice/<id>
```

**Dispositivos de armazenamento**

```bash
curl -X POST localhost:8082/api/storagedevice/create -H 'Content-Type: application/json' \
  -d '{"nome":"Bateria","capMax":5,"energArmazenada":2,"reservMin":0.5,"limCarga":1,"limDescarga":1}'

curl localhost:8082/api/storagedevice
curl -X PATCH  localhost:8082/api/storagedevice/estado/<id> -H 'Content-Type: application/json' -d '{"estado":"ACTIVO"}'
curl -X DELETE localhost:8082/api/storagedevice/<id>
```

Valores de `estado`: consumo `LIGADO`, `DESLIGADO`, `ACTIVO` (e possivelmente outro; ver `EstadoConsumo.java`); produção `ACTIVO`, `INACTIVO`, `DISPONIVEL`; armazenamento `ACTIVO` (ver `EstadoStorage.java`).

Os corpos JSON vêm dos DTOs `*RequestDTO.java`. Se a validação falhar (`@Valid`), a resposta indica o campo.

---

## 8. MongoDB

```bash
docker exec -it projeto-mongodb mongosh                                 # shell interactiva
docker exec projeto-mongodb mongosh --quiet --eval 'db.adminCommand({listDatabases:1}).databases.map(d=>d.name)'

# Bases: coordinator | reserva_central | consumer_<NODE_ID>
docker exec projeto-mongodb mongosh --quiet consumer_NODE-001 --eval 'db.getCollectionNames()'
docker exec projeto-mongodb mongosh --quiet consumer_NODE-001 --eval 'db.tb_dis_consumo.find().pretty()'
docker exec projeto-mongodb mongosh --quiet consumer_NODE-001 --eval 'db.tb_dis_producao.find().pretty()'
docker exec projeto-mongodb mongosh --quiet consumer_NODE-001 --eval 'db.tb_dis_storage.find().pretty()'
docker exec projeto-mongodb mongosh --quiet consumer_NODE-001 --eval 'db.tb_node_info.find().pretty()'

docker exec projeto-mongodb mongosh --quiet coordinator --eval 'db.getCollectionNames()'
docker exec projeto-mongodb mongosh --quiet coordinator --eval 'db.tb_alocacao_historico.find().sort({_id:-1}).limit(5).pretty()'

docker exec projeto-mongodb mongosh --quiet reserva_central --eval 'db.getCollectionNames()'
docker exec projeto-mongodb mongosh --quiet reserva_central --eval 'db.tb_produ_rese_central.find().pretty()'

# Contar documentos
docker exec projeto-mongodb mongosh --quiet coordinator --eval 'db.tb_alocacao_historico.countDocuments()'

# Apagar a base de um nó (reset de dispositivos)
docker exec projeto-mongodb mongosh --quiet consumer_NODE-001 --eval 'db.dropDatabase()'
```

Coleções conhecidas pelo código: `tb_alocacao_historico`, `tb_dis_consumo`, `tb_dis_producao`, `tb_dis_storage`, `tb_node_info`, `tb_produ_rese_central`. Em que base cada uma está confirma com `getCollectionNames()`.

---

## 9. Falhas e recuperação (demonstração 10)

```bash
# Processos Java e portas
sudo ss -nlpt | grep java
sudo lsof -t -i:8083                      # PID do que está na porta 8083

# Crash brusco do NODE-002
kill -9 $(sudo lsof -t -i:8083)
# Paragem graciosa: Ctrl+C no terminal do nó

# Detecção: ~15 s sem heartbeat gera ENERGY_NODE_UNAVAILABLE + recálculo
$K/kafka-console-consumer.sh $BS --consumer.config /tmp/admin.properties \
  --topic energia.events --property print.key=true | grep -E 'UNAVAILABLE|HEARTBEAT|STATE_REQUEST|NODE_ONLINE'

curl localhost:8080/api/coordinator                          # nó marcado indisponível
curl localhost:8080/api/coordinator/alocacao                 # energia redistribuída

# Recuperação: arrancar o MESMO nó (reutiliza credenciais/NODE-002.txt)
./nodeup.sh --node-id NODE-002 --nome "Escola" --porta 8083
# Esperado: NODE_ONLINE, coordinator envia STATE_REQUEST, nó responde com balanço e armazenamento

# Simular nó "preso" (mensagens atrasadas) sem o matar
kill -STOP $(sudo lsof -t -i:8083)        # congela
kill -CONT $(sudo lsof -t -i:8083)        # retoma

# Falha do broker / base de dados
docker stop kafka
docker start kafka
docker logs -f kafka --tail 100
docker restart mongo
```

Parâmetros de tolerância a falhas do código: heartbeat de 5 s, nó dado como morto aos 15 s, pedidos à central descartados aos 15 s, comandos de bateria descartados aos 30 s.

---
