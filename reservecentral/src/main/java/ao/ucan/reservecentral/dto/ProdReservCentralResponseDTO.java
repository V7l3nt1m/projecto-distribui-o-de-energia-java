/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ao.ucan.reservecentral.dto;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Data;

/**
 *
 * @author pradopc
 */
@Data
@AllArgsConstructor
public class ProdReservCentralResponseDTO 
{
    private String id;
    private BigDecimal capProd;
    private BigDecimal capStorage;
    private BigDecimal prodAtual;
    private BigDecimal energiaArmaz;
    private BigDecimal reservaMin;
    private BigDecimal limitFornecimento;
}
