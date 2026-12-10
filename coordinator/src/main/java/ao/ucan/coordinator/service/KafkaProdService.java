package ao.ucan.coordinator.service;

import ao.ucan.coordinator.dto.EventTransport;
import ao.ucan.coordinator.dto.TipoEvento;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class KafkaProdService {

    private static final String TOPICO_BROADCAST = "energia.events";
    private static final String SOURCE = "coordinator";

    private final KafkaTemplate<String, EventTransport> kafkaTemplate;

    // 1. Pedido à central (broadcast; só a central age). Chave fixa => ordem de prioridade preservada.
    public void publicarPedidoCentral(String correlationId, BigDecimal kwh, String nodeId, int prioridade) {
        Map<String, Object> dados = new HashMap<>();
        dados.put("requestedKwh", kwh);
        dados.put("requesterNodeId", nodeId);
        dados.put("priority", prioridade);
        publicarBroadcast(TipoEvento.ENERGY_REQUEST_CREATED, correlationId, dados);
    }

    // 2. PROPOSED (à espera da central) ou CONFIRMED (final) — dirigida ao nó
    public void publicarAlocacao(String nodeId, TipoEvento tipo, String allocationId, Map<String, Object> dados) {
        Map<String, Object> d = new HashMap<>(dados);
        d.put("nodeId", nodeId);
        d.put("allocationId", allocationId);
        publicarParaNode(nodeId, tipo, allocationId, d);
    }

    // 3. Nó indisponível (broadcast)
    public void publicarNodeUnavailable(String nodeId) {
        Map<String, Object> dados = new HashMap<>();
        dados.put("nodeId", nodeId);
        dados.put("motivo", "heartbeat-timeout");
        publicarBroadcast(TipoEvento.ENERGY_NODE_UNAVAILABLE, null, dados);
    }

    // 4. Comandos de bateria — cada decisão tem o seu allocationId (o nó deduplica por ele)
    public void publicarInstrucaoCarga(String nodeId, BigDecimal kwh, String allocationId) {
        Map<String, Object> dados = new HashMap<>();
        dados.put("nodeId", nodeId);
        dados.put("cargaKwh", kwh);
        dados.put("allocationId", allocationId);
        publicarParaNode(nodeId, TipoEvento.ENERGY_STORAGE_CHARGE, allocationId, dados);
    }

    public void publicarInstrucaoDescarga(String nodeId, BigDecimal kwh, String allocationId) {
        Map<String, Object> dados = new HashMap<>();
        dados.put("nodeId", nodeId);
        dados.put("descargaKwh", kwh);
        dados.put("allocationId", allocationId);
        publicarParaNode(nodeId, TipoEvento.ENERGY_STORAGE_DISCHARGE, allocationId, dados);
    }

    // 5. "Republica o teu estado completo"
    public void publicarPedidoEstado(String nodeId) {
        Map<String, Object> dados = new HashMap<>();
        dados.put("nodeId", nodeId);
        publicarParaNode(nodeId, TipoEvento.ENERGY_STATE_REQUEST, null, dados);
    }

    private String topicoDoNode(String nodeId) {
        return "energia.node." + nodeId + ".commands";
    }

    private void publicarParaNode(String nodeId, TipoEvento tipo, String correlationId, Map<String, Object> dados) {
        EventTransport evt = new EventTransport(
            UUID.randomUUID().toString(), correlationId, tipo, SOURCE, Instant.now(), dados, null, null
        );
        String topico = topicoDoNode(nodeId);
        kafkaTemplate.send(topico, nodeId, evt).whenComplete((r, ex) -> {
            if (ex != null) log.error("Falha ao publicar {} para {}: {}", tipo, nodeId, ex.getMessage());
            else log.info("Publicado {} | tópico={} | offset={}", tipo, topico, r.getRecordMetadata().offset());
        });
    }

    private void publicarBroadcast(TipoEvento tipo, String correlationId, Map<String, Object> dados) {
        EventTransport evt = new EventTransport(
            UUID.randomUUID().toString(), correlationId, tipo, SOURCE, Instant.now(), dados, null, null
        );
        kafkaTemplate.send(TOPICO_BROADCAST, SOURCE, evt).whenComplete((r, ex) -> {
            if (ex != null) log.error("Falha ao publicar {}: {}", tipo, ex.getMessage());
            else log.info("Publicado {} | offset={}", tipo, r.getRecordMetadata().offset());
        });
    }
}