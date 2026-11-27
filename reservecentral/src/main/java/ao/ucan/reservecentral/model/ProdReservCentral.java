/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ao.ucan.reservecentral.model;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 *
 * @author pradopc
 */
@Document(collection = "tb_produ_rese_central") 
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ProdReservCentral 
{
    @Id
    private String id;
    @NotNull
    @DecimalMin("0.01")
    @NotNull
    private BigDecimal capProd;
    @DecimalMin("0.01")
    @NotNull
    private BigDecimal capStorage;
    @DecimalMin("0.01")
    @NotNull
    private BigDecimal prodAtual;
    @NotNull
    @DecimalMin("0.01")
    private BigDecimal energiaArmaz;
    @NotNull
    @DecimalMin("0.01")
    @NotNull
    private BigDecimal reservaMin;
    @NotNull
    @DecimalMin("0.01")
    private BigDecimal limitFornecimento;
    
    @CreatedDate
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;
    
}
