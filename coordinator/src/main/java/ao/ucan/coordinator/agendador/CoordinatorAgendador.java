package ao.ucan.coordinator.agendador;

import ao.ucan.coordinator.service.AllocationService;
import ao.ucan.coordinator.service.CoordenadorService;
import ao.ucan.coordinator.service.KafkaProdService;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class CoordinatorAgendador
{
    private static final long TIMEOUT_SEGUNDOS = 15;

    private final CoordenadorService service;
    private final KafkaProdService kafkaProdService;
    private final AllocationService allocationService;

    @Scheduled(fixedRate = 5000)
    public void detectarNosMortos()
    {
        Instant limite = Instant.now().minusSeconds(TIMEOUT_SEGUNDOS);
        boolean houveMorto = false;

        for (String nodeId : service.todosNodes().keySet()) {
            if (service.marcarComoMortoSeInactivo(nodeId, limite)) {
                kafkaProdService.publicarNodeUnavailable(nodeId);
                houveMorto = true;
            }
        }
        // Os excedentes/baterias do nó morto deixam de contar: reavaliar já
        if (houveMorto) allocationService.solicitarAlocacao();
    }
}