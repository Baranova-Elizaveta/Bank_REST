package com.example.bankcards.controller;


import com.example.bankcards.dto.TransferCreateDto;
import com.example.bankcards.dto.TransferDto;
import com.example.bankcards.service.TransferService;
import io.swagger.v3.oas.annotations.Operation;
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

@RestController
@RequestMapping("/api/transfers")
@RequiredArgsConstructor
@Tag(name = "Transfer Management", description = "API для управления переводами между картами")
@SecurityRequirement(name = "bearerAuth")
public class TransferController {

    private final TransferService transferService;

    @PostMapping
    @Operation(summary = "Создать перевод", description = "Создание перевода между своими картами")
    public ResponseEntity<TransferDto> createTransfer(
            @Valid @RequestBody TransferCreateDto createDto,
            Authentication authentication) {

        TransferDto transfer = transferService.createTransfer(createDto, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(transfer);
    }

    @GetMapping("/my")
    @Operation(summary = "Получить свои переводы", description = "Получение истории переводов текущего пользователя")
    public ResponseEntity<Page<TransferDto>> getUserTransfers(
            Authentication authentication,
            @PageableDefault(size = 10, sort = "createdAt") Pageable pageable) {

        Page<TransferDto> transfers = transferService.getUserTransfers(authentication.getName(), pageable);
        return ResponseEntity.ok(transfers);
    }

    @GetMapping("/{transferId}")
    @Operation(summary = "Получить перевод по ID", description = "Получение информации о конкретном переводе")
    public ResponseEntity<TransferDto> getTransfer(
            @PathVariable Long transferId,
            Authentication authentication) {

        TransferDto transfer = transferService.getTransferById(transferId, authentication.getName());
        return ResponseEntity.ok(transfer);
    }
}
