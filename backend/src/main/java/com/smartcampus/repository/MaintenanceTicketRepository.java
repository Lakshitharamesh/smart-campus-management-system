package com.smartcampus.repository;

import com.smartcampus.entity.MaintenanceTicket;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MaintenanceTicketRepository extends JpaRepository<MaintenanceTicket, Long> {
    List<MaintenanceTicket> findAllByOrderByCreatedAtDesc();
}
