package com.jpcard.controller;

import com.jpcard.controller.dto.CardResponse;
import com.jpcard.controller.dto.ReviewRequest;
import com.jpcard.controller.dto.StudySessionResponse;
import com.jpcard.domain.card.Card;
import com.jpcard.domain.user.User;
import com.jpcard.service.StudyService;
import com.jpcard.service.StudySessionResult;
import com.jpcard.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.core.type.TypeReference;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/study")
@RequiredArgsConstructor
public class StudyController {

    private final StudyService studyService;
    private final UserService userService;
    private final ObjectMapper objectMapper;

    private User getUser(Authentication authentication) {
        Object principal = authentication.getPrincipal();
        if (principal instanceof User) {
            return (User) principal;
        }
        return userService.findByUsername(authentication.getName())
                .orElseThrow(() -> new java.util.NoSuchElementException("User not found"));
    }

    @GetMapping("/due")
    public ResponseEntity<StudySessionResponse> getDueCards(@RequestParam Long deckId,
                                                          @RequestParam(defaultValue = "false") boolean studyMore,
                                                          Authentication authentication) {
        if (authentication == null) return ResponseEntity.status(401).build();
        User user = getUser(authentication);

        StudySessionResult result = studyService.getDueCards(user.getId(), deckId, studyMore);

        List<CardResponse> cardResponses = result.cards().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());

        StudySessionResponse response = new StudySessionResponse(
            cardResponses,
            result.limitReached(),
            result.newCardsInBatch(),
            result.dueCardsInBatch(),
            result.newCardsStudiedToday(),
            result.dailyLimit()
        );

        return ResponseEntity.ok(response);
    }

    @PostMapping("/review")
    public ResponseEntity<Void> reviewCard(@RequestBody ReviewRequest request, Authentication authentication) {
        if (authentication == null) return ResponseEntity.status(401).build();
        User user = getUser(authentication);

        studyService.processReview(user.getId(), request.cardId(), request.rating());
        return ResponseEntity.ok().build();
    }

    private CardResponse mapToResponse(Card card) {
        java.util.Map<String, String> content = java.util.Collections.emptyMap();
        if (card.getContentJson() != null && !card.getContentJson().isEmpty()) {
            try {
                content = objectMapper.readValue(card.getContentJson(), new TypeReference<java.util.Map<String, String>>() {});
            } catch (Exception e) {
                // ignore parse error
            }
        }
        return new CardResponse(
            card.getId(),
            card.getTerm(),
            card.getMeaning(),
            false,
            card.getDeck().getId(),
            content
        );
    }
}
