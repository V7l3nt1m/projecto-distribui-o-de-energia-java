/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ao.ucan.reservecentral.service;


import ao.ucan.reservecentral.dto.EnergiaDispResponseDTO;
import ao.ucan.reservecentral.dto.EventTransport;
import ao.ucan.reservecentral.dto.TipoEvento;
import java.math.BigDecimal;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

/**
 *
 * @author pradopc
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class KafkaConsumService 
{
    private final ProdReservCentrService centralService;
    private final KafkaProdService kafkaProducer;
    private final Set<String> eventIdsProcessados = ConcurrentHashMap.newKeySet();
    private static final String TOPIC = "energia.events";
    
    @KafkaListener(topics = TOPIC, groupId = "reserve-central")
    public void onEvent(EventTransport evt) 
    {
        // Deduplicação
        if (!eventIdsProcessados.add(evt.getEventId())) {
            log.debug("Evento duplicado ignorado: {}", evt.getEventId());
            return;
        }

        if (evt.getTipo()== TipoEvento.ENERGY_REQUEST_CREATED) {
            processarPedido(evt);
        }
    }

    private void processarPedido(EventTransport evt) {
        BigDecimal pedido = new BigDecimal(evt.getDados().get("requestedKwh").toString());
        EnergiaDispResponseDTO disponivelDTO = centralService.energiaDisponivel();
        BigDecimal fornecer = pedido.min(disponivelDTO.getEnergiaDisponivel());

        log.info("Pedido recebido: {} kWh | Disponível: {} kWh | Fornecer: {} kWh | correlationId={}",
                pedido, disponivelDTO.getEnergiaDisponivel(), fornecer, evt.getCorrelationId());

        // Debitar a bateria
        if (fornecer.signum() > 0) {
            centralService.debitar(fornecer);
        }

        // Publicar oferta (mesmo se 0, para o Coordinator saber que não há energia)
        kafkaProducer.publicarOferta(evt.getCorrelationId(), fornecer);
    }
}
