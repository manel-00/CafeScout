
package com.cafescout.controller;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import tools.jackson.databind.JsonNode;

@RestController
@RequestMapping("/api/ai")
public class GroqController {

    @Value("${groq.api-key}")
    private String apiKey;

    private final RestClient restClient;

    public GroqController() {
        SimpleClientHttpRequestFactory factory =
                new SimpleClientHttpRequestFactory();

        factory.setConnectTimeout(Duration.ofSeconds(10));
        factory.setReadTimeout(Duration.ofSeconds(45));

        this.restClient = RestClient.builder()
                .requestFactory(factory)
                .build();
    }

    @PostMapping("/recommend")
    public Map<String, String> recommendCoffeeShop(
            @RequestBody RecommendationRequest request) {

        String prompt = """
                You are CafeScout, an intelligent coffee shop
                recommendation assistant.

                Your task is to recommend the best coffee shop
                based on the user's location, questionnaire answers,
                and available nearby coffee shops.

                NEARBY CAFES API RESPONSE:
                %s

                USER QUESTIONNAIRE AND SELECTED ANSWERS:
                %s

                EVALUATION CRITERIA:

                - Atmosphere and environment
                - Wi-Fi availability
                - Seating comfort
                - Suitability for studying, working, or socializing
                - Prices and menu
                - Customer reviews and ratings
                - Distance from the user's location
                - Compatibility with the user's selected answers

                IMPORTANT RULES:

                - Prioritize the user's actual questionnaire answers.
                - Do not simply select the closest café.
                - Evaluate the available cafés individually.
                - Do not invent reviews, prices, facilities, or characteristics.
                - Use external research when available.
                - If reliable information is unavailable, explicitly mention it.
                - Do not assume that a café has Wi-Fi or specific facilities.
                - Explain why the recommendation matches the user's needs.
                - If the available information is insufficient, state that clearly.

                RESPONSE FORMAT:

                Recommended coffee shop:

                Why this café:

                Relevant findings:

                Comparison with other nearby cafés:

                Distance:

                Confidence:
                """.formatted(
                request.nearbyCafes(),
                request.questionsAndAnswers()
        );

        Map<String, Object> body = Map.of(
                "model", "openai/gpt-oss-20b",
                "messages", List.of(
                        Map.of(
                                "role", "user",
                                "content", prompt
                        )
                ),
                "temperature", 0.3,
                "max_completion_tokens", 1500
        );

        try {
            JsonNode response = restClient.post()
                    .uri("https://api.groq.com/openai/v1/chat/completions")
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .body(body)
                    .retrieve()
                    .body(JsonNode.class);

            String answer = response
                    .path("choices")
                    .path(0)
                    .path("message")
                    .path("content")
                    .asText("");

            if (answer.isBlank()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Groq returned an empty recommendation."
                );
            }

            return Map.of("recommendation", answer);

        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Groq request failed: " + e.getMessage()
            );
        }
    }

    public record RecommendationRequest(
            JsonNode nearbyCafes,
            JsonNode questionsAndAnswers
    ) {}
}
