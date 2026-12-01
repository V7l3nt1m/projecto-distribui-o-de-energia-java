/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ao.ucan.consumernode.service;

import org.springframework.stereotype.Service;
import ao.ucan.consumernode.dto.EventTransport;
import ao.ucan.consumernode.dto.TipoEvento;
import ao.ucan.consumernode.dto.SituaoEnergeticaResponseDTO;
import ao.ucan.consumernode.config.AppPropertiesConfig;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import ao.ucan.consumernode.config.KafkaFuncoes;
import java.util.HashMap;
import java.util.Map;

/**
 *
 * @author pradopc
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class KafkaConsService 
{
    private final AppPropertiesConfig configApp;
    private static final String TOPICO = "energia.events";
    private final KafkaTemplate<String, EventTransport> kafkaTemplate;
    private final KafkaFuncoes kafkaFuncoes;
    
    public void publicarNodeOnline() //quando arranca
    {
        Map<String, Object> dados = new HashMap<>();
        dados.put("nome", configApp.getNodeId());
        
        kafkaFuncoes.publicar(TOPICO, TipoEvento.ENERGY_NODE_ONLINE, null, dados);
    }
    
    public void publicarHeartBeat()
    {
        kafkaFuncoes.publicar(TOPICO, TipoEvento.ENERGY_NODE_HEARTBEAT, null, Map.of());
    }
    
    public void publicarExcedente(SituaoEnergeticaResponseDTO balanco)
    {
        Map<String, Object> dados = new HashMap<>();
        dados.put("producaoKwh", balanco.getProducaoKwh());
        dados.put("consumoKwh", balanco.getConsumoKwh());
        dados.put("balanco", balanco.getBalanco());
        dados.put("situacaoEnergetica", balanco.getSituacaoEnergetica());
        dados.put("qtdExcedentekwh", balanco.getQtdExcedentekwh());
        dados.put("qtdDeficitKwh", balanco.getQtdDeficitKwh());
        dados.put("deficitPorPrioridade", balanco.getDeficitPorPrioridade());
        dados.put("energiaDisponivelBatKwh", balanco.getEnergiaDisponivelBatKwh());
        dados.put("espacoDisponivelBatKwh", balanco.getEspacoDisponivelBatKwh());
        dados.put("potenciaMaxCarga", balanco.getPotenciaMaxCarga());
        dados.put("potenciaMaxDescarga", balanco.getPotenciaMaxDescarga());
        kafkaFuncoes.publicar(TOPICO, TipoEvento.ENERGY_SURPLUS_DETECTED, null, dados);
        
    }
    
    public void publicarDeficit(SituaoEnergeticaResponseDTO balanco)
    {
        Map<String, Object> dados = new HashMap<>();
        dados.put("producaoKwh", balanco.getProducaoKwh());
        dados.put("consumoKwh", balanco.getConsumoKwh());
        dados.put("balanco", balanco.getBalanco());
        dados.put("situacaoEnergetica", balanco.getSituacaoEnergetica());
        dados.put("qtdExcedentekwh", balanco.getQtdExcedentekwh());
        dados.put("qtdDeficitKwh", balanco.getQtdDeficitKwh());
        dados.put("deficitPorPrioridade", balanco.getDeficitPorPrioridade());

        dados.put("energiaDisponivelBatKwh", balanco.getEnergiaDisponivelBatKwh());
        dados.put("espacoDisponivelBatKwh", balanco.getEspacoDisponivelBatKwh());
        dados.put("potenciaMaxCarga", balanco.getPotenciaMaxCarga());
        dados.put("potenciaMaxDescarga", balanco.getPotenciaMaxDescarga());
        kafkaFuncoes.publicar(TOPICO, TipoEvento.ENERGY_DEFICIT_DETECTED, null, dados);
    }
    
    public void publicarStorageActualizacao(SituaoEnergeticaResponseDTO balanco)
    {
        Map<String, Object> dados = new HashMap<>();
        
        dados.put("energiaDisponivelBatKwh", balanco.getEnergiaDisponivelBatKwh());
        dados.put("espacoDisponivelBatKwh", balanco.getEspacoDisponivelBatKwh());
        dados.put("potenciaMaxCarga", balanco.getPotenciaMaxCarga());
        dados.put("potenciaMaxDescarga", balanco.getPotenciaMaxDescarga());
        
        kafkaFuncoes.publicar(TOPICO, TipoEvento.ENERGY_STORAGE_UPDATED, null, dados);
        
    }
    
   
}
