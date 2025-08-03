package com.example.bankcards.controller;

import com.example.bankcards.dto.TransferCreateDto;
import com.example.bankcards.dto.TransferDto;
import com.example.bankcards.entity.Transfer;
import com.example.bankcards.service.TransferService;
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

@WebMvcTest(TransferController.class)
class TransferControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private TransferService transferService;

    @Autowired
    private ObjectMapper objectMapper;

    private TransferDto testTransferDto;
    private TransferCreateDto transferCreateDto;

    @BeforeEach
    void setUp() {
        testTransferDto = TransferDto.builder()
                .id(1L)
                .fromCardId(1L)
                .fromCardMasked("**** **** **** 1234")
                .toCardId(2L)
                .toCardMasked("**** **** **** 5678")
                .amount(BigDecimal.valueOf(100))
                .description("Test transfer")
                .status(Transfer.TransferStatus.COMPLETED)
                .statusDisplayName("Завершен")
                .createdAt(LocalDateTime.now())
                .processedAt(LocalDateTime.now())
                .build();

        transferCreateDto = TransferCreateDto.builder()
                .fromCardId(1L)
                .toCardId(2L)
                .amount(BigDecimal.valueOf(100))
                .description("Test transfer")
                .build();
    }

    @Test
    @WithMockUser(username = "testuser", roles = "USER")
    void createTransfer_WithValidData_ShouldReturnCreatedTransfer() throws Exception {
        when(transferService.createTransfer(any(TransferCreateDto.class), eq("testuser")))
                .thenReturn(testTransferDto);

        mockMvc.perform(post("/api/transfers")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(transferCreateDto)))
                .andDo(print())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", is(1)))
                .andExpect(jsonPath("$.fromCardId", is(1)))
                .andExpect(jsonPath("$.toCardId", is(2)))
                .andExpect(jsonPath("$.amount", is(100)))
                .andExpect(jsonPath("$.status", is("COMPLETED")));
    }

    @Test
    @WithMockUser(username = "testuser", roles = "USER")
    void getUserTransfers_ShouldReturnTransfersList() throws Exception {
        Page<TransferDto> transferPage = new PageImpl<>(List.of(testTransferDto),
                PageRequest.of(0, 10), 1);
        when(transferService.getUserTransfers(eq("testuser"), any())).thenReturn(transferPage);

        mockMvc.perform(get("/api/transfers/my")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id", is(1)))
                .andExpect(jsonPath("$.totalElements", is(1)));
    }

    @Test
    @WithMockUser(username = "testuser", roles = "USER")
    void getTransfer_WithValidId_ShouldReturnTransfer() throws Exception {
        when(transferService.getTransferById(1L, "testuser")).thenReturn(testTransferDto);

        mockMvc.perform(get("/api/transfers/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(1)))
                .andExpect(jsonPath("$.amount", is(100)));
    }

    @Test
    void createTransfer_WithoutAuth_ShouldReturnUnauthorized() throws Exception {
        mockMvc.perform(post("/api/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(transferCreateDto)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "testuser", roles = "USER")
    void createTransfer_WithInvalidData_ShouldReturnBadRequest() throws Exception {
        TransferCreateDto invalidDto = TransferCreateDto.builder()
                .fromCardId(null)
                .toCardId(2L)
                .amount(BigDecimal.valueOf(-100))
                .build();

        mockMvc.perform(post("/api/transfers")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidDto)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = "testuser", roles = "USER")
    void createTransfer_WithExcessiveAmount_ShouldReturnBadRequest() throws Exception {
        TransferCreateDto invalidDto = TransferCreateDto.builder()
                .fromCardId(1L)
                .toCardId(2L)
                .amount(BigDecimal.valueOf(200000))
                .description("Large transfer")
                .build();

        mockMvc.perform(post("/api/transfers")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidDto)))
                .andExpect(status().isBadRequest());
    }
}