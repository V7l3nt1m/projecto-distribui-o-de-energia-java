package ao.ucan.consumernode.dto;

import java.util.List;

public record TodosDevicesNodeResponseDTO(
    List<DisConsumoResponseDTO> consumoDevices,
    List<DisProducaoResponseDTO> producaoDevices,
    List<DisStorageResponseDTO> storageDevices
) {}