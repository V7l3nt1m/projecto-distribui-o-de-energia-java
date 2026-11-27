/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ao.ucan.consumernode.dto;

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
    private Integer prioridade;
    private LocalTime perfilUtilInicio;
    private LocalTime perfilUtilFim;
}

    

