package com.agroconnect.controller;

import com.agroconnect.dto.AiAnswerResponse;
import com.agroconnect.dto.AiChatRequest;
import com.agroconnect.service.OpenAiService;

import jakarta.validation.Valid;

import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/ai")
@PreAuthorize("isAuthenticated()")
public class AiController {

    private final OpenAiService openAiService;

    public AiController(OpenAiService openAiService) {
        this.openAiService = openAiService;
    }

    @PostMapping("/chat")
    public AiAnswerResponse chat(@Valid @RequestBody AiChatRequest request) {
        return new AiAnswerResponse(openAiService.answer(request));
    }

    @PostMapping(
            value = "/disease-detection",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public AiAnswerResponse analyzeCrop(
            @RequestParam String crop,
            @RequestParam(required = false) String symptoms,
            @RequestParam(required = false) MultipartFile image) {
        return new AiAnswerResponse(
                openAiService.analyzeCrop(crop, symptoms, image)
        );
    }
}
