package dev.dev.booking_service.catalog;

import dev.dev.booking_service.catalog.domain.Resource;
import dev.dev.booking_service.catalog.domain.ResourceStatus;
import dev.dev.booking_service.catalog.domain.ResourceType;
import dev.dev.booking_service.catalog.infrastructure.persistence.JpaResourceRepository;
import dev.dev.booking_service.common.utils.TimeProvider;
import dev.dev.booking_service.inventory.domain.Inventory;
import dev.dev.booking_service.inventory.infrastructure.persistence.JpaInventoryRepository;
import dev.dev.booking_service.support.BaseIntegrationTest;
import lombok.extern.log4j.Log4j2;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Log4j2
class ResourceControllerIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JpaResourceRepository resourceJpaRepository;

    @Autowired
    private JpaInventoryRepository inventoryJpaRepository;

    @Autowired
    private TimeProvider timeProvider;

    @BeforeEach
    void cleanUpBefore() {
        log.info("Cleaning database before ResourcesController test");
        inventoryJpaRepository.deleteAll();
        resourceJpaRepository.deleteAll();
    }

    @AfterEach
    void cleanUpAfter() {
        log.info("Cleaning database after ResourcesController test");
        inventoryJpaRepository.deleteAll();
        resourceJpaRepository.deleteAll();
    }

    @Test
    void getResources_shouldReturnOnlyPublishedResources() throws Exception {
        prepareResourceWithInventory("RES-PUBLISHED-1", ResourceStatus.PUBLISHED, 10, 2, 1);
        prepareResourceWithInventory("RES-PUBLISHED-2", ResourceStatus.PUBLISHED, 10, 0, 0);
        prepareResourceWithInventory("RES-DRAFT-1", ResourceStatus.DRAFT, 10, 0, 0);

        mockMvc.perform(get("/api/v1/resources"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void getResource_shouldReturn200() throws Exception {
        Long resourceId = prepareResourceWithInventory("RES-GET-1", ResourceStatus.PUBLISHED, 10, 0, 0);

        mockMvc.perform(get("/api/v1/resources/{id}", resourceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(resourceId))
                .andExpect(jsonPath("$.status").value("PUBLISHED"));
    }

    @Test
    void getResource_shouldReturn404_whenMissing() throws Exception {
        mockMvc.perform(get("/api/v1/resources/{id}", 999999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void getAvailability_shouldReturn200AndAvailabilityData() throws Exception {
        Long resourceId = prepareResourceWithInventory("RES-AVAIL-1", ResourceStatus.PUBLISHED, 10, 3, 2);

        mockMvc.perform(get("/api/v1/resources/{id}/availability", resourceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resourceId").value(resourceId))
                .andExpect(jsonPath("$.totalQuantity").value(10))
                .andExpect(jsonPath("$.reservedQuantity").value(3))
                .andExpect(jsonPath("$.confirmedQuantity").value(2))
                .andExpect(jsonPath("$.availableQuantity").value(5));
    }

    @Test
    void getAvailability_shouldReturn404_whenResourceMissing() throws Exception {
        mockMvc.perform(get("/api/v1/resources/{id}/availability", 999999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    private Long prepareResourceWithInventory(
            String code,
            ResourceStatus status,
            int totalQuantity,
            int reservedQuantity,
            int confirmedQuantity
    ) {
        OffsetDateTime now = timeProvider.now();

        Resource resource = new Resource(
                code,
                "Catalog API Test Resource " + code,
                ResourceType.FLIGHT,
                status,
                now.plusDays(1),
                now
        );
        Resource savedResource = resourceJpaRepository.saveAndFlush(resource);

        Inventory inventory = new Inventory(
                savedResource.getId(),
                totalQuantity,
                reservedQuantity,
                confirmedQuantity,
                now,
                now
        );
        inventoryJpaRepository.saveAndFlush(inventory);

        return savedResource.getId();
    }
}
