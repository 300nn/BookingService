package dev.dev.booking_service.catalog.infrastructure.mapper;

import dev.dev.booking_service.catalog.api.dto.ResourceResponse;
import dev.dev.booking_service.catalog.domain.Resource;
import lombok.experimental.UtilityClass;

@UtilityClass
public class ResourceApiMapper {
        public static ResourceResponse toResourceResponse(Resource resource) {
            return new ResourceResponse(
                    resource.getId(),
                    resource.getCode(),
                    resource.getName(),
                    resource.getType().name(),
                    resource.getStatus().name(),
                    resource.getStartTime()
                    );
        }
}
