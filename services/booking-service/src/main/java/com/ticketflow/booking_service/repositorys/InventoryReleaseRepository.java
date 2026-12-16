package com.ticketflow.booking_service.repositorys;
import com.ticketflow.booking_service.entities.InventoryReleaseTask;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
public interface InventoryReleaseRepository extends JpaRepository<InventoryReleaseTask,String>{
 List<InventoryReleaseTask> findByCompletedAtIsNullOrderByCreatedAtAsc(Pageable pageable);
}
