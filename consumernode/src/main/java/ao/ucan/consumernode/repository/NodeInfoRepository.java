/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ao.ucan.consumernode.repository;

import ao.ucan.consumernode.model.NodeInfo;
import org.springframework.data.mongodb.repository.MongoRepository;

/**
 *
 * @author pradopc
 */
public interface NodeInfoRepository extends MongoRepository<NodeInfo, Object>{
    
}
