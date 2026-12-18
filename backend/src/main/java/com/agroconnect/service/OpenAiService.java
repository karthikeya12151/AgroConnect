package com.agroconnect.service;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.agroconnect.dto.AiChatRequest;
import tools.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MultipartFile;

@Service
public class OpenAiService {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(OpenAiService.class);
    private static final long MAX_IMAGE_SIZE_BYTES = 5L * 1024 * 1024;
    private static final long MAX_IMAGE_PIXELS = 20_000_000L;
    private static final String FARMING_INSTRUCTIONS = """
            You are AgroConnect's farming information assistant.
            Give practical, clear, cautious information for farmers.
            Do not claim certainty when evidence is incomplete. Do not prescribe
            pesticide or fertilizer dosages. Encourage local agricultural
            extension advice and soil testing for consequential decisions.
            """;
    private static final String DISEASE_INSTRUCTIONS = """
            You provide preliminary crop-health guidance, not a definitive
            diagnosis. Explain visible signs and plausible causes with
            uncertainty. Suggest low-risk next steps and recommend contacting
            a local agricultural extension officer or plant pathologist before
            applying pesticides or other chemicals. Never invent certainty
            from an unclear image.
            """;

    private final RestClient restClient;
    private final String apiKey;
    private final String model;

    public OpenAiService(
            RestClient.Builder restClientBuilder,
            @Value("${openai.api-key:}") String apiKey,
            @Value("${openai.model:gpt-4.1-mini}") String model) {
        this.restClient = restClientBuilder
                .baseUrl("https://api.openai.com/v1")
                .defaultHeader("Authorization", "Bearer " + apiKey)
                .defaultHeader("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                .build();
        this.apiKey = apiKey;
        this.model = model;
    }

    public String answer(AiChatRequest request) {
        List<Map<String, Object>> input = new ArrayList<>();
        input.add(message("developer", FARMING_INSTRUCTIONS));

        if (request.history() != null) {
            for (AiChatRequest.ConversationTurn turn : request.history()) {
                input.add(message(turn.role(), turn.content()));
            }
        }

        input.add(message("user", request.question()));
        return createResponse(input);
    }

    public String analyzeCrop(
            String crop, String symptoms, MultipartFile image) {
        if (crop == null || crop.isBlank() || crop.length() > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Crop name is required and must be 100 characters or fewer");
        }

        if (symptoms != null && symptoms.length() > 2000) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Symptoms must be 2000 characters or fewer");
        }

        if ((image == null || image.isEmpty())
                && (symptoms == null || symptoms.isBlank())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Describe the symptoms or upload a crop photo");
        }

        List<Map<String, Object>> content = new ArrayList<>();
        String question = "Crop: " + crop.trim()
                + "\nObserved symptoms: "
                + (symptoms == null || symptoms.isBlank()
                        ? "No symptoms provided."
                        : symptoms.trim())
                + "\nGive cautious preliminary crop-health guidance.";
        content.add(Map.of("type", "input_text", "text", question));

        if (image != null && !image.isEmpty()) {
            if (image.getSize() > MAX_IMAGE_SIZE_BYTES) {
                throw new ResponseStatusException(
                        HttpStatus.CONTENT_TOO_LARGE,
                        "Crop photos must be 5 MB or smaller");
            }
            String mediaType = image.getContentType();
            if (!MediaType.IMAGE_JPEG_VALUE.equals(mediaType)
                    && !MediaType.IMAGE_PNG_VALUE.equals(mediaType)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Crop photos must be JPG or PNG files");
            }
            byte[] imageBytes = readImage(image);
            validateImage(image, imageBytes);
            String dataUrl = "data:" + mediaType + ";base64,"
                    + Base64.getEncoder().encodeToString(imageBytes);
            content.add(Map.of(
                    "type", "input_image",
                    "image_url", dataUrl,
                    "detail", "auto"
            ));
        }

        List<Map<String, Object>> input = List.of(
                message("developer", DISEASE_INSTRUCTIONS),
                Map.of(
                        "role", "user",
                        "content", content
                )
        );
        return createResponse(input);
    }

    private String createResponse(List<Map<String, Object>> input) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "AI is not configured. Set OPENAI_API_KEY on the backend.");
        }

        Map<String, Object> request = Map.of(
                "model", model,
                "input", input,
                "max_output_tokens", 700,
                "store", false
        );

        try {
            JsonNode response = restClient.post()
                    .uri("/responses")
                    .body(request)
                    .retrieve()
                    .body(JsonNode.class);
            String answer = extractText(response);

            if (answer.isBlank()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "The AI provider returned an empty answer");
            }

            return answer;
        } catch (RestClientResponseException exception) {
            LOGGER.warn(
                    "OpenAI response request failed with status {}",
                    exception.getStatusCode()
            );
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "The AI provider could not complete the request. Check the backend configuration and try again.");
        } catch (RestClientException exception) {
            LOGGER.warn("OpenAI response request failed: {}", exception.toString());
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "The AI provider could not complete the request. Check the backend configuration and try again.");
        }
    }

    private String validateImage(MultipartFile image, byte[] imageBytes) {
        if (image.getSize() > MAX_IMAGE_SIZE_BYTES) {
            throw new ResponseStatusException(
                    HttpStatus.CONTENT_TOO_LARGE,
                    "Crop photos must be 5 MB or smaller");
        }

        String mediaType = image.getContentType();
        if (!MediaType.IMAGE_JPEG_VALUE.equals(mediaType)
                && !MediaType.IMAGE_PNG_VALUE.equals(mediaType)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Crop photos must be JPG or PNG files");
        }

        try (var input = javax.imageio.ImageIO.createImageInputStream(
                new ByteArrayInputStream(imageBytes))) {
            if (input == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "The uploaded file is not a readable image");
            }

            var readers = javax.imageio.ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "The uploaded file is not a supported image");
            }

            var reader = readers.next();
            try {
                reader.setInput(input, true, true);
                String format = reader.getFormatName();
                boolean validJpeg = "jpeg".equalsIgnoreCase(format)
                        && MediaType.IMAGE_JPEG_VALUE.equals(mediaType);
                boolean validPng = "png".equalsIgnoreCase(format)
                        && MediaType.IMAGE_PNG_VALUE.equals(mediaType);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);

                if ((!validJpeg && !validPng)
                        || width <= 0 || height <= 0
                        || (long) width * height > MAX_IMAGE_PIXELS) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Upload a valid JPG or PNG crop photo under 20 megapixels");
                }
            } finally {
                reader.dispose();
            }
        } catch (IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "The uploaded file is not a readable image",
                    exception);
        }

        return mediaType;
    }

    private byte[] readImage(MultipartFile image) {
        try {
            return image.getBytes();
        } catch (IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "The uploaded image could not be read",
                    exception);
        }
    }

    private Map<String, Object> message(String role, String content) {
        Map<String, Object> message = new LinkedHashMap<>();
        message.put("role", role);
        message.put("content", content);
        return message;
    }

    private String extractText(JsonNode response) {
        if (response == null || !response.path("output").isArray()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "The AI provider returned an invalid response");
        }

        StringBuilder text = new StringBuilder();
        for (JsonNode output : response.path("output")) {
            if (!"message".equals(output.path("type").asString(""))) {
                continue;
            }

            for (JsonNode content : output.path("content")) {
                if ("output_text".equals(content.path("type").asString(""))) {
                    if (!text.isEmpty()) {
                        text.append('\n');
                    }
                    text.append(content.path("text").asString(""));
                }
            }
        }

        return text.toString().trim();
    }
}
