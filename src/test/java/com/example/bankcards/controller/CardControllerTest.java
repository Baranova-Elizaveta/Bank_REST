package com.example.bankcards.controller;

import com.example.bankcards.dto.CardCreateDto;
import com.example.bankcards.dto.CardDto;
import com.example.bankcards.dto.CardFilterDto;
import com.example.bankcards.entity.Card;
import com.example.bankcards.service.CardService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CardController.class)
class CardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CardService cardService;

    @Autowired
    private ObjectMapper objectMapper;

    private CardDto testCardDto;
    private CardCreateDto cardCreateDto;

    @BeforeEach
    void setUp() {
        testCardDto = CardDto.builder()
                .id(1L)
                .maskedCardNumber("**** **** **** 1234")
                .cardHolder("Test User")
                .expiryDate(LocalDate.now().plusYears(3))
                .status(Card.CardStatus.ACTIVE)
                .statusDisplayName("Активна")
                .balance(BigDecimal.valueOf(1000))
                .ownerName("Test User")
                .ownerId(1L)
                .createdAt(LocalDateTime.now())
                .isExpired(false)
                .isActive(true)
                .build();

        cardCreateDto = CardCreateDto.builder()
                .userId(1L)
                .cardHolder("Test User")
                .expiryDate(LocalDate.now().plusYears(3))
                .initialBalance(BigDecimal.valueOf(1000))
                .build();
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createCard_WithValidData_ShouldReturnCreatedCard() throws Exception {
        when(cardService.createCard(any(CardCreateDto.class))).thenReturn(testCardDto);

        mockMvc.perform(post("/api/cards")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cardCreateDto)))
                .andDo(print())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", is(1)))
                .andExpect(jsonPath("$.maskedCardNumber", is("**** **** **** 1234")))
                .andExpect(jsonPath("$.cardHolder", is("Test User")))
                .andExpect(jsonPath("$.balance", is(1000)));
    }

    @Test
    @WithMockUser(roles = "USER")
    void createCard_WithUserRole_ShouldReturnForbidden() throws Exception {
        mockMvc.perform(post("/api/cards")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cardCreateDto)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "testuser", roles = "USER")
    void getUserCards_ShouldReturnCardsList() throws Exception {
        Page<CardDto> cardPage = new PageImpl<>(List.of(testCardDto), PageRequest.of(0, 10), 1);
        when(cardService.getUserCards(eq("testuser"), any(CardFilterDto.class), any())).thenReturn(cardPage);

        mockMvc.perform(get("/api/cards/my")
                        .param("page", "0")
                        .param("size", "10"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id", is(1)))
                .andExpect(jsonPath("$.totalElements", is(1)));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getAllCards_WithAdminRole_ShouldReturnAllCards() throws Exception {
        Page<CardDto> cardPage = new PageImpl<>(List.of(testCardDto), PageRequest.of(0, 10), 1);
        when(cardService.getAllCards(any(CardFilterDto.class), any())).thenReturn(cardPage);

        mockMvc.perform(get("/api/cards/all")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)));
    }

    @Test
    @WithMockUser(username = "testuser", roles = "USER")
    void getCard_WithValidId_ShouldReturnCard() throws Exception {
        when(cardService.getCardById(1L, "testuser")).thenReturn(testCardDto);

        mockMvc.perform(get("/api/cards/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.maskedCardNumber", is("**** **** **** 1234")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void blockCard_WithAdminRole_ShouldBlockCard() throws Exception {
        CardDto blockedCard = CardDto.builder()
                .id(1L)
                .status(Card.CardStatus.BLOCKED)
                .statusDisplayName("Заблокирована")
                .build();
        when(cardService.blockCard(1L)).thenReturn(blockedCard);

        mockMvc.perform(patch("/api/cards/1/block")
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("BLOCKED")));
    }

    @Test
    @WithMockUser(username = "testuser", roles = "USER")
    void requestCardBlock_ShouldBlockOwnCard() throws Exception {
        CardDto blockedCard = CardDto.builder()
                .id(1L)
                .status(Card.CardStatus.BLOCKED)
                .statusDisplayName("Заблокирована")
                .build();
        when(cardService.requestCardBlock(1L, "testuser")).thenReturn(blockedCard);

        mockMvc.perform(patch("/api/cards/1/request-block")
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("BLOCKED")));
    }

    @Test
    @WithMockUser(username = "testuser", roles = "USER")
    void getCardBalance_ShouldReturnBalance() throws Exception {
        when(cardService.getCardBalance(1L, "testuser")).thenReturn(BigDecimal.valueOf(1000));

        mockMvc.perform(get("/api/cards/1/balance"))
                .andExpect(status().isOk())
                .andExpect(content().string("1000"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void deleteCard_WithAdminRole_ShouldDeleteCard() throws Exception {
        mockMvc.perform(delete("/api/cards/1")
                        .with(csrf()))
                .andExpect(status().isNoContent());
    }

    @Test
    void createCard_WithoutAuth_ShouldReturnUnauthorized() throws Exception {
        mockMvc.perform(post("/api/cards")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cardCreateDto)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createCard_WithInvalidData_ShouldReturnBadRequest() throws Exception {
        CardCreateDto invalidDto = CardCreateDto.builder()
                .userId(null)
                .cardHolder("")
                .expiryDate(LocalDate.now().minusDays(1))
                .build();

        mockMvc.perform(post("/api/cards")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidDto)))
                .andExpect(status().isBadRequest());
    }
}
