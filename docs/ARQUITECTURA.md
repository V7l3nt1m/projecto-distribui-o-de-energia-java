# Arquitectura e contratos

## Implantação
```mermaid
flowchart LR
  UI[Angular :4200] -->|REST| CO[Coordinator :8080]
  UI -->|REST| CE[Central :8081]
  UI -->|REST| N[Consumer Nodes :8082+]
  CO <-->|energia.events| K[(Kafka :9092)]
  CE <-->|energia.events| K
  N -->|energia.events| K
  K -->|energia.node.ID.commands| N
  CO --> M[(MongoDB :27017)]
  CE --> M
  N --> M
```

## Modelo de domínio
```mermaid
classDiagram
  ConsumerNode "1" --> "*" DisConsumo
  ConsumerNode "1" --> "*" DisProducao
  ConsumerNode "1" --> "*" DisStorage
  Coordinator "1" --> "*" EstadoNode
  Coordinator "1" --> "*" AlocacaoHistorico
  ProdReservCentral "1" --> "*" OperacaoCentral
```

## Sequência: défice coberto pela central
```mermaid
sequenceDiagram
  participant N as Nó
  participant C as Coordinator
  participant R as Central
  N->>C: ENERGY_DEFICIT_DETECTED
  C->>R: ENERGY_REQUEST_CREATED (correlationId)
  C->>N: ENERGY_ALLOCATION_PROPOSED
  R->>C: ENERGY_OFFER_CREATED (correlationId)
  C->>N: ENERGY_ALLOCATION_CONFIRMED
```

## Sequência: falha e recuperação
```mermaid
sequenceDiagram
  participant N as Nó
  participant C as Coordinator
  N->>C: ENERGY_NODE_HEARTBEAT (5 s)
  Note over C: 15 s sem sinal: morto
  C->>C: publica ENERGY_NODE_UNAVAILABLE e recalcula
  N->>C: ENERGY_NODE_HEARTBEAT
  C->>N: ENERGY_STATE_REQUEST
  N->>C: balanço e armazenamento
```

## Contratos Kafka
| Tópico | Partições | Escreve | Lê |
|---|---|---|---|
| `energia.events` | 3 | nós, coordinator, central | coordinator, central |
| `energia.node.<ID>.commands` | 1 | coordinator | o próprio nó |

Envelope: `eventId`, `correlationId`, `tipo`, `sourceNodeId`, `timestamp`, `dados`, `versao`, `incarnationId`.

| Evento (`ENERGY_`) | Chave | Payload (`dados`) |
|---|---|---|
| `NODE_ONLINE`, `NODE_HEARTBEAT` | nodeId | nome, porta |
| `SURPLUS_DETECTED`, `DEFICIT_DETECTED`, `EQUILIBRIUM` | nodeId | balanço, défice por prioridade, baterias |
| `STORAGE_UPDATED` | nodeId | energia e espaço disponíveis, potências |
| `PRODUCTION_UPDATED`, `CONSUMPTION_UPDATED` | nodeId | producaoKwh ou consumoKwh |
| `REQUEST_CREATED` | coordinator | requestedKwh, requesterNodeId, priority |
| `OFFER_CREATED` | correlationId | offeredKwh, requestedKwh, fromProductionKwh, fromReserveKwh, motivo |
| `ALLOCATION_PROPOSED`, `ALLOCATION_CONFIRMED` | nodeId | energia recebida, cedida, carga, descarga, não satisfeita |
| `STORAGE_CHARGE`, `STORAGE_DISCHARGE` | nodeId | cargaKwh ou descargaKwh, allocationId |
| `STATE_REQUEST` | nodeId | nodeId |
| `NODE_UNAVAILABLE` | coordinator | nodeId, motivo |

## Regras de processamento
- Duplicados: `eventId`; comandos também por `allocationId`; central por `correlationId`.
- Ordem: `incarnationId` e depois `versao`.
- Atrasados: pedidos à central com mais de 15 s e comandos de bateria com mais de 30 s são ignorados.

## Ferramentas de IA utilizadas
_A preencher: ferramenta, em que foi usada e que partes foram revistas por mim._
