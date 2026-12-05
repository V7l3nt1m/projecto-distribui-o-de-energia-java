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
    private static final BigDecimal INTERVALO_HORAS = BigDecimal.ONE;   // 1 hora
    /*
    Porquê 1 hora? Porque o heartbeat é a cada 5s, mas o balanço é calculado em intervalos de 
    1 hora (para os valores serem comparáveis). Se quiseres, podes usar 15 minutos (0.25 horas) ou outro intervalo.
    */
    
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
    
    public SituacaoEnergeticaResponseDTO balancoAtualNode() {
     BigDecimal producaoKwh = disProducaoService.getProducaoAtualKwh(INTERVALO_HORAS);
    BigDecimal consumoKwh = disConsumoService.getConsumoAtualKwh(INTERVALO_HORAS);
    BigDecimal balancoKwh = producaoKwh.subtract(consumoKwh);

    SituacaoEnergetica situacao = SituacaoEnergetica.EQUILIBRIO;
    if (balancoKwh.signum() > 0) situacao = SituacaoEnergetica.EXCEDENTE;
    if (balancoKwh.signum() < 0) situacao = SituacaoEnergetica.DEFICE;

    // Défice real = consumo - produção (positivo)
    BigDecimal deficitReal = balancoKwh.signum() < 0 ? balancoKwh.negate() : BigDecimal.ZERO;

    // Decomposição do défice por prioridade (só se houver défice)
    Map<Integer, BigDecimal> deficitByPriority = new TreeMap<>();
    if (situacao == SituacaoEnergetica.DEFICE) {
        deficitByPriority = calcularDeficitPorPrioridade(deficitReal);   // ← passa o défice real
    }

    return new SituacaoEnergeticaResponseDTO(
            appPropriedades.getNodeId(),
            producaoKwh,
            consumoKwh,
            balancoKwh,
            situacao,
            balancoKwh.signum() > 0 ? balancoKwh : BigDecimal.ZERO,
            deficitReal,                                    // ← usa deficitReal em vez de balanco.negate()
            deficitByPriority,
            disStorageService.calcularAllEnergyDisp(),
            disStorageService.calcularAllEspaceDisp(),
            disStorageService.calcularPotenciaMaxCarga(),
            disStorageService.calcularPotenciaMaxDescarga()
    );
}
    
        private Map<Integer, BigDecimal> calcularDeficitPorPrioridade(BigDecimal deficitReal) {
    if (deficitReal.signum() <= 0) return new TreeMap<>();

    LocalTime agora = LocalTime.now();
    BigDecimal restante = deficitReal;
    Map<Integer, BigDecimal> resultado = new TreeMap<>();

    // Dispositivos de consumo ligados, dentro do perfil, ordenados por prioridade
    List<DisConsumoResponseDTO> dispositivos = disConsumoService.getAllDevices().stream()
    .filter(d -> d.estado() == EstadoConsumo.LIGADO)
    .filter(d -> dentroDoPerfil(agora, d.perfilUtilInicio(), d.perfilUtilFim()))
    .sorted(Comparator.comparing(DisConsumoResponseDTO::prioridade))
    .toList();

    for (DisConsumoResponseDTO d : dispositivos) {
        if (restante.signum() <= 0) break;

        BigDecimal contribuicao = d.potencia().min(restante);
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
    
    public void publicarEstadoEnergetico() {
    SituacaoEnergeticaResponseDTO balanco = balancoAtualNode();

    switch (balanco.situacaoEnergetica()) {
        case EXCEDENTE -> kafkaConsService.publicarExcedente(balanco);
        case DEFICE -> kafkaConsService.publicarDeficit(balanco);
        case EQUILIBRIO -> kafkaConsService.publicarEquilibrio(balanco);   // ← NOVO
    }
}
    
    public void publicarStorageUpdate()
    {
        SituacaoEnergeticaResponseDTO balanco = balancoAtualNode();
        kafkaConsService.publicarStorageActualizacao(balanco);
    }
   
   
}
