package ao.ucan.reservecentral.service;

import ao.ucan.reservecentral.dto.EventTransport;
import ao.ucan.reservecentral.dto.TipoEvento;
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

    public void publicarOferta(String correlationId, BigDecimal kwh) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("offeredKwh", kwh);

        EventTransport evt = EventTransport.builder()
            .eventId(UUID.randomUUID().toString())
            .correlationId(correlationId)
            .tipo(TipoEvento.ENERGY_OFFER_CREATED)
            .sourceNodeId(SOURCE)
            .timestamp(Instant.now())
            .dados(payload)
            .build();

        kafkaTemplate.send(TOPICO, SOURCE, evt)
            .whenComplete((r, ex) -> {
                if (ex != null) {
                    log.error("Falha ao publicar oferta: {}", ex.getMessage());
                } else {
                    log.info("Oferta publicada: {} kWh | correlationId={} | offset={}",
                            kwh, correlationId, r.getRecordMetadata().offset());
                }
            });
    }
}