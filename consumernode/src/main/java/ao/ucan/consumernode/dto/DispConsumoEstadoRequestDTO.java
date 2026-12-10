/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ao.ucan.consumernode.dto;

import ao.ucan.consumernode.model.EstadoConsumo;
import jakarta.validation.constraints.NotNull;

/**
 *
 * @author pradopc
 */
public record DispConsumoEstadoRequestDTO(
    @NotNull(message = "estado é obrigatório")
    EstadoConsumo estado
) {}
