/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ao.ucan.consumernode.model;

import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.mapping.Document;

@Data 
@NoArgsConstructor 
@AllArgsConstructor
@Document(collection = "tb_node_info")
public class NodeInfo {
    @Id private String nodeId;        // um único documento por nó
    private String nomeNode;
    private Integer porta;
    @LastModifiedDate private Instant updatedAt;
}
