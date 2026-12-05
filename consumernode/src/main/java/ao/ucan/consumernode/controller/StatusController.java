/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ao.ucan.consumernode.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ao.ucan.consumernode.config.AppPropertiesConfig;
import ao.ucan.consumernode.dto.SituacaoEnergeticaResponseDTO;
import ao.ucan.consumernode.dto.TodosDevicesNodeResponseDTO;
import ao.ucan.consumernode.service.BalancoService;

/**
 *
 * @author pradopc
 */
@RestController
@RequestMapping("/api/consumernode")
public class StatusController 
{
    private final AppPropertiesConfig appProp;
    private final Integer serverPort;
    private final BalancoService balancoService;
    
    public StatusController(BalancoService balancoService,
            AppPropertiesConfig appProp,
            @Value("${server.port}") Integer serverPort)
    {
        this.balancoService = balancoService;
        this.appProp = appProp;
        this.serverPort = serverPort;
    }
    
    @Value("${server.port}")
    private Integer ServerPort;
    
    @GetMapping("/status")
    public String status()
    {
        return "Consumer Node :"+ServerPort+" NodeId -> "+appProp.getNodeId();
    }
    
    @GetMapping("/balanco")
    public SituacaoEnergeticaResponseDTO balancoEnergetico()
    {
        return balancoService.balancoAtualNode();
    }
    
    @GetMapping("/getAll")
    public TodosDevicesNodeResponseDTO getAllDevicesNode()
    {
        return balancoService.getAllDevices();
    }
}
