/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ao.ucan.coordinator.dto;

import java.math.BigDecimal;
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
public class ResultadoNodeDTO 
{
    private String nodeId;
    private Integer prioridade;
    private BigDecimal pedidoKwh;
    private BigDecimal satisfeitoKwh;
    private BigDecimal naoSatisfeitokwh;
    private Boolean pedidoCentralPendente;  
}
//representa a distribuicao de energia do coordinator para esse no especifico