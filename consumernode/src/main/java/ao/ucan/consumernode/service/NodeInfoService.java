/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ao.ucan.consumernode.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ao.ucan.consumernode.model.NodeInfo;
import ao.ucan.consumernode.repository.NodeInfoRepository;

/**
 *
 * @author pradopc
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class NodeInfoService
{
    private final NodeInfoRepository repository;
    
    public NodeInfo getNodeInfo()
    {
        return repository.findAll().getFirst();
    }
}
