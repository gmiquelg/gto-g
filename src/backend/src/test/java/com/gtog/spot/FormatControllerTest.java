package com.gtog.spot;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gtog.common.error.BadRequestException;
import com.gtog.common.error.NotFoundException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(FormatController.class)
class FormatControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SpotService spotService;

    private static final SpotResponse FIRST_SPOT = new SpotResponse(
            "cash-6max-100bb",
            "",
            "LJ",
            1.5,
            1,
            1.0,
            List.of(
                    new SpotResponse.Choice(ActionKind.FOLD, null, "LJ:F"),
                    new SpotResponse.Choice(ActionKind.RAISE, 2.5, null)),
            List.of(new double[] {40, 60}));

    @Test
    void returnsTheFormats() throws Exception {
        when(spotService.findFormats())
                .thenReturn(List.of(new FormatResponse("mtt-9max-20bb", "tournament", 9, 20, 1, "approximate", false)));

        mockMvc.perform(get("/api/formats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("mtt-9max-20bb"))
                .andExpect(jsonPath("$[0].gameType").value("tournament"))
                .andExpect(jsonPath("$[0].tableSize").value(9))
                .andExpect(jsonPath("$[0].stackBb").value(20.0))
                .andExpect(jsonPath("$[0].anteBb").value(1.0))
                .andExpect(jsonPath("$[0].available").value(false));
    }

    @Test
    void returnsTheFirstSpotForAnEmptyPath() throws Exception {
        when(spotService.findSpot("cash-6max-100bb", "")).thenReturn(FIRST_SPOT);

        mockMvc.perform(get("/api/formats/cash-6max-100bb/spot"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.actor").value("LJ"))
                .andExpect(jsonPath("$.potBb").value(1.5))
                .andExpect(jsonPath("$.reach").value(1.0))
                .andExpect(jsonPath("$.actions[0].kind").value("fold"))
                .andExpect(jsonPath("$.actions[0].childPath").value("LJ:F"))
                .andExpect(jsonPath("$.actions[1].kind").value("raise"))
                .andExpect(jsonPath("$.actions[1].sizeBb").value(2.5))
                .andExpect(jsonPath("$.strategy[0][1]").value(60.0));
    }

    @Test
    void readsThePathWithSpaces() throws Exception {
        when(spotService.findSpot("cash-6max-100bb", "LJ:F HJ:F")).thenReturn(FIRST_SPOT);

        mockMvc.perform(get("/api/formats/cash-6max-100bb/spot?path=LJ:F+HJ:F")).andExpect(status().isOk());
    }

    @Test
    void answersNotModifiedWhenTheBrowserHasTheSameSpot() throws Exception {
        when(spotService.findSpot("cash-6max-100bb", "")).thenReturn(FIRST_SPOT);

        String etag = mockMvc.perform(get("/api/formats/cash-6max-100bb/spot"))
                .andExpect(header().exists("ETag"))
                .andReturn()
                .getResponse()
                .getHeader("ETag");

        mockMvc.perform(get("/api/formats/cash-6max-100bb/spot").header("If-None-Match", etag))
                .andExpect(status().isNotModified());
    }

    @Test
    void reportsUnknownSpotsAndMalformedPaths() throws Exception {
        when(spotService.findSpot("cash-6max-100bb", "LJ:R9"))
                .thenThrow(new NotFoundException("Spot 'LJ:R9' not found in cash-6max-100bb"));
        when(spotService.findSpot("cash-6max-100bb", "LJ"))
                .thenThrow(new BadRequestException("Invalid path: Step 'LJ' is not POSITION:ACTION"));

        mockMvc.perform(get("/api/formats/cash-6max-100bb/spot").param("path", "LJ:R9"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Spot 'LJ:R9' not found in cash-6max-100bb"));
        mockMvc.perform(get("/api/formats/cash-6max-100bb/spot").param("path", "LJ"))
                .andExpect(status().isBadRequest());
    }
}
