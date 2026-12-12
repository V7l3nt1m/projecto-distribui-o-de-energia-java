package ao.ucan.reservecentral.service;

import ao.ucan.reservecentral.dto.EventTransport;
import ao.ucan.reservecentral.dto.TipoEvento;
import ao.ucan.reservecentral.model.OperacaoCentral;
import ao.ucan.reservecentral.util.DeduplicadorEventos;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class KafkaConsumService {

    private static final String TOPIC = "energia.events";

    private final ProdReservCentrService centralService;
    private final KafkaProdService kafkaProducer;
    private final DeduplicadorEventos eventosVistos = new DeduplicadorEventos(10_000, Duration.ofMinutes(30));

    @KafkaListener(topics = TOPIC, groupId = "reserve-central", concurrency = "3")
    public void onEvent(EventTransport evt) {
        // Só interessa REQUEST_CREATED. Filtrar ANTES da deduplicação para que os
        // heartbeats não encham a cache.
        if (evt == null || evt.tipo() != TipoEvento.ENERGY_REQUEST_CREATED) return;

        if (eventosVistos.jaVisto(evt.eventId())) {
            log.debug("Evento duplicado ignorado: {}", evt.eventId());
            return;
        }

        processarPedido(evt);
        eventosVistos.marcar(evt.eventId());   // só depois de sucesso (se falhar, o retry volta a entrar)
    }

    private void processarPedido(EventTransport evt) 
    {
        if (evt.timestamp() != null
                && evt.timestamp().isBefore(java.time.Instant.now().minusSeconds(15))) {
                log.warn("Pedido atrasado ignorado: {}", evt.correlationId());
                return;
                }
        String corr = evt.correlationId();
        Map<String, Object> dados = evt.dados();
        if (corr == null || dados == null || dados.get("requestedKwh") == null) {
            log.warn("Pedido inválido ignorado (sem correlationId/requestedKwh): {}", evt.eventId());
            return;
        }

        BigDecimal pedido;
        try {
            pedido = new BigDecimal(dados.get("requestedKwh").toString());
        } catch (NumberFormatException e) {
            log.warn("requestedKwh inválido no pedido {}", corr);
            return;
        }
        String nodeId = String.valueOf(dados.get("requesterNodeId"));

        // Idempotente por correlationId (ver ProdReservCentrService.fornecer)
        OperacaoCentral op = centralService.fornecer(corr, nodeId, pedido);

        // Publica SEMPRE a oferta, mesmo com 0, para o coordinator saber o resultado
        kafkaProducer.publicarOferta(corr, nodeId, pedido, op);
    }
}