package com.xanxs.config_api.dto.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class DestinationMappingResponse {
    private Long id;
    private String fieldName;
    private String targetColumn;
    private Integer orderIndex;
}
