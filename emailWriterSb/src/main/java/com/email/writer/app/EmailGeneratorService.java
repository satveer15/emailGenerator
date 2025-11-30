package com.email.writer.app;

import java.util.Map;
import java.util.HashMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class EmailGeneratorService {

    @Value("${gemini.api.url}")
    private String geminiApiUrl;

    @Value("${gemini.api.key}")
    private String geminiApiKey;

    private final WebClient webClient;

    public EmailGeneratorService(WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder.build();
    }

    public String generateEmail(EmailRequest emailRequest) {
        
        String prompt = buildPrompt(emailRequest);

        Map<String, Object> textPart = new HashMap<>();
        textPart.put("text", prompt);

Map<String, Object> parts = new HashMap<>();
parts.put("parts", new Object[]{ textPart });

Map<String, Object> contents = new HashMap<>();
contents.put("contents", new Object[]{ parts });

Map<String, Object> requestBody = contents;


        String response = webClient.post()
            .uri(uriBuilder -> uriBuilder
                .path(geminiApiUrl)
                .queryParam("key", geminiApiKey)
                .build())
            .header("Content-Type", "application/json")
            .bodyValue(requestBody)
            .retrieve()
            .bodyToMono(String.class)
            .block();

        return extractResponseContent(response);
    }
    private String extractResponseContent(String response) {
            try{
                ObjectMapper mapper = new ObjectMapper();
                JsonNode rootNode= mapper.readTree(response);
                return rootNode.path("candidates").get(0).path("content").path("parts").get(0).path("text").asText();
            } catch(Exception e) {
                return "Error parsing response: " + e.getMessage();
            }
    }

    private String buildPrompt(EmailRequest emailRequest) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("Generate a professional email with the following content. Please don't generate a Subject line. ");

        if (emailRequest.getTone() != null && !emailRequest.getTone().isEmpty()) {
            prompt.append("Use a ").append(emailRequest.getTone()).append(" tone. ");
        }

        prompt.append("\nOriginal Content:\n").append(emailRequest.getEmailContent());
        return prompt.toString();
    }
}
