package com.ticketflow.bookingservice.repos;

import com.ticketflow.bookingservice.entities.Inventory;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InventoryRepo extends JpaRepository<Inventory, Long> {

    List<Inventory> findByEventIdOrderByTicketTierId(Long eventId);

    Optional<Inventory> findByEventIdAndTicketTierId(Long eventId, Long ticketTierId);

    @Modifying
    @Query(value = """
            INSERT INTO ticketflow_booking_inventory (event_id, ticket_tier_id, total_quantity, reserved_quantity, sold_quantity, version)
            VALUES (:eventId, :tierId, :quantity, 0, 0, 0)
            ON CONFLICT (event_id, ticket_tier_id) DO NOTHING
            """, nativeQuery = true)
    void createIfMissing(Long eventId, Long tierId, int quantity);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select inventory from Inventory inventory where inventory.eventId = :eventId "
            + "and inventory.ticketTierId = :ticketTierId")
    Optional<Inventory> findLockedByEventIdAndTicketTierId(
            @Param("eventId") Long eventId, @Param("ticketTierId") Long ticketTierId);

    @Modifying
    @Query("update Inventory inventory set inventory.reservedQuantity = inventory.reservedQuantity + :quantity, "
            + "inventory.version = inventory.version + 1 "
            + "where inventory.eventId = :eventId and inventory.ticketTierId = :ticketTierId "
            + "and inventory.totalQuantity - inventory.reservedQuantity - inventory.soldQuantity >= :quantity")
    int reserve(@Param("eventId") Long eventId, @Param("ticketTierId") Long ticketTierId,
                @Param("quantity") int quantity);

    @Modifying
    @Query("update Inventory inventory set inventory.reservedQuantity = inventory.reservedQuantity - :quantity, "
            + "inventory.version = inventory.version + 1 "
            + "where inventory.eventId = :eventId and inventory.ticketTierId = :ticketTierId "
            + "and inventory.reservedQuantity >= :quantity")
    int release(@Param("eventId") Long eventId, @Param("ticketTierId") Long ticketTierId,
                @Param("quantity") int quantity);

    @Modifying
    @Query("update Inventory inventory set inventory.reservedQuantity = inventory.reservedQuantity - :quantity, "
            + "inventory.soldQuantity = inventory.soldQuantity + :quantity, "
            + "inventory.version = inventory.version + 1 "
            + "where inventory.eventId = :eventId and inventory.ticketTierId = :ticketTierId "
            + "and inventory.reservedQuantity >= :quantity")
    int confirm(@Param("eventId") Long eventId, @Param("ticketTierId") Long ticketTierId,
                @Param("quantity") int quantity);

    @Modifying
    @Query("update Inventory inventory set inventory.soldQuantity = inventory.soldQuantity - :quantity, "
            + "inventory.version = inventory.version + 1 "
            + "where inventory.eventId = :eventId and inventory.ticketTierId = :ticketTierId "
            + "and inventory.soldQuantity >= :quantity")
    int releaseSold(Long eventId, Long ticketTierId, int quantity);
}
