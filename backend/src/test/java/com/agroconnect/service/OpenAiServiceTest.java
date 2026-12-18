package com.agroconnect.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

import javax.imageio.ImageIO;

import com.agroconnect.dto.AiChatRequest;
import com.agroconnect.dto.AiChatRequest.ConversationTurn;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

class OpenAiServiceTest {

    private static final String API_URL =
            "https://api.openai.com/v1/responses";
    private static final String RESPONSE_BODY = """
            {
              "output": [{
                "type": "message",
                "content": [{
                  "type": "output_text",
                  "text": "Check soil moisture first."
                }]
              }]
            }
            """;

    @Test
    void sendsChatAndHistoryToResponsesApi() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server =
                MockRestServiceServer.bindTo(builder).build();
        OpenAiService service = new OpenAiService(
                builder, "test-key", "gpt-4.1-mini");

        server.expect(requestTo(API_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer test-key"))
                .andExpect(content().string(containsString("previous answer")))
                .andRespond(withSuccess(RESPONSE_BODY, MediaType.APPLICATION_JSON));

        String answer = service.answer(new AiChatRequest(
                "What should I check next?",
                List.of(new ConversationTurn("assistant", "previous answer"))
        ));

        assertEquals("Check soil moisture first.", answer);
        server.verify();
    }

    @Test
    void sendsValidatedCropImageToResponsesApi() throws IOException {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server =
                MockRestServiceServer.bindTo(builder).build();
        OpenAiService service = new OpenAiService(
                builder, "test-key", "gpt-4.1-mini");
        MockMultipartFile image = new MockMultipartFile(
                "image", "crop.png", MediaType.IMAGE_PNG_VALUE, createPng());

        server.expect(requestTo(API_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().string(containsString("input_image")))
                .andExpect(content().string(containsString("data:image/png;base64,")))
                .andRespond(withSuccess(RESPONSE_BODY, MediaType.APPLICATION_JSON));

        String answer = service.analyzeCrop("Tomato", "Yellow leaves", image);

        assertEquals("Check soil moisture first.", answer);
        server.verify();
    }

    @Test
    void refusesRequestsWhenApiKeyIsNotConfigured() {
        OpenAiService service = new OpenAiService(
                RestClient.builder(), "", "gpt-4.1-mini");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.answer(new AiChatRequest("Help", List.of()))
        );

        assertEquals(503, exception.getStatusCode().value());
    }

    @Test
    void rejectsNonImageDataBeforeCallingProvider() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server =
                MockRestServiceServer.bindTo(builder).build();
        OpenAiService service = new OpenAiService(
                builder, "test-key", "gpt-4.1-mini");
        MockMultipartFile image = new MockMultipartFile(
                "image", "not-image.png", MediaType.IMAGE_PNG_VALUE,
                "not a real png".getBytes()
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.analyzeCrop("Tomato", "", image)
        );

        assertEquals(400, exception.getStatusCode().value());
        server.verify();
    }

    private byte[] createPng() throws IOException {
        BufferedImage image =
                new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        return output.toByteArray();
    }
}
