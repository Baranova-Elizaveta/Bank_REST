package com.example.bankcards.controller;

import com.example.bankcards.dto.CardCreateDto;
import com.example.bankcards.dto.CardDto;
import com.example.bankcards.dto.CardFilterDto;
import com.example.bankcards.service.CardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/cards")
@RequiredArgsConstructor
@Tag(name = "Card Management", description = "API для управления банковскими картами")
@SecurityRequirement(name = "bearerAuth")
public class CardController {

    private final CardService cardService;

    @PostMapping
    @Operation(summary = "Создать новую карту", description = "Создание новой банковской карты (только для администраторов)")
    public ResponseEntity<CardDto> createCard(@Valid @RequestBody CardCreateDto createDto) {
        CardDto createdCard = cardService.createCard(createDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(createdCard);
    }

    @GetMapping("/my")
    @Operation(summary = "Получить свои карты", description = "Получение списка карт текущего пользователя с фильтрацией и пагинацией")
    public ResponseEntity<Page<CardDto>> getUserCards(
            Authentication authentication,
            @Parameter(description = "Фильтры для поиска карт") CardFilterDto filter,
            @PageableDefault(size = 10, sort = "createdAt") Pageable pageable) {

        Page<CardDto> cards = cardService.getUserCards(authentication.getName(), filter, pageable);
        return ResponseEntity.ok(cards);
    }

    @GetMapping("/all")
    @Operation(summary = "Получить все карты", description = "Получение всех карт в системе (только для администраторов)")
    public ResponseEntity<Page<CardDto>> getAllCards(
            CardFilterDto filter,
            @PageableDefault(size = 10, sort = "createdAt") Pageable pageable) {

        Page<CardDto> cards = cardService.getAllCards(filter, pageable);
        return ResponseEntity.ok(cards);
    }

    @GetMapping("/{cardId}")
    @Operation(summary = "Получить карту по ID", description = "Получение информации о конкретной карте")
    public ResponseEntity<CardDto> getCard(
            @PathVariable Long cardId,
            Authentication authentication) {

        CardDto card = cardService.getCardById(cardId, authentication.getName());
        return ResponseEntity.ok(card);
    }

    @PatchMapping("/{cardId}/block")
    @Operation(summary = "Заблокировать карту", description = "Блокировка карты администратором")
    public ResponseEntity<CardDto> blockCard(@PathVariable Long cardId) {
        CardDto blockedCard = cardService.blockCard(cardId);
        return ResponseEntity.ok(blockedCard);
    }

    @PatchMapping("/{cardId}/activate")
    @Operation(summary = "Активировать карту", description = "Активация карты администратором")
    public ResponseEntity<CardDto> activateCard(@PathVariable Long cardId) {
        CardDto activatedCard = cardService.activateCard(cardId);
        return ResponseEntity.ok(activatedCard);
    }

    @PatchMapping("/{cardId}/request-block")
    @Operation(summary = "Запросить блокировку", description = "Запрос блокировки собственной карты пользователем")
    public ResponseEntity<CardDto> requestCardBlock(
            @PathVariable Long cardId,
            Authentication authentication) {

        CardDto blockedCard = cardService.requestCardBlock(cardId, authentication.getName());
        return ResponseEntity.ok(blockedCard);
    }

    @DeleteMapping("/{cardId}")
    @Operation(summary = "Удалить карту", description = "Удаление карты из системы (только для администраторов)")
    public ResponseEntity<Void> deleteCard(@PathVariable Long cardId) {
        cardService.deleteCard(cardId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{cardId}/balance")
    @Operation(summary = "Получить баланс карты", description = "Получение текущего баланса карты")
    public ResponseEntity<BigDecimal> getCardBalance(
            @PathVariable Long cardId,
            Authentication authentication) {

        BigDecimal balance = cardService.getCardBalance(cardId, authentication.getName());
        return ResponseEntity.ok(balance);
    }
}