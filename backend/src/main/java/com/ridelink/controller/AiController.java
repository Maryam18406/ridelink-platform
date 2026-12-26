package com.ridelink.controller;

import com.ridelink.exception.AiException;
import com.ridelink.service.AiService;
import com.ridelink.service.AiService.ChatMessage;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    public record ChatRequest(List<ChatMessage> messages) {
    }

    private final AiService aiService;

    public AiController(AiService aiService) {
        this.aiService = aiService;
    }

    // Tells the page whether an API key is set. It never returns the key.
    @GetMapping("/status")
    public Map<String, Boolean> status() {
        return Map.of("configured", aiService.isConfigured());
    }

    @PostMapping("/trips/{id}/summary")
    public Map<String, String> summarizeTrip(@PathVariable("id") Integer id,
                                             @RequestParam(name = "style", required = false) String style) {
        return Map.of("text", aiService.summarizeTrip(id, style));
    }

    @PostMapping("/chat")
    public Map<String, String> chat(@RequestBody ChatRequest request,
                                    @RequestParam(name = "style", required = false) String style) {
        return Map.of("text", aiService.chat(request.messages(), style));
    }

    @ExceptionHandler(AiException.class)
    public ResponseEntity<Map<String, Object>> handleAiError(AiException ex) {
        return ResponseEntity.status(ex.getStatus()).body(Map.of(
                "status", ex.getStatus().value(),
                "message", ex.getMessage()));
    }
}
