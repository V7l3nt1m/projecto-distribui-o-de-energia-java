package ao.ucan.reservecentral.service;

import ao.ucan.reservecentral.dto.EventTransport;
import ao.ucan.reservecentral.dto.TipoEvento;
import ao.ucan.reservecentral.model.OperacaoCentral;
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
    private static final String SOURCE = "reserve-central";

    private final KafkaTemplate<String, EventTransport> kafkaTemplate;

    public void publicarOferta(String correlationId, String requesterNodeId,
                               BigDecimal pedido, OperacaoCentral op) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("offeredKwh", op.getFornecidoKwh());
        payload.put("requestedKwh", pedido);
        payload.put("requesterNodeId", requesterNodeId);
        payload.put("fromProductionKwh", op.getDaProducaoKwh());
        payload.put("fromReserveKwh", op.getDaReservaKwh());
        payload.put("motivo", op.getMotivo());

        EventTransport evt = new EventTransport(
            UUID.randomUUID().toString(), correlationId, TipoEvento.ENERGY_OFFER_CREATED,
            SOURCE, Instant.now(), payload, null, null
        );

        String chave = correlationId != null ? correlationId : SOURCE;
        kafkaTemplate.send(TOPICO, chave, evt)
            .whenComplete((r, ex) -> {
                if (ex != null) log.error("Falha ao publicar oferta: {}", ex.getMessage());
                else log.info("Oferta publicada: {} kWh ({}) | corr={} | offset={}",
                        op.getFornecidoKwh(), op.getMotivo(), correlationId, r.getRecordMetadata().offset());
            });
    }
}