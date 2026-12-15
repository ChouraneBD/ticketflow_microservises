package com.ticketflow.booking_service.repositorys;
import com.ticketflow.booking_service.entities.ProcessedMessage;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ProcessedMessageRepository extends JpaRepository<ProcessedMessage,String>{}
