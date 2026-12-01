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
import ao.ucan.consumernode.dto.DispEstadoRequestDTO;
import ao.ucan.consumernode.dto.DispEstadoResponseDTO;
import java.util.List;
import java.util.Optional;
import ao.ucan.consumernode.config.AppPropertiesConfig;
import ao.ucan.consumernode.model.EstadoDisp;
import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.Comparator;
import org.springframework.context.ApplicationEventPublisher;
import ao.ucan.consumernode.event.DispositivoAlteradoEvent;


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
       modelConsumo.setNome(dto.getNome());
       modelConsumo.setPotencia(dto.getPotencia());
       modelConsumo.setPrioridade(dto.getPrioridade());
       modelConsumo.setPerfilUtilInicio(dto.getPerfilUtilInicio());
       modelConsumo.setPerfilUtilFim(dto.getPerfilUtilFim());
       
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
        Optional<DisConsumo> dispositivo = repository.findById(id);
       
        
        if (dispositivo.isEmpty()) return null;
        
       DisConsumo dispositivoObtido = dispositivo.get();
        
       dispositivoObtido.setNome(dto.getNome());
       dispositivoObtido.setPotencia(dto.getPotencia());
       dispositivoObtido.setPrioridade(dto.getPrioridade());
       dispositivoObtido.setPerfilUtilInicio(dto.getPerfilUtilInicio());
       dispositivoObtido.setPerfilUtilFim(dto.getPerfilUtilFim());
        
       
        
        repository.save(dispositivoObtido);
        
        publisher.publishEvent(new DispositivoAlteradoEvent(appProp.getNodeId(), DispositivoAlteradoEvent.TipoDispositivoAlterado.CONSUMO));

        
        return new DisConsumoResponseDTO(dispositivoObtido.getId(), dispositivoObtido.getNodeId(), dispositivoObtido.getNome(),
        dispositivoObtido.getPotencia(), dispositivoObtido.getEstado(), dispositivoObtido.getPrioridade(), dispositivoObtido.getPerfilUtilInicio(),
        dispositivoObtido.getPerfilUtilFim());
    }
    
    
    
    public DispEstadoResponseDTO alterarEstado(String id, DispEstadoRequestDTO dto)
    {
        Optional<DisConsumo> dispositivo = repository.findById(id);
       
        
        if (dispositivo.isEmpty()) return null;
        
        DisConsumo dispositivoObtido = dispositivo.get();
        
        dispositivoObtido.setEstado(dto.getEstado());
        
        repository.save(dispositivoObtido);
               
        publisher.publishEvent(new DispositivoAlteradoEvent(appProp.getNodeId(), DispositivoAlteradoEvent.TipoDispositivoAlterado.CONSUMO));

        
        return new DispEstadoResponseDTO(dispositivoObtido.getId(), dispositivoObtido.getNodeId(), dispositivoObtido.getNome(), 
                dispositivoObtido.getEstado());

    }
    
    public DisConsumoResponseDTO getById(String id)
    {
        Optional<DisConsumo> disById = repository.findById(id);
        if (disById.isEmpty()) return null;
        
        DisConsumo dispositivoObtido = disById.get();
        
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
    
    
    public BigDecimal getConsumoAtual() {
    BigDecimal consumoAtual = BigDecimal.ZERO;
    LocalTime agora = LocalTime.now();

    for (DisConsumo dispositivo : repository.findAll()) {
        if (dispositivo.getEstado() == EstadoDisp.LIGADO
            && dentroDoPerfil(agora, dispositivo.getPerfilUtilInicio(),
                              dispositivo.getPerfilUtilFim())) {
            consumoAtual = consumoAtual.add(dispositivo.getPotencia());
        }
    }
    return consumoAtual;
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
                .filter(device -> device.getEstado() == EstadoDisp.LIGADO)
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
    
    
    public DispEstadoResponseDTO desligarDevice(String id)
    {
        Optional<DisConsumo> device = repository.findById(id);
        if (device.isEmpty()) return null;
        
        DisConsumo deviceConsumo = device.get();
        
        deviceConsumo.setEstado(EstadoDisp.DESLIGADO);
        
        repository.save(deviceConsumo);
        publisher.publishEvent(new DispositivoAlteradoEvent(appProp.getNodeId(), DispositivoAlteradoEvent.TipoDispositivoAlterado.CONSUMO));

        
        return new DispEstadoResponseDTO(deviceConsumo.getId(), deviceConsumo.getNodeId(), deviceConsumo.getNome(), deviceConsumo.getEstado());
        
    }
    
    
    
}
