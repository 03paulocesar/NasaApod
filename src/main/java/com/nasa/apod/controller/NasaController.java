package com.nasa.apod.controller;

import com.nasa.apod.model.Apod;
import com.nasa.apod.service.TraducaoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;

@RestController
@RequestMapping("/apod")
public class NasaController {

    private static final Logger LOGGER = LoggerFactory.getLogger(NasaController.class);

    private final RestTemplate restTemplate;
    private final String apodUrl;
    private final TraducaoService traducaoService;

    public NasaController(RestTemplate restTemplate,
                          @Value("${nasa.api.url}") String baseUrl,
                          @Value("${nasa.api.key}") String apiKey,
                          TraducaoService traducaoService) {
        this.restTemplate = restTemplate;
        this.apodUrl = String.format("%s?api_key=%s", baseUrl, apiKey);
        this.traducaoService = traducaoService;
    }

    @GetMapping
    public ResponseEntity<?> buscarApod() {
        try {
            Apod resposta = restTemplate.getForObject(apodUrl, Apod.class);
            if (resposta == null) {
                LOGGER.warn("Resposta vazia da API APOD");
                return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                        .body("Não foi possível obter os dados da NASA neste momento.");
            }
            
            // Traduzir title e explanation para português
            if (resposta.getTitle() != null) {
                resposta.setTitle(traducaoService.traduzirParaPortugues(resposta.getTitle()));
            }
            if (resposta.getExplanation() != null) {
                resposta.setExplanation(traducaoService.traduzirParaPortugues(resposta.getExplanation()));
            }
            
            return ResponseEntity.ok(resposta);
        } catch (RestClientResponseException e) {
            int statusCode = e.getStatusCode() != null ? e.getStatusCode().value() : 500;
            LOGGER.error("Erro ao chamar a API APOD: status={}, corpo={}", statusCode, e.getResponseBodyAsString(), e);
            return ResponseEntity.status(statusCode)
                    .body("Erro ao acessar a API da NASA: " + e.getStatusText());
        } catch (RestClientException e) {
            LOGGER.error("Erro inesperado ao chamar a API APOD", e);
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body("Serviço indisponível no momento. Tente novamente mais tarde.");
        }
    }
}

