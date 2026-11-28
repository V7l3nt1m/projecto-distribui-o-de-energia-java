/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ao.ucan.consumernode.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import ao.ucan.consumernode.model.SituacaoEnergetica;
import java.math.BigDecimal;
import java.util.Map;
import lombok.Builder;
import lombok.NoArgsConstructor;

/**
 *
 * @author pradopc
 */
@Data
@AllArgsConstructor
@Builder
@NoArgsConstructor
public class SituaoEnergeticaResponseDTO 
{
    private String nodeId;
    private BigDecimal producaoKWPH;
    private BigDecimal consumoKWPH;
    private BigDecimal balanco;
    private SituacaoEnergetica situacaoEnergetica;
    private BigDecimal exdecentKwh;
    private BigDecimal deficitkwh;
    private Map<Integer, BigDecimal> deficitByPriority; //deficit por priodade em formato map ou json
    private BigDecimal energiaDisponivel;
    private BigDecimal espacoDisponivel;
    private BigDecimal potenciaMaxCarga;
    private BigDecimal potenciaMaxDescarga;
}
