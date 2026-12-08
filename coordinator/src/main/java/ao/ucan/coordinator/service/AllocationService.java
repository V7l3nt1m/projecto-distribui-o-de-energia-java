package ao.ucan.coordinator.service;

import ao.ucan.coordinator.dto.ResultadoGlobalDTO;
import ao.ucan.coordinator.dto.ResultadoNodeDTO;
import ao.ucan.coordinator.model.AlocacaoHistorico;
import ao.ucan.coordinator.model.EstadoNode;
import ao.ucan.coordinator.repository.AlocacaoHistoricoRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class AllocationService {

    private final CoordenadorService coordenadorService;
    private final RequisicaoService requestService;
    private final KafkaProdService kafkaProdService;
    private final AlocacaoHistoricoRepository historicoRepository;

    // Evita que chamadas reactivas (disparadas por cada evento Kafka) e o
    // scheduler corram em cima umas das outras em menos de 1s.
    private final AtomicLong ultimaExecucaoMs = new AtomicLong(0);
    private static final long INTERVALO_MINIMO_MS = 1000;

    public synchronized ResultadoGlobalDTO alocar() {
        long agora = System.currentTimeMillis();
        long ultima = ultimaExecucaoMs.get();
        if (agora - ultima < INTERVALO_MINIMO_MS) {
            log.debug("Alocação ignorada (executada há menos de {} ms)", INTERVALO_MINIMO_MS);
            return new ResultadoGlobalDTO(List.of(), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                    coordenadorService.totalQtdExcedente());
        }
        ultimaExecucaoMs.set(agora);

        BigDecimal excedenteDisponivel = coordenadorService.totalQtdExcedente();
        Map<String, Map<Integer, BigDecimal>> deficitPorNode = coordenadorService.deficitPorNoEPrioridade();

        List<ResultadoNodeDTO> resultados = new ArrayList<>();
        BigDecimal totalSatisfeito = BigDecimal.ZERO;
        BigDecimal totalNaoSatisfeito = BigDecimal.ZERO;
        BigDecimal totalPedidoCentral = BigDecimal.ZERO;

        for (int prioridade = 1; prioridade <= 5; prioridade++) {
            for (Map.Entry<String, Map<Integer, BigDecimal>> entry : deficitPorNode.entrySet()) {
                String nodeId = entry.getKey();
                Map<Integer, BigDecimal> deficits = entry.getValue();
                BigDecimal deficit = deficits.getOrDefault(prioridade, BigDecimal.ZERO);

                if (deficit.compareTo(BigDecimal.ZERO) <= 0) continue;

                BigDecimal restante = deficit;

                BigDecimal energiaExcedente = excedenteDisponivel.min(restante);
                excedenteDisponivel = excedenteDisponivel.subtract(energiaExcedente);
                restante = restante.subtract(energiaExcedente);

                BigDecimal bateriaDoNo = coordenadorService.energiaDisponivelBatPorNode(nodeId);
                BigDecimal energiaBateria = bateriaDoNo.min(restante);
                if (energiaBateria.signum() > 0) {
                    kafkaProdService.publicarInstrucaoDescarga(nodeId, energiaBateria);
                    restante = restante.subtract(energiaBateria);
                }

                BigDecimal satisfeito = deficit.subtract(restante);
                boolean pedidoPendente = restante.compareTo(BigDecimal.ZERO) > 0;

                if (pedidoPendente) {
                    requestService.pedirACentral(nodeId, restante, prioridade);
                    totalPedidoCentral = totalPedidoCentral.add(restante);
                }

                resultados.add(new ResultadoNodeDTO(nodeId, prioridade, deficit, satisfeito, restante, pedidoPendente));
                totalSatisfeito = totalSatisfeito.add(satisfeito);
                totalNaoSatisfeito = totalNaoSatisfeito.add(restante);
            }
        }

        BigDecimal totalCarregado = BigDecimal.ZERO;
        if (excedenteDisponivel.signum() > 0) {
            for (EstadoNode node : coordenadorService.todosNodes().values()) {
                if (Boolean.TRUE.equals(node.getVivo())
                    && node.getCargaNecessariaKwh().signum() > 0
                    && excedenteDisponivel.signum() > 0) {

                    BigDecimal carga = excedenteDisponivel.min(node.getCargaNecessariaKwh());
                    kafkaProdService.publicarInstrucaoCarga(node.getNodeId(), carga);
                    excedenteDisponivel = excedenteDisponivel.subtract(carga);
                    totalCarregado = totalCarregado.add(carga);
                }
            }
        }

        for (ResultadoNodeDTO r : resultados) {
            kafkaProdService.publicarAlocacaoConfirmada(
                r.nodeId(), r.satisfeitoKwh(), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, r.naoSatisfeitoKwh()
            );
        }

        ResultadoGlobalDTO resultadoGlobal = new ResultadoGlobalDTO(
            resultados, totalSatisfeito, totalNaoSatisfeito, totalPedidoCentral, excedenteDisponivel
        );

        boolean houveActividade = totalSatisfeito.signum() > 0
            || totalNaoSatisfeito.signum() > 0
            || totalPedidoCentral.signum() > 0
            || totalCarregado.signum() > 0;

        if (houveActividade) {
            registarHistorico(resultadoGlobal, totalCarregado);
        }

        return resultadoGlobal;
    }

    private void registarHistorico(ResultadoGlobalDTO resultado, BigDecimal totalCarregado) {
        try {
            AlocacaoHistorico historico = AlocacaoHistorico.builder()
                .timestamp(Instant.now())
                .totalSatisfeitoKwh(resultado.totalSatisfeito())
                .totalNaoSatisfeitoKwh(resultado.totalNaoSatisfeito())
                .totalPedidoCentralKwh(resultado.totalPedidoCentral())
                .totalCarregadoKwh(totalCarregado)
                .excedenteSobranteKwh(resultado.excedenteSobrante())
                .resultadosPorNode(resultado.resultados())
                .build();

            historicoRepository.save(historico);
            log.info("Histórico de alocação registado: satisfeito={} | naoSatisfeito={} | pedidoCentral={} | carregado={}",
                    totalSatisfeito(resultado), resultado.totalNaoSatisfeito(), resultado.totalPedidoCentral(), totalCarregado);
        } catch (Exception e) {
            log.error("Falha ao registar histórico de alocação", e);
        }
    }

    private BigDecimal totalSatisfeito(ResultadoGlobalDTO r) { return r.totalSatisfeito(); }

    @Scheduled(fixedRate = 10000)
    public void executarAlocacao() {
        alocar();
    }
    
    public List<AlocacaoHistorico> historicoAll()
    {
        return historicoRepository.findTop50ByOrderByTimestampDesc();
    }
}