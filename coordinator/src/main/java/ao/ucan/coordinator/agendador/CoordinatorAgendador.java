package ao.ucan.coordinator.agendador;

import ao.ucan.coordinator.service.CoordenadorService;
import ao.ucan.coordinator.service.KafkaProdService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import java.time.Instant;
import org.springframework.scheduling.annotation.Scheduled;

@Component
@Slf4j
@RequiredArgsConstructor
public class CoordinatorAgendador 
{
    private final CoordenadorService service;
    private final KafkaProdService kafkaProdService;
    private static final long TIMEOUT_SEGUNDOS = 15;
    
    @Scheduled(fixedRate = 5000)
    public void detectarNosMortos()
    {
        Instant limite = Instant.now().minusSeconds(TIMEOUT_SEGUNDOS);
        
        service.todosNodes().forEach((nodeId, node) -> {
            if (node.getUltimoSinal() != null
                    && node.getUltimoSinal().isBefore(limite)
                    && Boolean.TRUE.equals(node.getVivo()))
            {
                service.marcarComoMorto(nodeId);
                kafkaProdService.publicarNodeUnavailable(nodeId);
            }
        });
    }
}