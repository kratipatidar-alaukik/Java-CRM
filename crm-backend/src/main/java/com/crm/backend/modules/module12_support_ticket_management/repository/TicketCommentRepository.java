package com.crm.backend.modules.module12_support_ticket_management.repository;

import com.crm.backend.modules.module12_support_ticket_management.entity.TicketComment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TicketCommentRepository extends JpaRepository<TicketComment, Long> {

    Optional<TicketComment> findByIdAndTicketId(Long id, Long ticketId);
}