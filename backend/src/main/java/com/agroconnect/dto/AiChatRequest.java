package com.agroconnect.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AiChatRequest(
        @NotBlank
        @Size(max = 2000)
        String question,

        @Size(max = 10)
        List<@Valid ConversationTurn> history
) {

    public record ConversationTurn(
            @NotNull
            @Pattern(regexp = "user|assistant")
            String role,

            @NotBlank
            @Size(max = 2000)
            String content
    ) {
    }
}
