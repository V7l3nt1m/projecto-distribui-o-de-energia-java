/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ao.ucan.consumernode.controller;

import ao.ucan.consumernode.dto.DisStorageRequestDTO;
import ao.ucan.consumernode.dto.DisStorageResponseDTO;
import ao.ucan.consumernode.dto.DispStorageEstadoRequestDTO;
import ao.ucan.consumernode.dto.DispStorageEstadoResponseDTO;
import ao.ucan.consumernode.service.DisStorageService;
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
@RequestMapping("/api/storagedevice")
public class StorageController 
{
    private final DisStorageService service;
    
    public StorageController(DisStorageService service)
    {
        this.service = service;
    }
    
    @GetMapping
    public List<DisStorageResponseDTO> findAll()
    {
        return service.getAllDevices();
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<DisStorageResponseDTO> buscarPorId(@PathVariable String id)
    {
        DisStorageResponseDTO deviceResponse = service.getById(id);
        
        return ResponseEntity.ok(deviceResponse);
    }
    
    @PostMapping("/create")
    public ResponseEntity<DisStorageResponseDTO> save(@Valid @RequestBody DisStorageRequestDTO dto)
    {
        DisStorageResponseDTO resposta = service.salvar(dto);
        
        return ResponseEntity.status(HttpStatus.OK).body(resposta);
    }
    
    @DeleteMapping("/{id}")
    public ResponseEntity<DisStorageResponseDTO> removeDeviceId(@PathVariable String id)
    {
        Boolean resposta = service.removerDisp(id);
        
        if (resposta) return ResponseEntity.noContent().build();
        
        return ResponseEntity.notFound().build();
    }
    
    @PutMapping("/{id}")
    public ResponseEntity<DisStorageResponseDTO> actualizarById(@PathVariable String id, @Valid @RequestBody DisStorageRequestDTO dto)
    {
        DisStorageResponseDTO actualizado = service.actualizarById(id, dto);
        
        if(actualizado == null) return ResponseEntity.notFound().build();
        
        return ResponseEntity.status(HttpStatus.OK).body(actualizado);
    }
    
    @PatchMapping("/estado/{id}")
    public ResponseEntity<DispStorageEstadoResponseDTO> alterarEstado(@PathVariable String id, @Valid @RequestBody DispStorageEstadoRequestDTO dto)
    {
        DispStorageEstadoResponseDTO resposta = service.alterarEstado(id, dto);
        
        if(resposta == null) return ResponseEntity.notFound().build();
        
        return ResponseEntity.status(HttpStatus.OK).body(resposta);
    }
}