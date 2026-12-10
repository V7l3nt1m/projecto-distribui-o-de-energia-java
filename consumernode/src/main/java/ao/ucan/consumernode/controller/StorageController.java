package ao.ucan.consumernode.controller;

import ao.ucan.consumernode.dto.DisStorageRequestDTO;
import ao.ucan.consumernode.dto.DisStorageResponseDTO;
import ao.ucan.consumernode.dto.DispStorageEstadoRequestDTO;
import ao.ucan.consumernode.dto.DispStorageEstadoResponseDTO;
import ao.ucan.consumernode.exception.RecursoNaoEncontradoException;
import ao.ucan.consumernode.service.DisStorageService;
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
@RequestMapping("/api/storagedevice")
public class StorageController {

    private final DisStorageService service;

    public StorageController(DisStorageService service) {
        this.service = service;
    }

    @GetMapping
    public List<DisStorageResponseDTO> findAll() {
        return service.getAllDevices();
    }

    @GetMapping("/{id}")
    public ResponseEntity<DisStorageResponseDTO> buscarPorId(@PathVariable String id) {
        return ResponseEntity.ok(service.getById(id));
    }

    @PostMapping("/create")
    public ResponseEntity<DisStorageResponseDTO> save(
            @Valid @RequestBody DisStorageRequestDTO dto) {

        DisStorageResponseDTO resposta = service.salvar(dto);

        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/storagedevice/{id}")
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
                "Dispositivo de armazenamento não encontrado: " + id
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<DisStorageResponseDTO> actualizarById(
            @PathVariable String id,
            @Valid @RequestBody DisStorageRequestDTO dto) {

        return ResponseEntity.ok(service.actualizarById(id, dto));
    }

    @PatchMapping("/estado/{id}")
    public ResponseEntity<DispStorageEstadoResponseDTO> alterarEstado(
            @PathVariable String id,
            @Valid @RequestBody DispStorageEstadoRequestDTO dto) {

        return ResponseEntity.ok(service.alterarEstado(id, dto));
    }
}