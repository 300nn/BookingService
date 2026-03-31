package dev.dev.booking_service.inventory.infrastructure.persistence;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;


/**
 * Нужен для атомарных операций с БД, которые не поддерживаются JPA (например, блокировки строк для предотвращения гонок при бронировании)
 * Реализует операции:
 * - reserve - атомарно резервирует определенное количество единиц товара, без блокировки, одной операцией
 * - release - освобождает резервацию, увеличивая доступное количество товара, атомарно, без блокировки, одной операцией
 * - confirm - подтверждает резервацию, уменьшая общее количество товара, атомарно, без блокировки, одной операцией
 */

@Repository
@RequiredArgsConstructor
public class JdbcInventoryRepository {
    private final JdbcTemplate jdbcTemplate;

    public boolean reserve(Long resourceId, int quantity) {
        String sql = """
                update inventory
                set reserved_quantity = reserved_quantity + ?,
                    updated_at = now()
                where resource_id = ?
                  and total_quantity - reserved_quantity - confirmed_quantity >= ?
                """;
        int rowsAffected = jdbcTemplate.update(sql, quantity, resourceId, quantity);
        return rowsAffected == 1;
    }

    public boolean release(Long resourceId, int quantity) {
        String sql = """
                update inventory
                set reserved_quantity = reserved_quantity - ?,
                    updated_at = now()
                where resource_id = ?
                  and reserved_quantity >= ?
                """;
        int rowsAffected = jdbcTemplate.update(sql, quantity, resourceId, quantity);
        return rowsAffected == 1;
    }

    public boolean confirm(Long resourceId, int quantity) {
        String sql = """
                update inventory
                set confirmed_quantity = confirmed_quantity + ?,
                    reserved_quantity = reserved_quantity - ?,
                    updated_at = now()
                where resource_id = ?
                  and reserved_quantity >= ?
                
                """;
        int rowsAffected = jdbcTemplate.update(sql, quantity, quantity, resourceId, quantity);
        return rowsAffected == 1;
    }
}
