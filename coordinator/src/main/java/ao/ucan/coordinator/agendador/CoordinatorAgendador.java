/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ao.ucan.coordinator.agendador;
import ao.ucan.coordinator.service.CoordenadorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import ao.ucan.coordinator.model.EstadoNode;
import java.time.Instant;
import org.springframework.scheduling.annotation.Scheduled;
/**
 *
 * @author pradopc
 */

@Component
@Slf4j
@RequiredArgsConstructor
public class CoordinatorAgendador 
{
    private final CoordenadorService service;
    private static final long TIMEOUT_SEGUNDOS = 15;
    
    @Scheduled(fixedRate = 5000) // a cada 5 segundos vai rodar
    public void detectarNosMortos()
    {
        Instant limite = Instant.now().minusSeconds(TIMEOUT_SEGUNDOS); //calcula o limite em instante para 15 segundos
        
        service.todosNodes().forEach((nodeId, node) -> {
            if (node.getUltimoSinal() != null
                    
                    && node.getUltimoSinal().isBefore(limite) //vai verificar se o instante é antes do limite então marca como morto
                    && Boolean.TRUE.equals(node.getVivo()))  
            {
                service.marcarComoMorto(nodeId);

            }
        
        });
    }
    
}
