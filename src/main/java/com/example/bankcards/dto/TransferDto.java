package com.example.bankcards.dto;

import com.example.bankcards.entity.Transfer;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransferDto {
    private Long id;
    private Long fromCardId;
    private String fromCardMasked;
    private Long toCardId;
    private String toCardMasked;
    private BigDecimal amount;
    private String description;
    private Transfer.TransferStatus status;
    private String statusDisplayName;
    private LocalDateTime createdAt;
    private LocalDateTime processedAt;
    private String failureReason;
}

