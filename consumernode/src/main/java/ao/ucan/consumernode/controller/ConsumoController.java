/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ao.ucan.consumernode.controller;
import ao.ucan.consumernode.dto.DisConsumoRequestDTO;
import ao.ucan.consumernode.dto.DisConsumoResponseDTO;
import ao.ucan.consumernode.dto.DiscConsumoEstadoRequestDTO;
import ao.ucan.consumernode.dto.DiscConsumoEstadoResponseDTO;
import ao.ucan.consumernode.service.DisConsumoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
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
    
    @PostMapping
    public ResponseEntity<DisConsumoResponseDTO> save(@Valid @RequestBody DisConsumoRequestDTO dto)
    {
        DisConsumoResponseDTO resposta = service.salvar(dto);
        
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(resposta);
    }
    
}
