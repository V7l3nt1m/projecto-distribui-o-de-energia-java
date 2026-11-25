/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ao.ucan.consumernode.dto;

import ao.ucan.consumernode.model.EstadoDisp;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;
import lombok.AllArgsConstructor;
import lombok.Data;

/**
 *
 * @author pradopc
 */
@Data
@AllArgsConstructor
public class DisConsumoResponseDTO 
{
    private String id;
    private String nodeId;
    private String nome;
    private BigDecimal potencia;
    private EstadoDisp estado;
    private Integer prioridade;
    private LocalTime perfilUtilInicio;
    private LocalTime perfilUtilFim;
}
