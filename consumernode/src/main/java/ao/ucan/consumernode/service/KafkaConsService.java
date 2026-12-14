/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ao.ucan.consumernode.service;

import org.springframework.stereotype.Service;
import ao.ucan.consumernode.dto.TipoEvento;
import ao.ucan.consumernode.dto.SituacaoEnergeticaResponseDTO;
import ao.ucan.consumernode.config.AppPropertiesConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ao.ucan.consumernode.config.KafkaFuncoes;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;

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
    private final KafkaFuncoes kafkaFuncoes;
    
    @Value("${server.port}")
    private Integer porta;
    
    public void publicarNodeOnline() //quando arranca
    {
        Map<String, Object> dados = new HashMap<>();
        dados.put("nome", configApp.getNomeNode());
        dados.put("porta", porta);
        
        kafkaFuncoes.publicar(TOPICO, TipoEvento.ENERGY_NODE_ONLINE, null, dados);
    }
    
    public void publicarHeartBeat()
    {
        kafkaFuncoes.publicar(TOPICO, TipoEvento.ENERGY_NODE_HEARTBEAT, null, Map.of("porta", porta, "nome", configApp.getNomeNode()));
    }
    
    public void publicarExcedente(SituacaoEnergeticaResponseDTO balanco)
    {
        Map<String, Object> dados = new HashMap<>();
        dados.put("producaoKwh", balanco.producaoKwh());
        dados.put("consumoKwh", balanco.consumoKwh());
        dados.put("balanco", balanco.balanco());
        dados.put("situacaoEnergetica", balanco.situacaoEnergetica());
        dados.put("qtdExcedentekwh", balanco.qtdExcedentekwh());
        dados.put("qtdDeficitKwh", balanco.qtdDeficitKwh());
        dados.put("deficitPorPrioridade", balanco.deficitPorPrioridade());
        dados.put("energiaDisponivelBatKwh", balanco.energiaDisponivelBatKwh());
        dados.put("espacoDisponivelBatKwh", balanco.espacoDisponivelBatKwh());
        dados.put("potenciaMaxCarga", balanco.potenciaMaxCargaKw());
        dados.put("potenciaMaxDescarga", balanco.potenciaMaxDescargaKw());
            dados.put("cargaNecessariaKwh", balanco.cargaNecessariaKwh());      // ← NOVO
    dados.put("descargaNecessariaKwh", balanco.descargaNecessariaKwh()); // ← NOVO
        kafkaFuncoes.publicar(TOPICO, TipoEvento.ENERGY_SURPLUS_DETECTED, null, dados);
        
    }
    
    public void publicarDeficit(SituacaoEnergeticaResponseDTO balanco)
    {
        Map<String, Object> dados = new HashMap<>();
        dados.put("producaoKwh", balanco.producaoKwh());
        dados.put("consumoKwh", balanco.consumoKwh());
        dados.put("balanco", balanco.balanco());
        dados.put("situacaoEnergetica", balanco.situacaoEnergetica());
        dados.put("qtdExcedentekwh", balanco.qtdExcedentekwh());
        dados.put("qtdDeficitKwh", balanco.qtdDeficitKwh());
        dados.put("deficitPorPrioridade", balanco.deficitPorPrioridade());

        dados.put("energiaDisponivelBatKwh", balanco.energiaDisponivelBatKwh());
        dados.put("espacoDisponivelBatKwh", balanco.espacoDisponivelBatKwh());
        dados.put("potenciaMaxCarga", balanco.potenciaMaxCargaKw());
        dados.put("potenciaMaxDescarga", balanco.potenciaMaxDescargaKw());
            dados.put("cargaNecessariaKwh", balanco.cargaNecessariaKwh());      // ← NOVO
    dados.put("descargaNecessariaKwh", balanco.descargaNecessariaKwh()); // ← NOVO
        kafkaFuncoes.publicar(TOPICO, TipoEvento.ENERGY_DEFICIT_DETECTED, null, dados);
    }
    
    public void publicarEquilibrio(SituacaoEnergeticaResponseDTO balanco) {
    Map<String, Object> dados = new HashMap<>();
    dados.put("producaoKwh", balanco.producaoKwh());
    dados.put("consumoKwh", balanco.consumoKwh());
    dados.put("balanco", balanco.balanco());
    dados.put("situacaoEnergetica", balanco.situacaoEnergetica());
    dados.put("qtdExcedentekwh", BigDecimal.ZERO);
    dados.put("qtdDeficitKwh", BigDecimal.ZERO);
    dados.put("deficitPorPrioridade", Map.of());
    dados.put("energiaDisponivelBatKwh", balanco.energiaDisponivelBatKwh());
    dados.put("espacoDisponivelBatKwh", balanco.espacoDisponivelBatKwh());
    dados.put("potenciaMaxCarga", balanco.potenciaMaxCargaKw());
    dados.put("potenciaMaxDescarga", balanco.potenciaMaxDescargaKw());
        dados.put("cargaNecessariaKwh", balanco.cargaNecessariaKwh());      // ← NOVO
    dados.put("descargaNecessariaKwh", balanco.descargaNecessariaKwh()); // ← NOVO
    kafkaFuncoes.publicar(TOPICO, TipoEvento.ENERGY_EQUILIBRIUM, null, dados);
}
    
    public void publicarStorageActualizacao(SituacaoEnergeticaResponseDTO balanco)
    {
        Map<String, Object> dados = new HashMap<>();
        
        dados.put("energiaDisponivelBatKwh", balanco.energiaDisponivelBatKwh());
        dados.put("espacoDisponivelBatKwh", balanco.espacoDisponivelBatKwh());
        dados.put("potenciaMaxCarga", balanco.potenciaMaxCargaKw());
        dados.put("potenciaMaxDescarga", balanco.potenciaMaxDescargaKw());
        
        kafkaFuncoes.publicar(TOPICO, TipoEvento.ENERGY_STORAGE_UPDATED, null, dados);
        
    }
    
    public void publicarStorageActualizadoPorValores(String nodeId,
                                                  BigDecimal energiaDisponivelBatKwh,
                                                  BigDecimal espacoDisponivelBatKwh,
                                                  BigDecimal potenciaMaxCarga,
                                                  BigDecimal potenciaMaxDescarga) {
    Map<String, Object> dados = new HashMap<>();
    dados.put("energiaDisponivelBatKwh", energiaDisponivelBatKwh);
    dados.put("espacoDisponivelBatKwh", espacoDisponivelBatKwh);
    dados.put("potenciaMaxCarga", potenciaMaxCarga);
    dados.put("potenciaMaxDescarga", potenciaMaxDescarga);

    kafkaFuncoes.publicar(TOPICO, TipoEvento.ENERGY_STORAGE_UPDATED, null, dados);
}
    
    public void publicarProducaoAtualizada(BigDecimal producaoKwh) {
    Map<String, Object> dados = new HashMap<>();
    dados.put("producaoKwh", producaoKwh);

    kafkaFuncoes.publicar(TOPICO, TipoEvento.ENERGY_PRODUCTION_UPDATED, null, dados);
}

public void publicarConsumoAtualizado(BigDecimal consumoKwh) {
    Map<String, Object> dados = new HashMap<>();
    dados.put("consumoKwh", consumoKwh);

    kafkaFuncoes.publicar(TOPICO, TipoEvento.ENERGY_CONSUMPTION_UPDATED, null, dados);
}


    
   
}
