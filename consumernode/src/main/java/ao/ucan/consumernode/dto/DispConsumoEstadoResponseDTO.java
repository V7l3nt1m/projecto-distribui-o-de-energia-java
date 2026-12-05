/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ao.ucan.consumernode.dto;

import ao.ucan.consumernode.model.EstadoConsumo;

/**
 *
 * @author pradopc
 */
public record DispConsumoEstadoResponseDTO(
    String id,
    String nodeId,
    String nome,
    EstadoConsumo estado
) {}
