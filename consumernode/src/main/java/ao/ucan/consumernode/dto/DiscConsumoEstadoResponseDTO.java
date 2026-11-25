/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ao.ucan.consumernode.dto;

import ao.ucan.consumernode.model.EstadoDisp;
import lombok.AllArgsConstructor;
import lombok.Data;

/**
 *
 * @author pradopc
 */
@Data
@AllArgsConstructor
public class DiscConsumoEstadoResponseDTO 
{
    private String id;
    private String nodeId;
    private String nome;
    private EstadoDisp estado;
}
