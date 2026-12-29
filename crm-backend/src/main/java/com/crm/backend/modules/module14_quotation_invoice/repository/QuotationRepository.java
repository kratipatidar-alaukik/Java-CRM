package com.crm.backend.modules.module14_quotation_invoice.repository;

import com.crm.backend.modules.module14_quotation_invoice.entity.Quotation;
import com.crm.backend.modules.module14_quotation_invoice.entity.QuotationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface QuotationRepository extends JpaRepository<Quotation, Long> {

    boolean existsByQuotationNumber(String quotationNumber);

    @Query("""
            SELECT DISTINCT q FROM Quotation q
            LEFT JOIN FETCH q.company
            LEFT JOIN FETCH q.deal
            LEFT JOIN FETCH q.createdBy
            LEFT JOIN FETCH q.items
            WHERE q.id = :id
            """)
    Optional<Quotation> findByIdWithDetails(@Param("id") Long id);

    @Query(
            value = """
                    SELECT q FROM Quotation q
                    LEFT JOIN FETCH q.company c
                    LEFT JOIN FETCH q.deal d
                    LEFT JOIN FETCH q.createdBy cb
                    WHERE (:status IS NULL OR q.status = :status)
                      AND (:companyId IS NULL OR c.id = :companyId)
                      AND (:dealId IS NULL OR d.id = :dealId)
                      AND (:search IS NULL
                           OR LOWER(q.quotationNumber) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%')))
                    """,
            countQuery = """
                    SELECT COUNT(q) FROM Quotation q
                    LEFT JOIN q.company c
                    LEFT JOIN q.deal d
                    WHERE (:status IS NULL OR q.status = :status)
                      AND (:companyId IS NULL OR c.id = :companyId)
                      AND (:dealId IS NULL OR d.id = :dealId)
                      AND (:search IS NULL
                           OR LOWER(q.quotationNumber) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%')))
                    """
    )
    Page<Quotation> searchQuotations(
            @Param("search") String search,
            @Param("status") QuotationStatus status,
            @Param("companyId") Long companyId,
            @Param("dealId") Long dealId,
            Pageable pageable
    );
}