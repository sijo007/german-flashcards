package com.sijo007.flashcards;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(CardController.class)
class CardControllerTest {
    @Autowired
    MockMvc mvc;
    @MockitoBean
    CardService service;

    private org.springframework.test.web.servlet.ResultActions generate(String body) throws Exception {
        return mvc.perform(post("/api/cards/generate").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void rejectsAnEmptyTopic() throws Exception {
        generate("{\"topic\":\" \",\"level\":\"A1\",\"count\":3}").andExpect(status().isBadRequest());
    }

    @Test
    void rejectsAnUnknownLevelAndTooManyCards() throws Exception {
        generate("{\"topic\":\"food\",\"level\":\"C2\",\"count\":3}").andExpect(status().isBadRequest());
        generate("{\"topic\":\"food\",\"level\":\"A1\",\"count\":11}").andExpect(status().isBadRequest());
    }

    @Test
    void explainsWhenTheAiIsNotRunning() throws Exception {
        when(service.generate(any(), any(), anyInt()))
                .thenThrow(new AiUnavailableException("Ollama is not running", null));
        generate("{\"topic\":\"food\",\"level\":\"A1\",\"count\":3}")
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.error").value("Ollama is not running. You can still use the sample cards."));
    }
}
