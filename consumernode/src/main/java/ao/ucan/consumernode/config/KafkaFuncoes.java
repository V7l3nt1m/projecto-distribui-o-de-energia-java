package ao.ucan.consumernode.config;

import ao.ucan.consumernode.dto.EventTransport;
import ao.ucan.consumernode.dto.TipoEvento;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class KafkaFuncoes {

    private final AppPropertiesConfig config;
    private final KafkaTemplate<String, EventTransport> kafkaTemplate;

    /** Muda em cada arranque do processo. */
    private final String incarnationId =
            System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 8);
    private long sequencia = 0;

    public String getIncarnationId() { return incarnationId; }

    public synchronized void publicar(
            String topico,
            TipoEvento tipo,
            String correlationId,
            Map<String, Object> dados) {

        String nodeId = config.getNodeId();
        long v = ++sequencia;

        EventTransport evento = new EventTransport(
            UUID.randomUUID().toString(),
            correlationId,
            tipo,
            nodeId,
            Instant.now(),
            dados,
            v,
            incarnationId
        );

        kafkaTemplate.send(topico, nodeId, evento)
            .whenComplete((resultado, erro) -> {
                if (erro != null) {
                    log.error("Falha ao publicar {} do nó {}: {}", tipo, nodeId, erro.getMessage());
                } else {
                    log.info("Publicado {} | nó={} | inc={} v={} | partição={} | offset={}",
                            tipo, nodeId, incarnationId, v,
                            resultado.getRecordMetadata().partition(),
                            resultado.getRecordMetadata().offset());
                }
            });
    }
}