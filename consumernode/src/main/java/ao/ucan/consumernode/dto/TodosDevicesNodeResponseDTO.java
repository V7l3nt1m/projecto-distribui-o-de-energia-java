/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ao.ucan.consumernode.dto;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 *
 * @author pradopc
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TodosDevicesNodeResponseDTO 
{
    private List<DisConsumoResponseDTO> consumoDevices;
    private List<DisProducaoResponseDTO> producaoDevices;
    private List<DisStorageResponseDTO> storageDevices;    
}
