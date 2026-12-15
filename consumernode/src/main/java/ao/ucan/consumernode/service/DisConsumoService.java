/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ao.ucan.consumernode.service;

import ao.ucan.consumernode.repository.DisConsumoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ao.ucan.consumernode.model.DisConsumo;
import ao.ucan.consumernode.dto.DisConsumoRequestDTO;
import ao.ucan.consumernode.dto.DisConsumoResponseDTO;
import ao.ucan.consumernode.dto.DispConsumoEstadoRequestDTO;
import ao.ucan.consumernode.dto.DispConsumoEstadoResponseDTO;
import java.util.List;
import ao.ucan.consumernode.config.AppPropertiesConfig;
import ao.ucan.consumernode.model.EstadoConsumo;
import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.Comparator;
import org.springframework.context.ApplicationEventPublisher;
import ao.ucan.consumernode.event.DispositivoAlteradoEvent;
import ao.ucan.consumernode.exception.RecursoNaoEncontradoException;


/**
 *
 * @author pradopc
 */
@Service
@RequiredArgsConstructor
public class DisConsumoService 
{
    
    private final DisConsumoRepository repository;
    private final AppPropertiesConfig appProp;    
    private final ApplicationEventPublisher publisher;
    
    public DisConsumoResponseDTO salvar(DisConsumoRequestDTO dto)
    {
       DisConsumo modelConsumo = new DisConsumo();
       modelConsumo.setNodeId(appProp.getNodeId());
       modelConsumo.setNome(dto.nome());
       modelConsumo.setPotencia(dto.potencia());
       modelConsumo.setPrioridade(dto.prioridade());
       modelConsumo.setPerfilUtilInicio(dto.perfilUtilInicio());
       modelConsumo.setPerfilUtilFim(dto.perfilUtilFim());
       modelConsumo.setEstado(EstadoConsumo.DESLIGADO);
       
       DisConsumo consumoSalvo = repository.save(modelConsumo);
       
       publisher.publishEvent(new DispositivoAlteradoEvent(appProp.getNodeId(), DispositivoAlteradoEvent.TipoDispositivoAlterado.CONSUMO));
       
       
       
       return new DisConsumoResponseDTO(consumoSalvo.getId(), consumoSalvo.getNodeId(),
               consumoSalvo.getNome(),consumoSalvo.getPotencia(),
               consumoSalvo.getEstado(),consumoSalvo.getPrioridade(),
               consumoSalvo.getPerfilUtilInicio(), consumoSalvo.getPerfilUtilFim());
       
    }
    
    public Boolean removerDisp(String id)
    {
        Boolean dispExists = repository.existsById(id);
        
        if(dispExists)
        {
            repository.deleteById(id);
            publisher.publishEvent(new DispositivoAlteradoEvent(appProp.getNodeId(), DispositivoAlteradoEvent.TipoDispositivoAlterado.CONSUMO));
            return true;
        }
        
        return false;   
    }
    
    public DisConsumoResponseDTO actualizarById(String id, DisConsumoRequestDTO dto)
    {
        DisConsumo dispositivoObtido = repository.findById(id)
        .orElseThrow(() -> new RecursoNaoEncontradoException("Dispositivo de consumo não encontrado: " + id));
        
        
       dispositivoObtido.setNome(dto.nome());
       dispositivoObtido.setPotencia(dto.potencia());
       dispositivoObtido.setPrioridade(dto.prioridade());
       dispositivoObtido.setPerfilUtilInicio(dto.perfilUtilInicio());
       dispositivoObtido.setPerfilUtilFim(dto.perfilUtilFim());
        
       
        
        repository.save(dispositivoObtido);
        
        publisher.publishEvent(new DispositivoAlteradoEvent(appProp.getNodeId(), DispositivoAlteradoEvent.TipoDispositivoAlterado.CONSUMO));

        
        return new DisConsumoResponseDTO(dispositivoObtido.getId(), dispositivoObtido.getNodeId(), dispositivoObtido.getNome(),
        dispositivoObtido.getPotencia(), dispositivoObtido.getEstado(), dispositivoObtido.getPrioridade(), dispositivoObtido.getPerfilUtilInicio(),
        dispositivoObtido.getPerfilUtilFim());
    }
    
    
    
    public DispConsumoEstadoResponseDTO alterarEstado(String id, DispConsumoEstadoRequestDTO dto)
    {
        DisConsumo dispositivoObtido = repository.findById(id)
        .orElseThrow(() -> new RecursoNaoEncontradoException("Dispositivo de consumo não encontrado: " + id));
        
        dispositivoObtido.setEstado(dto.estado());
        
        repository.save(dispositivoObtido);
               
        publisher.publishEvent(new DispositivoAlteradoEvent(appProp.getNodeId(), DispositivoAlteradoEvent.TipoDispositivoAlterado.CONSUMO));

        
        return new DispConsumoEstadoResponseDTO(dispositivoObtido.getId(), dispositivoObtido.getNodeId(), dispositivoObtido.getNome(), 
                dispositivoObtido.getEstado());

    }
    
    public DisConsumoResponseDTO getById(String id)
    {
        DisConsumo dispositivoObtido = repository.findById(id)
        .orElseThrow(() -> new RecursoNaoEncontradoException("Dispositivo de consumo não encontrado: " + id));
        
        return new DisConsumoResponseDTO(dispositivoObtido.getId(), dispositivoObtido.getNodeId(), dispositivoObtido.getNome(),
        dispositivoObtido.getPotencia(), dispositivoObtido.getEstado(), dispositivoObtido.getPrioridade(), dispositivoObtido.getPerfilUtilInicio(),
        dispositivoObtido.getPerfilUtilFim());
    }
    
    
    public List<DisConsumoResponseDTO> getAllDevices()
    {
        List<DisConsumo> todosDevices = repository.findAll();
        
        return todosDevices.stream()
                .map(fnctn -> new DisConsumoResponseDTO(fnctn.getId(), fnctn.getNodeId(), fnctn.getNome(),
        fnctn.getPotencia(), fnctn.getEstado(), fnctn.getPrioridade(), fnctn.getPerfilUtilInicio(),
        fnctn.getPerfilUtilFim()))
                .toList();
    }
    
    
    public BigDecimal getConsumoAtualKwh(BigDecimal intervaloHoras) {
    BigDecimal consumoKwh = BigDecimal.ZERO;
    LocalTime agora = LocalTime.now();

    for (DisConsumo dispositivo : repository.findAll()) {
        if ((dispositivo.getEstado() == EstadoConsumo.LIGADO
                || dispositivo.getEstado() == EstadoConsumo.ACTIVO)
            && dentroDoPerfil(agora, dispositivo.getPerfilUtilInicio(), dispositivo.getPerfilUtilFim())) {
            // energia = potência × tempo
            BigDecimal energia = dispositivo.getPotencia().multiply(intervaloHoras);
            consumoKwh = consumoKwh.add(energia);
        }
    }
    return consumoKwh;
}
    
    private boolean dentroDoPerfil(LocalTime agora, LocalTime inicio, LocalTime fim) {
    if (inicio == null || fim == null) return true;
    if (inicio.equals(fim)) return true;
    if (inicio.isBefore(fim)) {
        return !agora.isBefore(inicio) && !agora.isAfter(fim);
    }
    return !agora.isBefore(inicio) || !agora.isAfter(fim);
}
    
    public List<DisConsumo> getAllDevOrdPrioridade() //uso interno, crescente
    {
        return repository.findAll()
                .stream()
                .sorted(Comparator.comparing(DisConsumo::getPrioridade))
                .toList();
    }
    
    public List<DisConsumo> listarDispositivosBaixaPrioridade() //uso interno
    {
        return repository.findAll()
                .stream()
                .filter(device -> device.getPrioridade() >= 4)
                .filter(device -> device.getEstado() == EstadoConsumo.LIGADO || device.getEstado() == EstadoConsumo.ACTIVO)
                .sorted(Comparator.comparing(DisConsumo::getPrioridade).reversed())
                .toList();
    }
    
    public BigDecimal calcularConsumoReduzivel()
    {
        List<DisConsumo> listaDevicesPrioridade = listarDispositivosBaixaPrioridade();
        BigDecimal somatorio = BigDecimal.ZERO;
        
        for (DisConsumo disConsumo : listaDevicesPrioridade) 
        {
            somatorio = somatorio.add(disConsumo.getPotencia());
            
        }
        
        return somatorio;
    }
    
    
    public DispConsumoEstadoResponseDTO desligarDevice(String id)
    {
        
        DisConsumo deviceConsumo = repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Dispositivo de consumo não encontrado: " + id));
        
        
        deviceConsumo.setEstado(EstadoConsumo.DESLIGADO);
        
        repository.save(deviceConsumo);
        publisher.publishEvent(new DispositivoAlteradoEvent(appProp.getNodeId(), DispositivoAlteradoEvent.TipoDispositivoAlterado.CONSUMO));

        
        return new DispConsumoEstadoResponseDTO(deviceConsumo.getId(), deviceConsumo.getNodeId(), deviceConsumo.getNome(), deviceConsumo.getEstado());
        
    }
    
    
    
}
