/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ao.ucan.consumernode.controller;
import ao.ucan.consumernode.dto.DisConsumoRequestDTO;
import ao.ucan.consumernode.dto.DisConsumoResponseDTO;
import ao.ucan.consumernode.dto.DispEstadoRequestDTO;
import ao.ucan.consumernode.dto.DispEstadoResponseDTO;
import ao.ucan.consumernode.service.DisConsumoService;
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
@RequestMapping("/api/consumodevice")
public class ConsumoController 
{
    private final DisConsumoService service;
    
    public ConsumoController(DisConsumoService service)
    {
        this.service = service;
    }
    
    @GetMapping
    public List<DisConsumoResponseDTO> findAll()
    {
        return service.getAllDevices();
    }
    
    @GetMapping("/node/{id}")
    public List<DisConsumoResponseDTO> findByNodeId(@PathVariable String id)
    {
        return service.getAllDevByNodeId(id);
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<DisConsumoResponseDTO> buscarPorId(@PathVariable String id)
    {
        DisConsumoResponseDTO deviceResponse = service.getById(id);
        
        return ResponseEntity.ok(deviceResponse);
    }
    
    @PostMapping("/create")
    public ResponseEntity<DisConsumoResponseDTO> save(@Valid @RequestBody DisConsumoRequestDTO dto)
    {
        DisConsumoResponseDTO resposta = service.salvar(dto);
        
        return ResponseEntity.status(HttpStatus.OK).body(resposta);
    }
    
    @DeleteMapping("/{id}")
    public ResponseEntity<DisConsumoResponseDTO> removeDeviceId(@PathVariable String id)
    {
        Boolean resposta = service.removerDisp(id);
        
        if (resposta) return ResponseEntity.noContent().build();
        
        return ResponseEntity.notFound().build();
    }
    
    @PutMapping("/{id}")
    public ResponseEntity<DisConsumoResponseDTO> actualizarById(@PathVariable String id, @Valid @RequestBody DisConsumoRequestDTO dto)
    {
        DisConsumoResponseDTO actualizado = service.actualizarById(id, dto);
        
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
