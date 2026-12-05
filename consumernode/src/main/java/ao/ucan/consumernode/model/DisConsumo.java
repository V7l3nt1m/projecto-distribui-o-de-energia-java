/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ao.ucan.consumernode.model;

import java.math.BigDecimal;
import java.time.LocalTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import org.springframework.data.mongodb.core.mapping.Document;
import jakarta.validation.constraints.*;
import java.time.Instant;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.Indexed;

/**
 *
 * @author pradopc
 */

@Document(collection = "tb_dis_consumo")
@AllArgsConstructor
@NoArgsConstructor
@Data
public class DisConsumo 
{
    
    @Id
    private String id; //para evitar ids 1,2,3, melhor UUID
    @Indexed //Facilitar a consulta por dispositivos de um node
    private String nodeId;
    @NotBlank
    private String nome;
    @NotNull
    @DecimalMin("0.01")
    private BigDecimal potencia;
    @NotNull
    private EstadoConsumo estado = EstadoConsumo.DESLIGADO;
    @Min(1)
    @Max(5)
    private Integer prioridade;
    @NotNull
    private LocalTime perfilUtilInicio;
    @NotNull
    private LocalTime perfilUtilFim;
    
    @CreatedDate
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;
}
