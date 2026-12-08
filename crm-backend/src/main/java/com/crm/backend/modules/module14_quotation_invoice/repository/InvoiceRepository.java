package com.crm.backend.modules.module14_quotation_invoice.repository;

import com.crm.backend.modules.module14_quotation_invoice.entity.Invoice;
import com.crm.backend.modules.module14_quotation_invoice.entity.InvoiceStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    boolean existsByInvoiceNumber(String invoiceNumber);

    @Query("""
            SELECT DISTINCT i FROM Invoice i
            LEFT JOIN FETCH i.quotation
            LEFT JOIN FETCH i.company
            LEFT JOIN FETCH i.deal
            LEFT JOIN FETCH i.createdBy
            LEFT JOIN FETCH i.items
            WHERE i.id = :id
            """)
    Optional<Invoice> findByIdWithDetails(@Param("id") Long id);

    @Query("""
            SELECT i FROM Invoice i
            WHERE i.status IN ('ISSUED', 'PARTIALLY_PAID')
              AND i.dueDate IS NOT NULL
              AND i.dueDate < :today
            """)
    List<Invoice> findOverdueInvoices(@Param("today") LocalDate today);

    @Query(
            value = """
                    SELECT i FROM Invoice i
                    LEFT JOIN FETCH i.quotation q
                    LEFT JOIN FETCH i.company c
                    LEFT JOIN FETCH i.deal d
                    LEFT JOIN FETCH i.createdBy cb
                    WHERE (:status IS NULL OR i.status = :status)
                      AND (:companyId IS NULL OR c.id = :companyId)
                      AND (:dealId IS NULL OR d.id = :dealId)
                      AND (:search IS NULL
                           OR LOWER(i.invoiceNumber) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%')))
                    """,
            countQuery = """
                    SELECT COUNT(i) FROM Invoice i
                    LEFT JOIN i.company c
                    LEFT JOIN i.deal d
                    WHERE (:status IS NULL OR i.status = :status)
                      AND (:companyId IS NULL OR c.id = :companyId)
                      AND (:dealId IS NULL OR d.id = :dealId)
                      AND (:search IS NULL
                           OR LOWER(i.invoiceNumber) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%')))
                    """
    )
    Page<Invoice> searchInvoices(
            @Param("search") String search,
            @Param("status") InvoiceStatus status,
            @Param("companyId") Long companyId,
            @Param("dealId") Long dealId,
            Pageable pageable
    );
}