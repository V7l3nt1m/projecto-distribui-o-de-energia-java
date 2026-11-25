/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ao.ucan.consumernode.dto;

import ao.ucan.consumernode.model.EstadoDisp;
import java.math.BigDecimal;
import java.time.LocalTime;
import lombok.Data;

/**
 *
 * @author pradopc
 */
@Data
public class DisConsumoRequestDTO 
{
    private String nome;
    private BigDecimal potencia;
    private EstadoDisp estado;
    private Integer prioridade;
    private LocalTime perfilUtilInicio;
    private LocalTime perfilUtilFim;
}

    

