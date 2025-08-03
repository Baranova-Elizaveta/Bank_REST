package com.example.bankcards.dto;

import com.example.bankcards.entity.Card;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CardFilterDto {
    private Card.CardStatus status;
    private String cardHolder;
    private BigDecimal minBalance;
    private BigDecimal maxBalance;
}