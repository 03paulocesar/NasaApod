package com.nasa.apod.service;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class TraducaoService {

    private static final Logger LOGGER = LoggerFactory.getLogger(TraducaoService.class);
    private static final String TRADUCAO_API_URL = "https://api.mymemory.translated.net/get?q={texto}&langpair=en|pt-BR";
    
    private final RestTemplate restTemplate;

    public TraducaoService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public String traduzirParaPortugues(String texto) {
        if (texto == null || texto.trim().isEmpty()) {
            return texto;
        }

        try {
            // A API MyMemory tem limite de 500 caracteres, então dividimos textos longos
            if (texto.length() <= 500) {
                return traduzirTexto(texto);
            } else {
                // Divide o texto em partes e traduz cada uma
                StringBuilder resultado = new StringBuilder();
                int inicio = 0;
                int tamanhoMaximo = 500;
                
                while (inicio < texto.length()) {
                    int fim = Math.min(inicio + tamanhoMaximo, texto.length());
                    String parte = texto.substring(inicio, fim);
                    
                    // Tenta encontrar um ponto final para não cortar no meio de uma frase
                    if (fim < texto.length() && !parte.endsWith(".") && !parte.endsWith("!") && !parte.endsWith("?")) {
                        int ultimoPonto = parte.lastIndexOf(".");
                        if (ultimoPonto > tamanhoMaximo * 0.7) {
                            parte = texto.substring(inicio, inicio + ultimoPonto + 1);
                            fim = inicio + ultimoPonto + 1;
                        }
                    }
                    
                    String parteTraduzida = traduzirTexto(parte);
                    resultado.append(parteTraduzida);
                    
                    inicio = fim;
                    if (inicio < texto.length() && !parteTraduzida.endsWith(" ")) {
                        resultado.append(" ");
                    }
                }
                
                return resultado.toString();
            }
        } catch (Exception e) {
            LOGGER.error("Erro ao traduzir texto, retornando original", e);
            return texto;
        }
    }
    
    private String traduzirTexto(String texto) {
        try {
            RespostaTraducao resposta = restTemplate.getForObject(
                TRADUCAO_API_URL, 
                RespostaTraducao.class, 
                texto
            );

            if (resposta != null && resposta.getResponseData() != null && 
                resposta.getResponseData().getTranslatedText() != null) {
                String traduzido = resposta.getResponseData().getTranslatedText();
                LOGGER.debug("Texto traduzido com sucesso");
                return traduzido;
            }
            
            LOGGER.warn("Resposta de tradução inválida, retornando texto original");
            return texto;
        } catch (Exception e) {
            LOGGER.error("Erro ao chamar API de tradução", e);
            return texto;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private static class RespostaTraducao {
        @JsonProperty("responseData")
        private DadosTraducao responseData;

        public DadosTraducao getResponseData() {
            return responseData;
        }

        public void setResponseData(DadosTraducao responseData) {
            this.responseData = responseData;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private static class DadosTraducao {
        @JsonProperty("translatedText")
        private String translatedText;

        public String getTranslatedText() {
            return translatedText;
        }

        public void setTranslatedText(String translatedText) {
            this.translatedText = translatedText;
        }
    }
}

