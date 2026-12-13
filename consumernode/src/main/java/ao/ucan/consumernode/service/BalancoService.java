/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ao.ucan.consumernode.service;

import lombok.RequiredArgsConstructor;
import java.math.BigDecimal;
import ao.ucan.consumernode.dto.SituacaoEnergeticaResponseDTO;
import ao.ucan.consumernode.model.SituacaoEnergetica;
import ao.ucan.consumernode.config.AppPropertiesConfig;
import ao.ucan.consumernode.dto.DisConsumoResponseDTO;
import ao.ucan.consumernode.dto.TodosDevicesNodeResponseDTO;
import ao.ucan.consumernode.event.DispositivoAlteradoEvent;
import ao.ucan.consumernode.model.DisConsumo;
import ao.ucan.consumernode.model.EstadoConsumo;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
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
public void aoAlterarDispositivo(DispositivoAlteradoEvent event) {
    try {
        switch (event.tipo()) {
            case PRODUCAO -> {
                BigDecimal producao = disProducaoService.getProducaoAtualKwh(appPropriedades.getIntervaloHoras());
                kafkaConsService.publicarProducaoAtualizada(producao);
                publicarEstadoEnergetico();
            }
            case CONSUMO -> {
                BigDecimal consumo = disConsumoService.getConsumoAtualKwh(appPropriedades.getIntervaloHoras());
                kafkaConsService.publicarConsumoAtualizado(consumo);
                publicarEstadoEnergetico();
            }
            case STORAGE -> {
                publicarStorageUpdate();
                publicarEstadoEnergetico();
            }
        }
    } catch (Exception e) {
        log.error("Falha ao publicar evento Kafka após alteração de dispositivo no node {}",
                appPropriedades.getNodeId(), e);
    }
}
    
    
    
    public SituacaoEnergeticaResponseDTO balancoAtualNode() {
    BigDecimal intervalo = appPropriedades.getIntervaloHoras();
    BigDecimal producaoKwh = disProducaoService.getProducaoAtualKwh(intervalo);
    BigDecimal consumoKwh = disConsumoService.getConsumoAtualKwh(intervalo);
    BigDecimal balancoKwh = producaoKwh.subtract(consumoKwh);

    BigDecimal energiaDisponivelBat = disStorageService.calcularAllEnergyDisp();
    BigDecimal espacoDisponivelBat = disStorageService.calcularAllEspaceDisp();
    BigDecimal potenciaMaxCarga = disStorageService.calcularPotenciaMaxCarga();
    BigDecimal potenciaMaxDescarga = disStorageService.calcularPotenciaMaxDescarga();

    // Carga necessária: excedente limitado pelo espaço e pela potência de carga no intervalo
    BigDecimal cargaNecessaria = balancoKwh.signum() > 0
        ? balancoKwh.min(espacoDisponivelBat).min(potenciaMaxCarga.multiply(intervalo))
        : BigDecimal.ZERO;

    // Descarga necessária: défice limitado pela energia acima da reserva e pela potência de descarga no intervalo
    BigDecimal descargaNecessaria = balancoKwh.signum() < 0
        ? balancoKwh.negate().min(energiaDisponivelBat).min(potenciaMaxDescarga.multiply(intervalo))
        : BigDecimal.ZERO;

    SituacaoEnergetica situacao = SituacaoEnergetica.EQUILIBRIO;
    if (balancoKwh.signum() > 0) situacao = SituacaoEnergetica.EXCEDENTE;
    if (balancoKwh.signum() < 0) situacao = SituacaoEnergetica.DEFICE;

    BigDecimal deficitReal = balancoKwh.signum() < 0 ? balancoKwh.negate() : BigDecimal.ZERO;
    Map<Integer, BigDecimal> deficitByPriority = new TreeMap<>();
    if (situacao == SituacaoEnergetica.DEFICE) {
        deficitByPriority = calcularDeficitPorPrioridade(deficitReal);
    }

    return new SituacaoEnergeticaResponseDTO(
        appPropriedades.getNodeId(),
        producaoKwh,
        consumoKwh,
        balancoKwh,
        situacao,
        balancoKwh.signum() > 0 ? balancoKwh : BigDecimal.ZERO,
        deficitReal,
        deficitByPriority,
        energiaDisponivelBat,
        espacoDisponivelBat,
        potenciaMaxCarga,
        potenciaMaxDescarga,
        cargaNecessaria,       // ← NOVO
        descargaNecessaria    // ← NOVO
    );
}
    
        private Map<Integer, BigDecimal> calcularDeficitPorPrioridade(BigDecimal deficitReal) {
        if (deficitReal.signum() <= 0) return new TreeMap<>();

        LocalTime agora = LocalTime.now();
        BigDecimal restante = deficitReal;
        Map<Integer, BigDecimal> resultado = new TreeMap<>();

        // O défice recai primeiro nos dispositivos menos importantes (5 antes de 1)
        List<DisConsumoResponseDTO> dispositivos = disConsumoService.getAllDevices().stream()
            .filter(d -> d.estado() == EstadoConsumo.LIGADO || d.estado() == EstadoConsumo.LIGADO)
            .filter(d -> dentroDoPerfil(agora, d.perfilUtilInicio(), d.perfilUtilFim()))
            .sorted(Comparator.comparing(DisConsumoResponseDTO::prioridade).reversed())
            .toList();

        for (DisConsumoResponseDTO d : dispositivos) {
            if (restante.signum() <= 0) break;
            BigDecimal contribuicao = d.potencia()
                .multiply(appPropriedades.getIntervaloHoras())
                .min(restante);
            resultado.merge(d.prioridade(), contribuicao, BigDecimal::add);
            restante = restante.subtract(contribuicao);
        }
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
        BigDecimal balanco = balancoAtualNode().balanco();
        
        if (balanco.compareTo(BigDecimal.ZERO) > 0) return SituacaoEnergetica.EXCEDENTE;
        if (balanco.compareTo(BigDecimal.ZERO) < 0) return SituacaoEnergetica.DEFICE;
        
        return SituacaoEnergetica.EQUILIBRIO;
    }
    
    public TodosDevicesNodeResponseDTO getAllDevices()
    {
        return new TodosDevicesNodeResponseDTO(
    disConsumoService.getAllDevices(),
    disProducaoService.getAllDevices(),
    disStorageService.getAllDevices()
);
    }
    
    //kafka
    @Scheduled(fixedRate = 5000)
    public void hearbeat()
    {
        kafkaConsService.publicarHeartBeat();
    }
    
    private String ultimoBalanco;

    @Scheduled(fixedRate = 15000)
    public void reavaliarPerfis() {
        SituacaoEnergeticaResponseDTO b = balancoAtualNode();
        String actual = b.producaoKwh() + "|" + b.consumoKwh() + "|" + b.deficitPorPrioridade();
        if (!actual.equals(ultimoBalanco)) {
            ultimoBalanco = actual;
            publicarEstadoEnergetico();
        }
    }
    
    public synchronized void publicarEstadoEnergetico() {
    SituacaoEnergeticaResponseDTO balanco = balancoAtualNode();

    switch (balanco.situacaoEnergetica()) {
        case EXCEDENTE -> kafkaConsService.publicarExcedente(balanco);
        case DEFICE -> kafkaConsService.publicarDeficit(balanco);
        case EQUILIBRIO -> kafkaConsService.publicarEquilibrio(balanco);   // ← NOVO
    }
}
    
    public synchronized void publicarStorageUpdate()
    {
        SituacaoEnergeticaResponseDTO balanco = balancoAtualNode();
        kafkaConsService.publicarStorageActualizacao(balanco);
    }
   
   
}
