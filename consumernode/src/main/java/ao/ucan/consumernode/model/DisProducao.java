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
import java.time.LocalTime;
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
@Document(collection = "tb_dis_producao")
public class DisProducao 
{
    @Id
    private String id;
    @Indexed
    private String nodeId;
    @NotBlank
    private String nome;
    @NotNull
    @DecimalMin("0.01")
    private BigDecimal capacidade;
    @NotNull
    private BigDecimal prodAtual;
    @NotNull
    private EstadoProducao estado = EstadoProducao.INACTIVO;
    private LocalTime perfilInicio;      // ← NOVO
    private LocalTime perfilFim;         // ← NOVO
    
    @CreatedDate
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;
}
