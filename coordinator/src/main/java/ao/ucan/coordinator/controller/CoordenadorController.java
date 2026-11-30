/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ao.ucan.coordinator.controller;

import ao.ucan.coordinator.model.EstadoNode;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ao.ucan.coordinator.service.CoordenadorService;
import java.math.BigDecimal;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
/**
 *
 * @author pradopc
 */
@RestController
@RequestMapping("/api/coordinator")
public class CoordenadorController 
{
    private final CoordenadorService coordenadorService;
    
    public CoordenadorController(CoordenadorService coordenadorService)
    {
        this.coordenadorService = coordenadorService;
    }
    
    @PostMapping("/simular")
    public EstadoNode simular(@RequestBody EstadoNode estado) {
        coordenadorService.registarOuActualizar(estado);
        return estado;
    }

    @GetMapping
    public Map<String, EstadoNode> todos() {
        return coordenadorService.todosNodes();
    }
    
    @GetMapping("/somaExcedentes")
    public Map<String, BigDecimal> totalExc() 
    {
        return Map.of(
            "totalExcedenteKwh", coordenadorService.totalQtdExcedente()
        );
    }
    
    @GetMapping("/somaDeficit")
    public Map<String, BigDecimal> totalDef() 
    {
        return Map.of(
            "totalQtdDeficit", coordenadorService.totalQtdDeficit()
        );
    }
    
    @GetMapping("/somaEnergiaDisp")
    public Map<String, BigDecimal> totalEnergDisp() 
    {
        return Map.of(
            "totalEnergiaDisp", coordenadorService.totalEnergiaDisponivel()
        );
    }
    
    @GetMapping("/somaEspacoDisp")
    public Map<String, BigDecimal> totalEspacDisp() 
    {
        return Map.of(
            "totalEspacoDisp", coordenadorService.totalEspacoDisponivel()
        );
    }
}
