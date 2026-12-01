/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ao.ucan.consumernode.event;

/**
 *
 * @author pradopc
 */
public record DispositivoAlteradoEvent(String nodeId, TipoDispositivoAlterado tipo)
{
    public enum TipoDispositivoAlterado {CONSUMO, PRODUCAO, STORAGE}
    
}
