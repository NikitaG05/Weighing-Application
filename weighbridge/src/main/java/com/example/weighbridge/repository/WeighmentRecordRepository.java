
package com.example.weighbridge.repository;

import com.example.weighbridge.model.WeighmentRecord;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface WeighmentRecordRepository
        extends JpaRepository<WeighmentRecord, Long> {

    Optional<WeighmentRecord>
    findBySiteIdAndSourceTransactionId(
            Long siteId,
            Integer sourceTransactionId
    );

    boolean existsBySiteIdAndSourceTransactionId(
            Long siteId,
            Integer sourceTransactionId
    );

    List<WeighmentRecord> findBySiteIdOrderByTicketDateDesc(
            Long siteId
    );

    List<WeighmentRecord>
        findBySiteIdAndDeletedFalseAndCloudHiddenFalseOrderByTicketDateDesc(
                Long siteId
        );

   @Query("SELECT w FROM WeighmentRecord w WHERE w.siteId = :siteId AND w.completed = true AND w.deleted = false AND w.cloudHidden = false AND (w.status IS NULL OR TRIM(w.status) = '' OR UPPER(TRIM(w.status)) = 'COMPLETED') ORDER BY w.ticketDate DESC")
    List<WeighmentRecord> findBySiteIdAndCompletedTrueAndDeletedFalseAndCloudHiddenFalseOrderByTicketDateDesc(@Param("siteId") Long siteId);

        @Query("SELECT w FROM WeighmentRecord w WHERE w.completed = true AND w.deleted = false AND w.cloudHidden = false AND (w.status IS NULL OR TRIM(w.status) = '' OR UPPER(TRIM(w.status)) = 'COMPLETED') ORDER BY w.ticketDate DESC")
    List<WeighmentRecord> findByCompletedTrueAndDeletedFalseAndCloudHiddenFalseOrderByTicketDateDesc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT w
        FROM WeighmentRecord w
        WHERE w.siteId = :siteId
          AND w.sourceTransactionId = :sourceTransactionId
        """)
    Optional<WeighmentRecord>
    findForUpdate(
            @Param("siteId") Long siteId,
            @Param("sourceTransactionId")
            Integer sourceTransactionId
    );


    boolean existsBySiteIdAndTicketNoAndSourceTransactionIdNot(Long siteId, String ticketNo, Integer sourceTransactionId);
}
