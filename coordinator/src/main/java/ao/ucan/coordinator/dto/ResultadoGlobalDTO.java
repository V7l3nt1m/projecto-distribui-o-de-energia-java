/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ao.ucan.coordinator.dto;

import java.math.BigDecimal;
import java.util.List;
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
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ResultadoGlobalDTO 
{
    private List<ResultadoNodeDTO> resultados;
    private BigDecimal totalSatisfeito;
    private BigDecimal totalNaoSatisfeito;
    private BigDecimal totalPedidoCentral;
    private BigDecimal excedenteSobrante; // o que sobrou para as baterias
    
}


//representa a distribuicao de energia do coordinator para todos de forma global