
package com.cafescout.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import tools.jackson.databind.JsonNode;

@RestController
@RequestMapping("/api/v1/cafes")
@CrossOrigin(origins = "http://localhost:4200")
@Tag(name = "Google Places", description = "Café discovery using Google Places API")
public class GooglePlacesController {

    private static final String PLACES_API_URL =
            "https://places.googleapis.com/v1/places:searchNearby";

    private static final String FIELD_MASK = String.join(",",
            // Basic information
            "places.id",
            "places.displayName",
            "places.formattedAddress",
            "places.shortFormattedAddress",
            "places.location",
            "places.primaryType",
            "places.types",
            "places.businessStatus",
            "places.googleMapsUri",

            // Ratings and reviews
            "places.rating",
            "places.userRatingCount",
            "places.reviews",
            "places.reviewSummary",
            "places.editorialSummary",

            // Pricing
            "places.priceLevel",
            "places.priceRange",

            // Opening hours
            "places.regularOpeningHours",
            "places.currentOpeningHours",

            // Contact and online presence
            "places.websiteUri",
            "places.nationalPhoneNumber",

            // Photos
            "places.photos",

            // Food and drinks
            "places.servesCoffee",
            "places.servesBreakfast",
            "places.servesBrunch",
            "places.servesLunch",
            "places.servesDinner",
            "places.servesDessert",
            "places.servesVegetarianFood",

            // Seating and atmosphere
            "places.outdoorSeating",
            "places.goodForGroups",
            "places.goodForChildren",
            "places.liveMusic",
            "places.goodForWatchingSports",

            // Amenities
            "places.allowsDogs",
            "places.restroom",
            "places.accessibilityOptions",
            "places.parkingOptions",
            "places.paymentOptions",

            // Services
            "places.dineIn",
            "places.takeout",
            "places.delivery",
            "places.reservable"
    );

    private final RestClient restClient;

    @Value("${google.places.api-key}")
    private String apiKey;

    public GooglePlacesController() {
        this.restClient = RestClient.create();
    }

    @GetMapping("/nearby")
    @Operation(
            summary = "Find nearby cafés",
            description = "Returns nearby cafés with information about "
                    + "their location, prices, reviews, opening hours, "
                    + "food, seating and available amenities."
    )
    public ResponseEntity<JsonNode> findNearbyCafes(

            @RequestParam(defaultValue = "36.8065")
            double latitude,

            @RequestParam(defaultValue = "10.1815")
            double longitude,

            @RequestParam(defaultValue = "5000")
            double radius
    ) {

        if (!Double.isFinite(latitude) || !Double.isFinite(longitude)
                || !Double.isFinite(radius)
                || latitude < -90 || latitude > 90
                || longitude < -180 || longitude > 180
                || radius <= 0 || radius > 50000) {
            return ResponseEntity.badRequest().build();
        }

        Map<String, Object> requestBody = Map.of(
                "includedTypes", List.of("cafe"),
                "maxResultCount", 20,
                "rankPreference", "DISTANCE",
                "locationRestriction", Map.of(
                        "circle", Map.of(
                                "center", Map.of(
                                        "latitude", latitude,
                                        "longitude", longitude
                                ),
                                "radius", radius
                        )
                )
        );

        JsonNode response = restClient.post()
                .uri(PLACES_API_URL)
                .header("X-Goog-Api-Key", apiKey)
                .header("X-Goog-FieldMask", FIELD_MASK)
                .contentType(MediaType.APPLICATION_JSON)
                .body(requestBody)
                .retrieve()
                .body(JsonNode.class);

        return ResponseEntity.ok(response);
    }
}
