package ao.ucan.consumernode.config;

import ao.ucan.consumernode.dto.TipoEvento;
import ao.ucan.consumernode.dto.EventTransport;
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

    public void publicar(
            String topico,
            TipoEvento tipo,
            String correlationId,
            Map<String, Object> dados) {

        String nodeId = config.getNodeId();

        EventTransport evento = EventTransport.builder()
                .eventId(UUID.randomUUID().toString())
                .correlationId(correlationId)
                .tipo(tipo)
                .sourceNodeId(nodeId)
                .timestamp(Instant.now())
                .dados(dados)
                .build();

        kafkaTemplate.send(topico, nodeId, evento)
                .whenComplete((resultado, erro) -> {

                    if (erro != null) {
                        log.error(
                                "Falha ao publicar {} do nó {}: {}",
                                tipo,
                                nodeId,
                                erro.getMessage()
                        );
                    } else {
                        log.info(
                                "Publicado {} | nó={} | partição={} | offset={}",
                                tipo,
                                nodeId,
                                resultado.getRecordMetadata().partition(),
                                resultado.getRecordMetadata().offset()
                        );
                    }
                });
    }
}