/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ao.ucan.consumernode.dto;

/**
 *
 * @author pradopc
 */
public enum TipoEvento 
{
        // Eventos dos Consumer Nodes
    ENERGY_PRODUCTION_UPDATED,
    ENERGY_CONSUMPTION_UPDATED,
    ENERGY_SURPLUS_DETECTED,
    ENERGY_DEFICIT_DETECTED,
    ENERGY_STORAGE_UPDATED,

    // Eventos do Coordinator
    ENERGY_REQUEST_CREATED,
    ENERGY_ALLOCATION_PROPOSED,
    ENERGY_ALLOCATION_CONFIRMED,
    ENERGY_NODE_UNAVAILABLE,

    // Eventos da Central
    ENERGY_OFFER_CREATED,

    // Eventos de disponibilidade (extensão)
    ENERGY_NODE_ONLINE,
    ENERGY_NODE_HEARTBEAT,
    ENERGY_STORAGE_CHARGE,       // ← NOVO
    ENERGY_STORAGE_DISCHARGE,
    ENERGY_EQUILIBRIUM,
    ENERGY_STATE_REQUEST
}
