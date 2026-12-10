package ao.ucan.consumernode.controller;

import ao.ucan.consumernode.dto.DisProducaoRequestDTO;
import ao.ucan.consumernode.dto.DisProducaoResponseDTO;
import ao.ucan.consumernode.dto.DispProducaoEstadoRequestDTO;
import ao.ucan.consumernode.dto.DispProducaoEstadoResponseDTO;
import ao.ucan.consumernode.exception.RecursoNaoEncontradoException;
import ao.ucan.consumernode.service.DisProducaoService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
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

@RestController
@RequestMapping("/api/producaodevice")
public class ProducaoController {

    private final DisProducaoService service;

    public ProducaoController(DisProducaoService service) {
        this.service = service;
    }

    @GetMapping
    public List<DisProducaoResponseDTO> findAll() {
        return service.getAllDevices();
    }

    @GetMapping("/{id}")
    public ResponseEntity<DisProducaoResponseDTO> buscarPorId(@PathVariable String id) {
        return ResponseEntity.ok(service.getById(id));
    }

    @PostMapping("/create")
    public ResponseEntity<DisProducaoResponseDTO> save(
            @Valid @RequestBody DisProducaoRequestDTO dto) {

        DisProducaoResponseDTO resposta = service.salvar(dto);

        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/producaodevice/{id}")
                .buildAndExpand(resposta.id())
                .toUri();

        return ResponseEntity.created(location).body(resposta);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> removeDeviceId(@PathVariable String id) {

        Boolean resposta = service.removerDisp(id);

        if (resposta) {
            return ResponseEntity.noContent().build();
        }

        throw new RecursoNaoEncontradoException(
                "Dispositivo de produção não encontrado: " + id
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<DisProducaoResponseDTO> actualizarById(
            @PathVariable String id,
            @Valid @RequestBody DisProducaoRequestDTO dto) {

        return ResponseEntity.ok(service.actualizarById(id, dto));
    }

    @PatchMapping("/estado/{id}")
    public ResponseEntity<DispProducaoEstadoResponseDTO> alterarEstado(
            @PathVariable String id,
            @Valid @RequestBody DispProducaoEstadoRequestDTO dto) {

        return ResponseEntity.ok(service.alterarEstado(id, dto));
    }
}