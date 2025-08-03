package com.example.bankcards.service;

import com.example.bankcards.dto.CardCreateDto;
import com.example.bankcards.dto.CardDto;
import com.example.bankcards.dto.CardFilterDto;
import com.example.bankcards.entity.Card;
import com.example.bankcards.entity.User;
import com.example.bankcards.exception.CardNotFoundException;
import com.example.bankcards.exception.UnauthorizedCardAccessException;
import com.example.bankcards.repository.CardRepository;
import com.example.bankcards.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional
public class CardService {

    private final CardRepository cardRepository;
    private final UserRepository userRepository;
    private final EncryptionService encryptionService;
    private final CardMapper cardMapper;

    @PreAuthorize("hasRole('ADMIN')")
    public CardDto createCard(CardCreateDto createDto) {
        User owner = userRepository.findById(createDto.getUserId())
                .orElseThrow(() -> new RuntimeException("User not found"));

        String cardNumber = generateCardNumber();
        String encryptedCardNumber = encryptionService.encrypt(cardNumber);

        Card card = Card.builder()
                .encryptedCardNumber(encryptedCardNumber)
                .cardHolder(createDto.getCardHolder())
                .expiryDate(createDto.getExpiryDate())
                .status(Card.CardStatus.ACTIVE)
                .balance(createDto.getInitialBalance() != null ?
                        createDto.getInitialBalance() : BigDecimal.ZERO)
                .owner(owner)
                .build();

        Card savedCard = cardRepository.save(card);
        log.info("Created card with ID: {} for user: {}", savedCard.getId(), owner.getUsername());

        return cardMapper.toDto(savedCard);
    }

    @Transactional(readOnly = true)
    public Page<CardDto> getUserCards(String username, CardFilterDto filter, Pageable pageable) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Specification<Card> spec = buildCardSpecification(user.getId(), filter);

        Page<Card> cards = cardRepository.findAll(spec, pageable);
        cards.getContent().forEach(Card::updateStatusIfExpired);

        return cards.map(cardMapper::toDto);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public Page<CardDto> getAllCards(CardFilterDto filter, Pageable pageable) {
        Specification<Card> spec = buildCardSpecification(null, filter);

        Page<Card> cards = cardRepository.findAll(spec, pageable);
        cards.getContent().forEach(Card::updateStatusIfExpired);

        return cards.map(cardMapper::toDto);
    }

    @Transactional(readOnly = true)
    public CardDto getCardById(Long cardId, String username) {
        Card card = cardRepository.findById(cardId)
                .orElseThrow(() -> new CardNotFoundException("Card not found"));

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (!card.getOwner().equals(user) && !user.getRole().equals(User.Role.ADMIN)) {
            throw new UnauthorizedCardAccessException("Access denied to card");
        }

        card.updateStatusIfExpired();
        return cardMapper.toDto(card);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public CardDto blockCard(Long cardId) {
        Card card = cardRepository.findById(cardId)
                .orElseThrow(() -> new CardNotFoundException("Card not found"));

        card.setStatus(Card.CardStatus.BLOCKED);
        Card updatedCard = cardRepository.save(card);

        log.info("Blocked card with ID: {}", cardId);
        return cardMapper.toDto(updatedCard);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public CardDto activateCard(Long cardId) {
        Card card = cardRepository.findById(cardId)
                .orElseThrow(() -> new CardNotFoundException("Card not found"));

        if (!card.isExpired()) {
            card.setStatus(Card.CardStatus.ACTIVE);
            Card updatedCard = cardRepository.save(card);
            log.info("Activated card with ID: {}", cardId);
            return cardMapper.toDto(updatedCard);
        } else {
            throw new RuntimeException("Cannot activate expired card");
        }
    }

    public CardDto requestCardBlock(Long cardId, String username) {
        Card card = cardRepository.findById(cardId)
                .orElseThrow(() -> new CardNotFoundException("Card not found"));

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (!card.getOwner().equals(user)) {
            throw new UnauthorizedCardAccessException("Access denied to card");
        }

        card.setStatus(Card.CardStatus.BLOCKED);
        Card updatedCard = cardRepository.save(card);

        log.info("User {} requested block for card ID: {}", username, cardId);
        return cardMapper.toDto(updatedCard);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public void deleteCard(Long cardId) {
        Card card = cardRepository.findById(cardId)
                .orElseThrow(() -> new CardNotFoundException("Card not found"));

        cardRepository.delete(card);
        log.info("Deleted card with ID: {}", cardId);
    }

    @Transactional(readOnly = true)
    public BigDecimal getCardBalance(Long cardId, String username) {
        Card card = cardRepository.findById(cardId)
                .orElseThrow(() -> new CardNotFoundException("Card not found"));

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (!card.getOwner().equals(user)) {
            throw new UnauthorizedCardAccessException("Access denied to card");
        }

        return card.getBalance();
    }


    Card findCardByIdAndOwner(Long cardId, User owner) {
        return cardRepository.findByIdAndOwner(cardId, owner)
                .orElseThrow(() -> new CardNotFoundException("Card not found or access denied"));
    }

    void updateCardBalance(Card card, BigDecimal newBalance) {
        card.setBalance(newBalance);
        cardRepository.save(card);
    }

    private String generateCardNumber() {
        SecureRandom random = new SecureRandom();
        StringBuilder cardNumber = new StringBuilder();

        for (int i = 0; i < 16; i++) {
            cardNumber.append(random.nextInt(10));
        }

        return cardNumber.toString();
    }

    private Specification<Card> buildCardSpecification(Long userId, CardFilterDto filter) {
        return (root, query, criteriaBuilder) -> {
            var predicates = criteriaBuilder.conjunction();

            if (userId != null) {
                predicates = criteriaBuilder.and(predicates,
                        criteriaBuilder.equal(root.get("owner").get("id"), userId));
            }

            if (filter.getStatus() != null) {
                predicates = criteriaBuilder.and(predicates,
                        criteriaBuilder.equal(root.get("status"), filter.getStatus()));
            }

            if (filter.getCardHolder() != null && !filter.getCardHolder().trim().isEmpty()) {
                predicates = criteriaBuilder.and(predicates,
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("cardHolder")),
                                "%" + filter.getCardHolder().toLowerCase() + "%"));
            }

            if (filter.getMinBalance() != null) {
                predicates = criteriaBuilder.and(predicates,
                        criteriaBuilder.greaterThanOrEqualTo(root.get("balance"), filter.getMinBalance()));
            }

            if (filter.getMaxBalance() != null) {
                predicates = criteriaBuilder.and(predicates,
                        criteriaBuilder.lessThanOrEqualTo(root.get("balance"), filter.getMaxBalance()));
            }

            return predicates;
        };
    }
}