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

    // ─────────────────────────────────────────────────────────────
    // 1. PEDIDO À CENTRAL — broadcast (só Central consome, nodes não)
    // ─────────────────────────────────────────────────────────────
    public void publicarPedidoCentral(String correlationId, BigDecimal kwh,
                                       String nodeId, int prioridade) {
        Map<String, Object> dados = new HashMap<>();
        dados.put("requestedKwh", kwh);
        dados.put("requesterNodeId", nodeId);
        dados.put("priority", prioridade);

        publicarBroadcast(TipoEvento.ENERGY_REQUEST_CREATED, correlationId, dados);
    }

    // ─────────────────────────────────────────────────────────────
    // 2. ALOCAÇÃO CONFIRMADA — dirigida ao node específico
    // ─────────────────────────────────────────────────────────────
    public void publicarAlocacaoConfirmada(String nodeId,
                                        BigDecimal energiaRecebidaKwh,
                                        BigDecimal energiaCedidaKwh,
                                        BigDecimal cargaBateriaKwh,
                                        BigDecimal descargaBateriaKwh,
                                        BigDecimal naoSatisfeitoKwh) {
        Map<String, Object> dados = new HashMap<>();
        dados.put("nodeId", nodeId);
        dados.put("energiaRecebidaKwh", energiaRecebidaKwh);
        dados.put("energiaCedidaKwh", energiaCedidaKwh);
        dados.put("cargaBateriaKwh", cargaBateriaKwh);
        dados.put("descargaBateriaKwh", descargaBateriaKwh);
        dados.put("naoSatisfeitoKwh", naoSatisfeitoKwh);

        publicarParaNode(nodeId, TipoEvento.ENERGY_ALLOCATION_CONFIRMED, null, dados);
    }

    // ─────────────────────────────────────────────────────────────
    // 3. NÓ INDISPONÍVEL — broadcast (é sobre outro node, não dirigida a ele)
    // ─────────────────────────────────────────────────────────────
    public void publicarNodeUnavailable(String nodeId) {
        Map<String, Object> dados = new HashMap<>();
        dados.put("nodeId", nodeId);
        dados.put("motivo", "heartbeat-timeout");

        publicarBroadcast(TipoEvento.ENERGY_NODE_UNAVAILABLE, null, dados);
    }

    // ─────────────────────────────────────────────────────────────
    // 4. INSTRUÇÕES DE CARGA/DESCARGA — dirigidas ao node específico
    // ─────────────────────────────────────────────────────────────
    public void publicarInstrucaoCarga(String nodeId, BigDecimal kwh) {
        Map<String, Object> dados = new HashMap<>();
        dados.put("nodeId", nodeId);
        dados.put("cargaKwh", kwh);
        publicarParaNode(nodeId, TipoEvento.ENERGY_STORAGE_CHARGE, null, dados);
    }

    public void publicarInstrucaoDescarga(String nodeId, BigDecimal kwh) {
        Map<String, Object> dados = new HashMap<>();
        dados.put("nodeId", nodeId);
        dados.put("descargaKwh", kwh);
        publicarParaNode(nodeId, TipoEvento.ENERGY_STORAGE_DISCHARGE, null, dados);
    }

    // ─────────────────────────────────────────────────────────────
    // Tópico dedicado por node — só esse node subscreve isto
    // ─────────────────────────────────────────────────────────────
    private String topicoDoNode(String nodeId) {
        return "energia.node." + nodeId + ".commands";
    }

    private void publicarParaNode(String nodeId, TipoEvento tipo, String correlationId, Map<String, Object> dados) {
        EventTransport evt = new EventTransport(
            UUID.randomUUID().toString(), correlationId, tipo, SOURCE, Instant.now(), dados, null
        );

        String topico = topicoDoNode(nodeId);
        kafkaTemplate.send(topico, nodeId, evt)
                .whenComplete((r, ex) -> {
                    if (ex != null) {
                        log.error("Falha ao publicar {} para {}: {}", tipo, nodeId, ex.getMessage());
                    } else {
                        log.info("Publicado {} | tópico={} | offset={}", tipo, topico, r.getRecordMetadata().offset());
                    }
                });
    }

    private void publicarBroadcast(TipoEvento tipo, String correlationId, Map<String, Object> dados) {
        EventTransport evt = new EventTransport(
            UUID.randomUUID().toString(), correlationId, tipo, SOURCE, Instant.now(), dados, null
        );

        kafkaTemplate.send(TOPICO_BROADCAST, SOURCE, evt)
                .whenComplete((r, ex) -> {
                    if (ex != null) {
                        log.error("Falha ao publicar {}: {}", tipo, ex.getMessage());
                    } else {
                        log.info("Publicado {} | offset={}", tipo, r.getRecordMetadata().offset());
                    }
                });
    }
}