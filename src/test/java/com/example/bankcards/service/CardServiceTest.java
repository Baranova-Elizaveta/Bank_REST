package com.example.bankcards.service;

import com.example.bankcards.dto.CardCreateDto;
import com.example.bankcards.dto.CardDto;
import com.example.bankcards.entity.Card;
import com.example.bankcards.entity.User;
import com.example.bankcards.exception.CardNotFoundException;
import com.example.bankcards.repository.CardRepository;
import com.example.bankcards.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CardServiceTest {

    @Mock
    private CardRepository cardRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private EncryptionService encryptionService;

    @Mock
    private CardMapper cardMapper;

    @InjectMocks
    private CardService cardService;

    private User testUser;
    private Card testCard;
    private CardCreateDto cardCreateDto;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id(1L)
                .username("testuser")
                .firstName("Test")
                .lastName("User")
                .role(User.Role.USER)
                .build();

        testCard = Card.builder()
                .id(1L)
                .encryptedCardNumber("encrypted123")
                .cardHolder("Test User")
                .expiryDate(LocalDate.now().plusYears(3))
                .status(Card.CardStatus.ACTIVE)
                .balance(BigDecimal.valueOf(1000))
                .owner(testUser)
                .build();

        cardCreateDto = CardCreateDto.builder()
                .userId(1L)
                .cardHolder("Test User")
                .expiryDate(LocalDate.now().plusYears(3))
                .initialBalance(BigDecimal.valueOf(1000))
                .build();
    }

    @Test
    void createCard_ShouldCreateCardSuccessfully() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(encryptionService.encrypt(anyString())).thenReturn("encrypted123");
        when(cardRepository.save(any(Card.class))).thenReturn(testCard);
        when(cardMapper.toDto(testCard)).thenReturn(new CardDto());

        CardDto result = cardService.createCard(cardCreateDto);

        assertNotNull(result);
        verify(cardRepository).save(any(Card.class));
        verify(encryptionService).encrypt(anyString());
    }

    @Test
    void getCardById_WhenCardExists_ShouldReturnCard() {
        when(cardRepository.findById(1L)).thenReturn(Optional.of(testCard));
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
        when(cardMapper.toDto(testCard)).thenReturn(new CardDto());

        CardDto result = cardService.getCardById(1L, "testuser");

        assertNotNull(result);
        verify(cardRepository).findById(1L);
    }

    @Test
    void getCardById_WhenCardNotExists_ShouldThrowException() {
        when(cardRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(CardNotFoundException.class,
                () -> cardService.getCardById(1L, "testuser"));
    }

    @Test
    void blockCard_ShouldUpdateCardStatus() {
        when(cardRepository.findById(1L)).thenReturn(Optional.of(testCard));
        when(cardRepository.save(testCard)).thenReturn(testCard);
        when(cardMapper.toDto(testCard)).thenReturn(new CardDto());

        CardDto result = cardService.blockCard(1L);

        assertNotNull(result);
        assertEquals(Card.CardStatus.BLOCKED, testCard.getStatus());
        verify(cardRepository).save(testCard);
    }
}
