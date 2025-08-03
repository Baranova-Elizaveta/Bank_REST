package com.example.bankcards.service;


import com.example.bankcards.dto.CardDto;
import com.example.bankcards.entity.Card;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CardMapper {

    private final EncryptionService encryptionService;

    public CardDto toDto(Card card) {
        String decryptedNumber = encryptionService.decrypt(card.getEncryptedCardNumber());
        String maskedNumber = encryptionService.maskCardNumber(decryptedNumber);

        return CardDto.builder()
                .id(card.getId())
                .maskedCardNumber(maskedNumber)
                .cardHolder(card.getCardHolder())
                .expiryDate(card.getExpiryDate())
                .status(card.getStatus())
                .statusDisplayName(card.getStatus().getDisplayName())
                .balance(card.getBalance())
                .ownerName(card.getOwner().getFullName())
                .ownerId(card.getOwner().getId())
                .createdAt(card.getCreatedAt())
                .isExpired(card.isExpired())
                .isActive(card.isActive())
                .build();
    }
}

