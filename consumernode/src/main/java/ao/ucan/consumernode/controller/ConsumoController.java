        /*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ao.ucan.consumernode.controller;
import ao.ucan.consumernode.dto.DisConsumoRequestDTO;
import ao.ucan.consumernode.dto.DisConsumoResponseDTO;
import ao.ucan.consumernode.dto.DispConsumoEstadoRequestDTO;
import ao.ucan.consumernode.dto.DispConsumoEstadoResponseDTO;
import ao.ucan.consumernode.exception.RecursoNaoEncontradoException;
import ao.ucan.consumernode.service.DisConsumoService;
import jakarta.validation.Valid;
import java.net.URI;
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
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;


/**
 *
 * @author pradopc
 */
@RestController
@RequestMapping("/api/consumodevice")
public class ConsumoController
{
    private final DisConsumoService service;

    public ConsumoController(DisConsumoService service) { this.service = service; }

    @GetMapping
    public List<DisConsumoResponseDTO> findAll() { return service.getAllDevices(); }

    @GetMapping("/{id}")
    public ResponseEntity<DisConsumoResponseDTO> buscarPorId(@PathVariable String id)
    {
        return ResponseEntity.ok(service.getById(id)); // lança 404 sozinho agora
    }

    @PostMapping("/create")
    public ResponseEntity<DisConsumoResponseDTO> save(@Valid @RequestBody DisConsumoRequestDTO dto)
    {
        DisConsumoResponseDTO resposta = service.salvar(dto);
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/consumodevice/{id}")
                .buildAndExpand(resposta.id())
                .toUri();
        return ResponseEntity.created(location).body(resposta);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> removeDeviceId(@PathVariable String id)
    {
        Boolean resposta = service.removerDisp(id);
        if (resposta) return ResponseEntity.noContent().build();
        throw new RecursoNaoEncontradoException("Dispositivo de consumo não encontrado: " + id);
    }

    @PutMapping("/{id}")
    public ResponseEntity<DisConsumoResponseDTO> actualizarById(@PathVariable String id, @Valid @RequestBody DisConsumoRequestDTO dto)
    {
        return ResponseEntity.ok(service.actualizarById(id, dto));
    }

    @PatchMapping("/estado/{id}")
    public ResponseEntity<DispConsumoEstadoResponseDTO> alterarEstado(@PathVariable String id, @Valid @RequestBody DispConsumoEstadoRequestDTO dto)
    {
        return ResponseEntity.ok(service.alterarEstado(id, dto));
    }
}
