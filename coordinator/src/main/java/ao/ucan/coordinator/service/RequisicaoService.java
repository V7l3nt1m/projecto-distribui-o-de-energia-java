package ao.ucan.coordinator.service;

import ao.ucan.coordinator.dto.EventTransport;
import ao.ucan.coordinator.dto.TipoEvento;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class RequisicaoService {

    private final KafkaProdService kafkaProducer;
    private final Map<String, PedidoPendente> pendentes = new ConcurrentHashMap<>();

    public void pedirACentral(String nodeId, BigDecimal kwh, int prioridade) {
        String correlationId = UUID.randomUUID().toString();
        PedidoPendente pedido = new PedidoPendente(correlationId, nodeId, kwh, prioridade, Instant.now());
        pendentes.put(correlationId, pedido);
        kafkaProducer.publicarPedidoCentral(correlationId, kwh, nodeId, prioridade);
        log.info("Pedido à Central: nodeId={} | kwh={} | prio={} | corr={}",
                nodeId, kwh, prioridade, correlationId);
    }

    /**
     * Chamado pelo KafkaConsumerService quando chega ENERGY_OFFER_CREATED.
     * Não tem @KafkaListener próprio — evita conflito de grupos.
     */
    public void onOffer(EventTransport evt) {
        if (evt.getTipo() != TipoEvento.ENERGY_OFFER_CREATED) return;

        String corr = evt.getCorrelationId();
        PedidoPendente pedido = pendentes.remove(corr);

        if (pedido == null) {
            log.warn("Oferta com correlationId desconhecido: {}", corr);
            return;
        }

        BigDecimal oferecido = new BigDecimal(evt.getDados().get("offeredKwh").toString());
        log.info("Oferta recebida: {} kWh | pedido={} kWh | corr={}",
                oferecido, pedido.kwh, corr);
    }

    @Scheduled(fixedRate = 5000)
    public void expirarPedidos() {
        Instant limite = Instant.now().minusSeconds(5);
        pendentes.entrySet().removeIf(e -> {
            if (e.getValue().timestamp.isBefore(limite)) {
                log.warn("Pedido expirado: {}", e.getKey());
                return true;
            }
            return false;
        });
    }

    public record PedidoPendente(String correlationId, String nodeId,
                                  BigDecimal kwh, int prioridade, Instant timestamp) {}
}