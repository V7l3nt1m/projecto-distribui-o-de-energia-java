/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ao.ucan.reservecentral.dto;

import java.time.Instant;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 *
 * @author pradopc
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder

//Classe padrao para os eventos
public class EventTransport 
{
    
    private String eventId;
    private String correlationId;
    private TipoEvento tipo;
    private String sourceNodeId;
    private Instant timestamp;
    private Map<String, Object> dados;
    
}
