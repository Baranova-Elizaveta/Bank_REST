package com.example.bankcards.service;

import com.example.bankcards.dto.TransferCreateDto;
import com.example.bankcards.dto.TransferDto;
import com.example.bankcards.entity.Card;
import com.example.bankcards.entity.Transfer;
import com.example.bankcards.entity.User;
import com.example.bankcards.exception.InsufficientFundsException;
import com.example.bankcards.exception.InvalidTransferException;
import com.example.bankcards.repository.TransferRepository;
import com.example.bankcards.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional
public class TransferService {

    private final TransferRepository transferRepository;
    private final UserRepository userRepository;
    private final CardService cardService;
    private final TransferMapper transferMapper;

    public TransferDto createTransfer(TransferCreateDto createDto, String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Card fromCard = cardService.findCardByIdAndOwner(createDto.getFromCardId(), user);
        Card toCard = cardService.findCardByIdAndOwner(createDto.getToCardId(), user);

        validateTransfer(fromCard, toCard, createDto.getAmount());

        Transfer transfer = Transfer.builder()
                .fromCard(fromCard)
                .toCard(toCard)
                .amount(createDto.getAmount())
                .description(createDto.getDescription())
                .status(Transfer.TransferStatus.PENDING)
                .build();

        Transfer savedTransfer = transferRepository.save(transfer);

        try {
            executeTransfer(fromCard, toCard, createDto.getAmount());

            savedTransfer.setStatus(Transfer.TransferStatus.COMPLETED);
            savedTransfer.setProcessedAt(LocalDateTime.now());

            log.info("Transfer completed: {} -> {} amount: {}",
                    fromCard.getId(), toCard.getId(), createDto.getAmount());

        } catch (Exception e) {
            savedTransfer.setStatus(Transfer.TransferStatus.FAILED);
            savedTransfer.setFailureReason(e.getMessage());
            savedTransfer.setProcessedAt(LocalDateTime.now());

            log.error("Transfer failed: {} -> {} amount: {}, reason: {}",
                    fromCard.getId(), toCard.getId(), createDto.getAmount(), e.getMessage());

            throw new RuntimeException("Transfer failed: " + e.getMessage(), e);
        } finally {
            transferRepository.save(savedTransfer);
        }

        return transferMapper.toDto(savedTransfer);
    }

    @Transactional(readOnly = true)
    public Page<TransferDto> getUserTransfers(String username, Pageable pageable) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Page<Transfer> transfers = transferRepository.findByUserTransfers(user.getId(), pageable);
        return transfers.map(transferMapper::toDto);
    }

    @Transactional(readOnly = true)
    public TransferDto getTransferById(Long transferId, String username) {
        Transfer transfer = transferRepository.findById(transferId)
                .orElseThrow(() -> new RuntimeException("Transfer not found"));

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));

        boolean hasAccess = transfer.getFromCard().getOwner().equals(user) ||
                transfer.getToCard().getOwner().equals(user);

        if (!hasAccess && !user.getRole().equals(User.Role.ADMIN)) {
            throw new RuntimeException("Access denied to transfer");
        }

        return transferMapper.toDto(transfer);
    }

    private void validateTransfer(Card fromCard, Card toCard, BigDecimal amount) {
        if (fromCard.getId().equals(toCard.getId())) {
            throw new InvalidTransferException("Cannot transfer to the same card");
        }

        if (!fromCard.isActive()) {
            throw new InvalidTransferException("Source card is not active");
        }

        if (!toCard.isActive()) {
            throw new InvalidTransferException("Destination card is not active");
        }

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidTransferException("Transfer amount must be positive");
        }

        if (fromCard.getBalance().compareTo(amount) < 0) {
            throw new InsufficientFundsException("Insufficient funds on source card");
        }

        BigDecimal maxTransferAmount = new BigDecimal("100000");
        if (amount.compareTo(maxTransferAmount) > 0) {
            throw new InvalidTransferException("Transfer amount exceeds maximum limit");
        }
    }

    private void executeTransfer(Card fromCard, Card toCard, BigDecimal amount) {
        BigDecimal newFromBalance = fromCard.getBalance().subtract(amount);
        cardService.updateCardBalance(fromCard, newFromBalance);

        BigDecimal newToBalance = toCard.getBalance().add(amount);
        cardService.updateCardBalance(toCard, newToBalance);
    }
}