package ao.ucan.consumernode.config;

import ao.ucan.consumernode.model.NodeInfo;
import ao.ucan.consumernode.repository.NodeInfoRepository;
import ao.ucan.consumernode.service.BalancoService;
import ao.ucan.consumernode.service.KafkaConsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class ListenerNodeIniciar {

    private final KafkaConsService kafkaConsService;
    private final BalancoService balancoService;   // ← NOVO
    private final NodeInfoRepository nodeInfoRepository;
    private final AppPropertiesConfig config;
    @Value("${server.port}") private Integer porta;

    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() {
        log.info("Nó arrancou — a publicar estado completo");

        // 1. ONLINE
        kafkaConsService.publicarNodeOnline();

        // 2. Balanço (SURPLUS/DEFICIT/EQUILIBRIO)
        balancoService.publicarEstadoEnergetico();

        // 3. Storage
        balancoService.publicarStorageUpdate();
        
        nodeInfoRepository.save(new NodeInfo(config.getNodeId(), config.getNomeNode(), porta, null));

        log.info("Estado completo publicado");
    }
}