/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ao.ucan.consumernode.service;

import lombok.RequiredArgsConstructor;
import java.math.BigDecimal;
import ao.ucan.consumernode.dto.SituaoEnergeticaResponseDTO;
import ao.ucan.consumernode.model.SituacaoEnergetica;
import ao.ucan.consumernode.config.AppPropertiesConfig;
import ao.ucan.consumernode.dto.TodosDevicesNodeResponseDTO;
import ao.ucan.consumernode.event.DispositivoAlteradoEvent;
import ao.ucan.consumernode.model.EstadoDisp;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
/**
 *
 * @author pradopc
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class BalancoService 
{
    private final DisConsumoService disConsumoService;
    private final DisProducaoService disProducaoService;
    private final DisStorageService disStorageService;
    private final AppPropertiesConfig appPropriedades;
    private final KafkaConsService kafkaConsService;
    
    @EventListener
    public void aoAlterarDispositivo(DispositivoAlteradoEvent event)
    {
        try {
            if (event.tipo() == DispositivoAlteradoEvent.TipoDispositivoAlterado.STORAGE) 
            {
                publicarStorageUpdate();
            }
            else
            {
                publicarEstadoEnergetico();
            }
        } catch (Exception e) 
        {
            log.error("Falha ao publicar evento Kafka após alteração de dispositivo no node {}",
                    appPropriedades.getNodeId(), e);
        }
    }
    
    public SituaoEnergeticaResponseDTO balancoAtualNode() {
        BigDecimal producao = disProducaoService.getProducaoAtual();
        BigDecimal consumo = disConsumoService.getConsumoAtual();
        BigDecimal balanco = producao.subtract(consumo);

        SituacaoEnergetica situacao = SituacaoEnergetica.EQUILIBRIO;
        if (balanco.signum() > 0) situacao = SituacaoEnergetica.EXCEDENTE;
        if (balanco.signum() < 0) situacao = SituacaoEnergetica.DEFICE;

        // NOVO: decomposição do défice por prioridade
        Map<Integer, BigDecimal> deficitByPriority = new TreeMap<>();
        if (situacao == SituacaoEnergetica.DEFICE) {
            deficitByPriority = calcularDeficitPorPrioridade();
        }

        return SituaoEnergeticaResponseDTO.builder()
            .nodeId(appPropriedades.getNodeId())
            .producaoKwh(producao)
            .consumoKwh(consumo)
            .balanco(balanco)
            .situacaoEnergetica(situacao)
            .qtdExcedentekwh(balanco.signum() > 0 ? balanco : BigDecimal.ZERO)
            .qtdDeficitKwh(balanco.signum() < 0 ? balanco.negate() : BigDecimal.ZERO)
            .deficitPorPrioridade(deficitByPriority)
            .energiaDisponivelBatKwh(disStorageService.calcularAllEnergyDisp())
            .espacoDisponivelBatKwh(disStorageService.calcularAllEspaceDisp())
            .potenciaMaxCarga(disStorageService.calcularPotenciaMaxCarga())
            .potenciaMaxDescarga(disStorageService.calcularPotenciaMaxDescarga())
            .build();
    }
    
        private Map<Integer, BigDecimal> calcularDeficitPorPrioridade() {
        LocalTime agora = LocalTime.now();
        Map<Integer, BigDecimal> resultado = new TreeMap<>();

        disConsumoService.getAllDevices().stream()
            .filter(d -> d.getEstado() == EstadoDisp.ACTIVO)
            .filter(d -> dentroDoPerfil(agora, d.getPerfilUtilInicio(), d.getPerfilUtilFim()))
            .forEach(d -> resultado.merge(
                d.getPrioridade(), d.getPotencia(), BigDecimal::add));

        return resultado;
    }
        
        private boolean dentroDoPerfil(LocalTime agora, LocalTime inicio, LocalTime fim) {
        if (inicio == null || fim == null) return true;
        if (inicio.equals(fim)) return true;
        if (inicio.isBefore(fim)) {
            return !agora.isBefore(inicio) && !agora.isAfter(fim);
        }
        return !agora.isBefore(inicio) || !agora.isAfter(fim);
    }
    
    public SituacaoEnergetica situacaoEnergetica()
    {
        BigDecimal balanco = balancoAtualNode().getBalanco();
        
        if (balanco.compareTo(BigDecimal.ZERO) > 0) return SituacaoEnergetica.EXCEDENTE;
        if (balanco.compareTo(BigDecimal.ZERO) < 0) return SituacaoEnergetica.DEFICE;
        
        return SituacaoEnergetica.EQUILIBRIO;
    }
    
    public TodosDevicesNodeResponseDTO getAllDevices()
    {
        return TodosDevicesNodeResponseDTO.builder()
                .consumoDevices(disConsumoService.getAllDevices())
                .producaoDevices(disProducaoService.getAllDevices())
                .storageDevices(disStorageService.getAllDevices())
                .build();
    }
    
    //kafka
    @Scheduled(fixedRate = 5000)
    public void hearbeat()
    {
        kafkaConsService.publicarHeartBeat();
    }
    
    public void publicarEstadoEnergetico()
    {
        SituaoEnergeticaResponseDTO balanco = balancoAtualNode();
        
        if (balanco.getSituacaoEnergetica() == SituacaoEnergetica.EXCEDENTE) 
        {
            kafkaConsService.publicarExcedente(balanco);
        }
        else if(balanco.getSituacaoEnergetica() == SituacaoEnergetica.DEFICE)
        {
            kafkaConsService.publicarDeficit(balanco);
        }
    }
    
    public void publicarStorageUpdate()
    {
        SituaoEnergeticaResponseDTO balanco = balancoAtualNode();
        kafkaConsService.publicarStorageActualizacao(balanco);
    }
   
   
}
