package com.example.bankcards.service;

import com.example.bankcards.dto.TransferDto;
import com.example.bankcards.entity.Transfer;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TransferMapper {

    private final EncryptionService encryptionService;

    public TransferDto toDto(Transfer transfer) {
        String fromCardDecrypted = encryptionService.decrypt(transfer.getFromCard().getEncryptedCardNumber());
        String toCardDecrypted = encryptionService.decrypt(transfer.getToCard().getEncryptedCardNumber());

        return TransferDto.builder()
                .id(transfer.getId())
                .fromCardId(transfer.getFromCard().getId())
                .fromCardMasked(encryptionService.maskCardNumber(fromCardDecrypted))
                .toCardId(transfer.getToCard().getId())
                .toCardMasked(encryptionService.maskCardNumber(toCardDecrypted))
                .amount(transfer.getAmount())
                .description(transfer.getDescription())
                .status(transfer.getStatus())
                .statusDisplayName(transfer.getStatus().getDisplayName())
                .createdAt(transfer.getCreatedAt())
                .processedAt(transfer.getProcessedAt())
                .failureReason(transfer.getFailureReason())
                .build();
    }
}