package com.gtog.position;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(PositionController.class)
class PositionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PositionService positionService;

    @Test
    void returnsTheSixMaxPositionsByDefault() throws Exception {
        when(positionService.findByTableSize(6)).thenReturn(List.of(new PositionResponse(1L, "LJ", 1)));

        mockMvc.perform(get("/api/positions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("LJ"))
                .andExpect(jsonPath("$[0].order").value(1));
    }

    @Test
    void returnsThePositionsOfTheAskedTableSize() throws Exception {
        when(positionService.findByTableSize(9)).thenReturn(List.of(new PositionResponse(7L, "UTG", 1)));

        mockMvc.perform(get("/api/positions").param("tableSize", "9"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("UTG"));
    }
}
