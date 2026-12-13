/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ao.ucan.consumernode.model;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 *
 * @author pradopc
 */

@Data
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "tb_dis_storage")
public class DisStorage {

    @Id
    private String id;

    @Indexed
    private String nodeId;

    @NotBlank
    private String nome;

    @NotNull
    @DecimalMin("0.01")
    private BigDecimal capMax;
    
    @NotNull
    private BigDecimal prodAtual;
    
    
    @NotNull
    @DecimalMin("0.00")
    private BigDecimal energArmazenada;

    @NotNull
    @DecimalMin("0.00")
    private BigDecimal reservMin;

    @NotNull
    @DecimalMin("0.01")
    private BigDecimal limCarga;

    @NotNull
    @DecimalMin("0.01")
    private BigDecimal limDescarga;

    @NotNull
    private EstadoStorage estado = EstadoStorage.ACTIVO;

    @CreatedDate
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;
}
