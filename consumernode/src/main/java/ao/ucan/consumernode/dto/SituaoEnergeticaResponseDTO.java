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
    private BigDecimal producaoKwh;          // ← era producaoKWPH
    private BigDecimal consumoKwh;           // ← era consumoKWPH
    private BigDecimal balanco;              // ← manter (útil para o Node)
    private SituacaoEnergetica situacaoEnergetica;  // ← manter
    private BigDecimal qtdExcedentekwh;      // ← era exdecentKwh
    private BigDecimal qtdDeficitKwh;        // ← era deficitkwh
    private Map<Integer, BigDecimal> deficitPorPrioridade;  // ← era deficitByPriority
    private BigDecimal energiaDisponivelBatKwh;  // ← era energiaDisponivel
    private BigDecimal espacoDisponivelBatKwh;   // ← era espacoDisponivel
    private BigDecimal potenciaMaxCarga;
    private BigDecimal potenciaMaxDescarga;
}
