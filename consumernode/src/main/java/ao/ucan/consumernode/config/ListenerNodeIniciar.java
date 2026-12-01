/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ao.ucan.consumernode.config;
import ao.ucan.consumernode.service.KafkaConsService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
        
/**
 *
 * @author pradopc
 */
@Component
@RequiredArgsConstructor
public class ListenerNodeIniciar 
{
    private final KafkaConsService kafkaConsService;
    
    @EventListener(ApplicationReadyEvent.class)
    public void onStartup()
    {
        kafkaConsService.publicarNodeOnline();
    }
}
