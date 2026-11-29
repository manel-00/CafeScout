
package com.cafescout.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@RestController
@RequestMapping("/api/gemini")
public class GeminiController {

    private final RestClient restClient;
    private final String apiKey;
    private final ObjectMapper objectMapper;

    public GeminiController(
            @Value("${gemini.api-key}") String apiKey,
            ObjectMapper objectMapper) {

        this.restClient = RestClient.create();
        this.apiKey = apiKey;
        this.objectMapper = objectMapper;
    }

    public record RecommendationRequest(
            JsonNode nearbyCafes,
            JsonNode questionsAndAnswers
    ) {}

    public record CafeRecommendation(
            String name,
            String tagline,
            String location,
            Double rating,
            String description,
            String recommendationRationale,
            List<String> matchTags
    ) {}

    public record RecommendationResponse(
            List<CafeRecommendation> recommendations
    ) {}

    @PostMapping("/chat")
    public RecommendationResponse chat(
            @RequestBody RecommendationRequest request) {

        String prompt = """
            You are CafeScout, an intelligent coffee shop recommendation assistant.

            Analyze the nearby cafés and the user's questionnaire answers.

            Recommend exactly 1 café that best matches the user's preferences.
            Select the single strongest match based on the user's preferences.

            For the recommended café, generate the following fields:

            - name: The exact café name from the provided data.
            - tagline: A short, catchy sentence (maximum 12 words)
              highlighting what makes this café appealing.
            - location: A human-readable location of the café.
              Prefer the street address, neighborhood, district, or city
              based on the available information.
              If the data contains latitude and longitude but no address,
              use the coordinates to determine the approximate location.
              Never return null when coordinates are available.
            - rating: The café's actual rating from the provided data.
            - description: A natural and informative paragraph describing
              the café using its available characteristics, atmosphere,
              facilities, services, and other relevant information.
            - recommendationRationale: A personalized paragraph explaining
              why this café is a good match for the user's preferences
              and questionnaire answers.
            - matchTags: An array of 2 to 5 short tags highlighting the
              specific characteristics that match the user's preferences.

            Match tags examples:
            ["Quiet atmosphere", "Study-friendly", "Affordable",
             "Outdoor seating", "Fast Wi-Fi", "Specialty coffee"]

            Important rules:

            - Recommend exactly one café from the provided data.
            - Only recommend cafés included in the provided data.
            - Never invent café names, locations, or ratings.
            - The tagline, description, recommendation rationale,
              and match tags must be generated based on available information.
            - Match tags must reflect actual café characteristics
              and the user's preferences, not generic marketing terms.
            - Prioritize explicitly stated user preferences.
            - Do not automatically favor cafés with more available metadata.
            - Treat missing attributes as unknown, not as negative.
            - Use null for missing ratings.
            - Never return null for location when coordinates or
              other location information are available.
            - If an exact address cannot be determined, provide the
              best available approximate location without inventing details.
            - Return valid JSON only, without Markdown or code fences.

            Expected JSON structure:

            {
              "recommendations": [
                {
                  "name": "Cafe name",
                  "tagline": "Your perfect spot for coffee and focus.",
                  "location": "City Center, Sfax, Tunisia",
                  "rating": 4.5,
                  "description": "A welcoming café offering...",
                  "recommendationRationale": "This café matches your preferences because...",
                  "matchTags": [
                    "Quiet atmosphere",
                    "Study-friendly",
                    "Affordable"
                  ]
                }
              ]
            }

            NEARBY CAFÉS:
            %s

            USER QUESTIONNAIRE ANSWERS:
            %s
            """.formatted(
                request.nearbyCafes().toString(),
                request.questionsAndAnswers().toString()
            );

        Map<String, Object> body = Map.of(
            "contents", List.of(
                Map.of("parts", List.of(
                    Map.of("text", prompt)
                ))
            ),
            "generationConfig", Map.of(
                "responseMimeType", "application/json"
            )
        );

        JsonNode response = restClient.post()
            .uri("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent")
            .header("x-goog-api-key", apiKey)
            .contentType(MediaType.APPLICATION_JSON)
            .body(body)
            .retrieve()
            .body(JsonNode.class);

        String answer = response
            .path("candidates")
            .path(0)
            .path("content")
            .path("parts")
            .path(0)
            .path("text")
            .asString();

        try {
            return objectMapper.readValue(
                answer,
                RecommendationResponse.class
            );
        } catch (Exception e) {
            throw new RuntimeException(
                "Failed to parse Gemini recommendations", e
            );
        }
    }
}
