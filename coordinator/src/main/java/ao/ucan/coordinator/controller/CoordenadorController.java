package ao.ucan.coordinator.controller;

import ao.ucan.coordinator.dto.ResultadoGlobalDTO;
import ao.ucan.coordinator.model.AlocacaoHistorico;
import ao.ucan.coordinator.model.EstadoNode;
import ao.ucan.coordinator.service.AllocationService;
import ao.ucan.coordinator.service.CoordenadorService;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/coordinator")
public class CoordenadorController
{
    private final CoordenadorService coordenadorService;
    private final AllocationService allocationService;

    public CoordenadorController(CoordenadorService coordenadorService, AllocationService allocationService)
    {
        this.coordenadorService = coordenadorService;
        this.allocationService = allocationService;
    }

    @GetMapping
    public Map<String, EstadoNode> todos() { return coordenadorService.todosNodes(); }

    /** Só leitura: último resultado calculado. Sem efeitos colaterais. */
    @GetMapping("/alocacao")
    public ResultadoGlobalDTO alocacao() { return allocationService.ultimoResultado(); }

    /** Pede um recálculo (assíncrono, com debounce). */
    @PostMapping("/alocacao/recalcular")
    public ResponseEntity<Map<String, String>> recalcular() {
        allocationService.solicitarAlocacao();
        return ResponseEntity.accepted().body(Map.of("estado", "recalculo-agendado"));
    }

    @GetMapping("/somaExcedentes")
    public Map<String, BigDecimal> totalExc() {
        return Map.of("totalExcedenteKwh", coordenadorService.totalQtdExcedente());
    }

    @GetMapping("/somaDeficit")
    public Map<String, BigDecimal> totalDef() {
        return Map.of("totalQtdDeficit", coordenadorService.totalQtdDeficit());
    }

    @GetMapping("/somaEnergiaDisp")
    public Map<String, BigDecimal> totalEnergDisp() {
        return Map.of("totalEnergiaDisp", coordenadorService.totalEnergiaDisponivel());
    }

    @GetMapping("/somaEspacoDisp")
    public Map<String, BigDecimal> totalEspacDisp() {
        return Map.of("totalEspacoDisp", coordenadorService.totalEspacoDisponivel());
    }

    @GetMapping("/historico")
    public List<AlocacaoHistorico> historico() { return allocationService.historicoAll(); }
}