package com.example.bankcards.dto;

import com.example.bankcards.entity.Card;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CardDto {
    private Long id;
    private String maskedCardNumber;
    private String cardHolder;
    private LocalDate expiryDate;
    private Card.CardStatus status;
    private String statusDisplayName;
    private BigDecimal balance;
    private String ownerName;
    private Long ownerId;
    private LocalDateTime createdAt;
    private boolean isExpired;
    private boolean isActive;
}