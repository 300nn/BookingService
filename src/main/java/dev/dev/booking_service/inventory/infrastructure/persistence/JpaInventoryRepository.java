package dev.dev.booking_service.inventory.infrastructure.persistence;

import dev.dev.booking_service.inventory.domain.Inventory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface JpaInventoryRepository extends JpaRepository<Inventory, Long> {

}
