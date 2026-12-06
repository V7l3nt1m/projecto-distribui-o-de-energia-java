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

    private static final String TOPICO = "energia.events";
    private static final String SOURCE = "coordinator";

    private final KafkaTemplate<String, EventTransport> kafkaTemplate;

    // ─────────────────────────────────────────────────────────────
    // 1. PEDIDO À CENTRAL
    // ─────────────────────────────────────────────────────────────
    public void publicarPedidoCentral(String correlationId, BigDecimal kwh,
                                       String nodeId, int prioridade) {
        Map<String, Object> dados = new HashMap<>();
        dados.put("requestedKwh", kwh);
        dados.put("requesterNodeId", nodeId);
        dados.put("priority", prioridade);

        publicar(TipoEvento.ENERGY_REQUEST_CREATED, correlationId, dados);
    }

    // ─────────────────────────────────────────────────────────────
    // 2. ALOCAÇÃO CONFIRMADA
    // ─────────────────────────────────────────────────────────────
    public void publicarAlocacaoConfirmada(String nodeId, BigDecimal satisfeitoKwh,
                                            BigDecimal naoSatisfeitoKwh) {
        Map<String, Object> dados = new HashMap<>();
        dados.put("nodeId", nodeId);
        dados.put("satisfeitoKwh", satisfeitoKwh);
        dados.put("naoSatisfeitoKwh", naoSatisfeitoKwh);

        publicar(TipoEvento.ENERGY_ALLOCATION_CONFIRMED, null, dados);
    }

    // ─────────────────────────────────────────────────────────────
    // 3. NÓ INDISPONÍVEL
    // ─────────────────────────────────────────────────────────────
    public void publicarNodeUnavailable(String nodeId) {
        Map<String, Object> dados = new HashMap<>();
        dados.put("nodeId", nodeId);
        dados.put("motivo", "heartbeat-timeout");

        publicar(TipoEvento.ENERGY_NODE_UNAVAILABLE, null, dados);
    }

    // ─────────────────────────────────────────────────────────────
    // Método genérico interno
    // ─────────────────────────────────────────────────────────────
    private void publicar(TipoEvento tipo, String correlationId, Map<String, Object> dados) {
        
        EventTransport evt = new EventTransport(
            UUID.randomUUID().toString(),
            correlationId,
            tipo,
            SOURCE,
            Instant.now(),
            dados
        );

        kafkaTemplate.send(TOPICO, SOURCE, evt)
                .whenComplete((r, ex) -> {
                    if (ex != null) {
                        log.error("Falha ao publicar {}: {}", tipo, ex.getMessage());
                    } else {
                        log.info("Publicado {} | offset={}", tipo, r.getRecordMetadata().offset());
                    }
                });
    }
    
    public void publicarInstrucaoCarga(String nodeId, BigDecimal kwh) {
    Map<String, Object> dados = new HashMap<>();
    dados.put("nodeId", nodeId);
    dados.put("cargaKwh", kwh);
    publicar(TipoEvento.ENERGY_STORAGE_CHARGE, null, dados);
}

public void publicarInstrucaoDescarga(String nodeId, BigDecimal kwh) {
    Map<String, Object> dados = new HashMap<>();
    dados.put("nodeId", nodeId);
    dados.put("descargaKwh", kwh);
    publicar(TipoEvento.ENERGY_STORAGE_DISCHARGE, null, dados);
}
}