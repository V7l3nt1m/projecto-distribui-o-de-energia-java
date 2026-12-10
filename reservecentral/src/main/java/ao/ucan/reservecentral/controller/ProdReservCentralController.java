package ao.ucan.reservecentral.controller;

import ao.ucan.reservecentral.dto.EnergiaDispResponseDTO;
import ao.ucan.reservecentral.dto.ProdReservCentralRequestDTO;
import ao.ucan.reservecentral.dto.ProdReservCentralResponseDTO;
import ao.ucan.reservecentral.service.ProdReservCentrService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/api/central")
public class ProdReservCentralController {

    private final ProdReservCentrService service;
    
    public ProdReservCentralController(ProdReservCentrService service)
    {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<ProdReservCentralResponseDTO> salvar(@Valid @RequestBody ProdReservCentralRequestDTO dto) 
    {
        return ResponseEntity.ok(service.salvar(dto));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProdReservCentralResponseDTO> actualizarbyId(@PathVariable String id,
            @Valid @RequestBody ProdReservCentralRequestDTO dto) 
    {
        ProdReservCentralResponseDTO resp = service.actualizarById(id, dto);
        
        if (resp == null) return ResponseEntity.notFound().build();
        
        return ResponseEntity.ok(resp);
    }

    @GetMapping
    public ResponseEntity<ProdReservCentralResponseDTO> dadosCentral()
    {
        ProdReservCentralResponseDTO resp = service.dadosCentral();
        if (resp == null) return ResponseEntity.notFound().build();   // base vazia
        return ResponseEntity.ok(resp);
    }
    
    @GetMapping("/energia")
    public ResponseEntity<EnergiaDispResponseDTO> energiaDisponivell() 
    {
        EnergiaDispResponseDTO resp = service.energiaDisponivel();
        
        return ResponseEntity.ok(resp);
    }
}