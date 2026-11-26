/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ao.ucan.consumernode.dto;

import java.math.BigDecimal;
import lombok.Data;

/**
 *
 * @author pradopc
 */
@Data
public class DisStorageRequestDTO 
{
    private BigDecimal capMax;
    private BigDecimal energArmazenada;
    private BigDecimal reservMin;
    private BigDecimal limCarga;
    private BigDecimal limDescarga;
}
