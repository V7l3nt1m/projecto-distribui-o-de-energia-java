/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ao.ucan.consumernode.controller;

import ao.ucan.consumernode.dto.DisProducaoRequestDTO;
import ao.ucan.consumernode.dto.DisProducaoResponseDTO;
import ao.ucan.consumernode.dto.DispEstadoRequestDTO;
import ao.ucan.consumernode.dto.DispEstadoResponseDTO;
import ao.ucan.consumernode.service.DisProducaoService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 *
 * @author pradopc
 */
@RestController
@RequestMapping("/api/producaodevice")
public class ProducaoController 
{
    private final DisProducaoService service;
    
    public ProducaoController(DisProducaoService service)
    {
        this.service = service;
    }
    
    @GetMapping
    public List<DisProducaoResponseDTO> findAll()
    {
        return service.getAllDevices();
    }
    
    @GetMapping("/node/{id}")
    public List<DisProducaoResponseDTO> findByNodeId(@PathVariable String id)
    {
        return service.getAllDevByNodeId(id);
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<DisProducaoResponseDTO> buscarPorId(@PathVariable String id)
    {
        DisProducaoResponseDTO deviceResponse = service.getById(id);
        
        return ResponseEntity.ok(deviceResponse);
    }
    
    @PostMapping("/create")
    public ResponseEntity<DisProducaoResponseDTO> save(@Valid @RequestBody DisProducaoRequestDTO dto)
    {
        DisProducaoResponseDTO resposta = service.salvar(dto);
        
        return ResponseEntity.status(HttpStatus.OK).body(resposta);
    }
    
    @DeleteMapping("/{id}")
    public ResponseEntity<DisProducaoResponseDTO> removeDeviceId(@PathVariable String id)
    {
        Boolean resposta = service.removerDisp(id);
        
        if (resposta) return ResponseEntity.noContent().build();
        
        return ResponseEntity.notFound().build();
    }
    
    @PutMapping("/{id}")
    public ResponseEntity<DisProducaoResponseDTO> actualizarById(@PathVariable String id, @Valid @RequestBody DisProducaoRequestDTO dto)
    {
        DisProducaoResponseDTO actualizado = service.actualizarById(id, dto);
        
        if(actualizado == null) return ResponseEntity.notFound().build();
        
        return ResponseEntity.status(HttpStatus.OK).body(actualizado);
    }
    
    @PatchMapping("/estado/{id}")
    public ResponseEntity<DispEstadoResponseDTO> alterarEstado(@PathVariable String id, @Valid @RequestBody DispEstadoRequestDTO dto)
    {
        DispEstadoResponseDTO respostaDto = service.alterarEstado(id, dto);
        
        if(respostaDto == null) return ResponseEntity.notFound().build();
        
        return ResponseEntity.status(HttpStatus.OK).body(respostaDto);
    }
}