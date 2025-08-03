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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransferServiceTest {

    @Mock
    private TransferRepository transferRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CardService cardService;

    @Mock
    private TransferMapper transferMapper;

    @InjectMocks
    private TransferService transferService;

    private User testUser;
    private Card fromCard;
    private Card toCard;
    private TransferCreateDto transferCreateDto;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id(1L)
                .username("testuser")
                .build();

        fromCard = Card.builder()
                .id(1L)
                .balance(BigDecimal.valueOf(1000))
                .status(Card.CardStatus.ACTIVE)
                .expiryDate(LocalDate.now().plusYears(3))
                .owner(testUser)
                .build();

        toCard = Card.builder()
                .id(2L)
                .balance(BigDecimal.valueOf(500))
                .status(Card.CardStatus.ACTIVE)
                .expiryDate(LocalDate.now().plusYears(3))
                .owner(testUser)
                .build();

        transferCreateDto = TransferCreateDto.builder()
                .fromCardId(1L)
                .toCardId(2L)
                .amount(BigDecimal.valueOf(100))
                .description("Test transfer")
                .build();
    }

    @Test
    void createTransfer_ShouldCreateTransferSuccessfully() {
        when(userRepository.findByUsername("testuser")).thenReturn(java.util.Optional.of(testUser));
        when(cardService.findCardByIdAndOwner(1L, testUser)).thenReturn(fromCard);
        when(cardService.findCardByIdAndOwner(2L, testUser)).thenReturn(toCard);
        when(transferRepository.save(any(Transfer.class))).thenReturn(new Transfer());
        when(transferMapper.toDto(any(Transfer.class))).thenReturn(new TransferDto());

        TransferDto result = transferService.createTransfer(transferCreateDto, "testuser");

        assertNotNull(result);
        verify(transferRepository, times(2)).save(any(Transfer.class));
    }

    @Test
    void createTransfer_WhenInsufficientFunds_ShouldThrowException() {
        fromCard.setBalance(BigDecimal.valueOf(50));

        when(userRepository.findByUsername("testuser")).thenReturn(java.util.Optional.of(testUser));
        when(cardService.findCardByIdAndOwner(1L, testUser)).thenReturn(fromCard);
        when(cardService.findCardByIdAndOwner(2L, testUser)).thenReturn(toCard);

        assertThrows(InsufficientFundsException.class,
                () -> transferService.createTransfer(transferCreateDto, "testuser"));
    }

    @Test
    void createTransfer_WhenSameCard_ShouldThrowException() {
        transferCreateDto.setToCardId(1L);

        when(userRepository.findByUsername("testuser")).thenReturn(java.util.Optional.of(testUser));
        when(cardService.findCardByIdAndOwner(1L, testUser)).thenReturn(fromCard);

        assertThrows(InvalidTransferException.class,
                () -> transferService.createTransfer(transferCreateDto, "testuser"));
    }
}
