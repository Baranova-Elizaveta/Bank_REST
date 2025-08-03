package com.example.bankcards.repository;

import com.example.bankcards.entity.Transfer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface TransferRepository extends JpaRepository<Transfer, Long> {

    @Query("SELECT t FROM Transfer t WHERE t.fromCard.owner.id = :userId OR t.toCard.owner.id = :userId ORDER BY t.createdAt DESC")
    Page<Transfer> findByUserTransfers(@Param("userId") Long userId, Pageable pageable);

    @Query("SELECT t FROM Transfer t WHERE t.fromCard.id = :cardId OR t.toCard.id = :cardId ORDER BY t.createdAt DESC")
    Page<Transfer> findByCardId(@Param("cardId") Long cardId, Pageable pageable);

    @Query("SELECT t FROM Transfer t WHERE t.status = :status AND t.createdAt BETWEEN :startDate AND :endDate")
    List<Transfer> findByStatusAndDateRange(
            @Param("status") Transfer.TransferStatus status,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );

    @Query("SELECT COUNT(t) FROM Transfer t WHERE t.fromCard.owner.id = :userId OR t.toCard.owner.id = :userId")
    long countByUserId(@Param("userId") Long userId);
}
