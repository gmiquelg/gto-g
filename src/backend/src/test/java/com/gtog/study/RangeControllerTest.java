package com.gtog.study;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gtog.common.error.BadRequestException;
import com.gtog.common.error.NotFoundException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(RangeController.class)
class RangeControllerTest {

    private static final String VALID_BODY = """
            [{"action": "raise", "frequency": 60}, {"action": "fold", "frequency": 40}]
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RangeService rangeService;

    @Test
    void returnsRangesFilteredByHeroPosition() throws Exception {
        when(rangeService.findRanges(3L)).thenReturn(List.of(new RangeResponse(7L, 3L, null, "RFI", "Open", 1)));

        mockMvc.perform(get("/api/study/ranges").param("heroPositionId", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(7))
                .andExpect(jsonPath("$[0].heroPositionId").value(3))
                .andExpect(jsonPath("$[0].situationType").value("RFI"))
                .andExpect(jsonPath("$[0].description").value("Open"))
                .andExpect(jsonPath("$[0].order").value(1));
    }

    @Test
    void returnsAllRangesWithoutFilter() throws Exception {
        when(rangeService.findRanges(null)).thenReturn(List.of());

        mockMvc.perform(get("/api/study/ranges"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void returnsRangeActionsWithLowercaseAction() throws Exception {
        when(rangeService.findActions(7L))
                .thenReturn(List.of(new RangeActionResponse(1L, 7L, 14, Action.RAISE, 100.0)));

        mockMvc.perform(get("/api/study/ranges/7/actions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].handId").value(14))
                .andExpect(jsonPath("$[0].rangeId").value(7))
                .andExpect(jsonPath("$[0].action").value("raise"))
                .andExpect(jsonPath("$[0].frequency").value(100.0));
    }

    @Test
    void unknownRangeReturns404() throws Exception {
        when(rangeService.findActions(99L)).thenThrow(new NotFoundException("Range 99 not found"));

        mockMvc.perform(get("/api/study/ranges/99/actions"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Range 99 not found"));
    }

    @Test
    void savesHandActions() throws Exception {
        when(rangeService.replaceHandActions(eq(7L), eq(14), any()))
                .thenReturn(List.of(
                        new RangeActionResponse(1L, 7L, 14, Action.RAISE, 60.0),
                        new RangeActionResponse(2L, 7L, 14, Action.FOLD, 40.0)));

        mockMvc.perform(put("/api/study/ranges/7/hands/14/actions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[1].action").value("fold"));
    }

    @Test
    void ignoresExtraFieldsSentByTheClient() throws Exception {
        when(rangeService.replaceHandActions(eq(7L), eq(1), any())).thenReturn(List.of());

        mockMvc.perform(put("/api/study/ranges/7/hands/1/actions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                [{"handId": 1, "rangeId": 7, "action": "fold", "frequency": 100}]
                                """))
                .andExpect(status().isOk());
    }

    @Test
    void rejectsHandIdOutOfRange() throws Exception {
        mockMvc.perform(put("/api/study/ranges/7/hands/170/actions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("handId must be between 1 and 169"));
        verifyNoInteractions(rangeService);
    }

    @Test
    void rejectsEmptyBody() throws Exception {
        mockMvc.perform(put("/api/study/ranges/7/hands/14/actions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[]"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("at least one action is required"));
    }

    @Test
    void rejectsFrequencyAbove100() throws Exception {
        mockMvc.perform(put("/api/study/ranges/7/hands/14/actions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[{\"action\": \"raise\", \"frequency\": 120}]"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("frequency must be between 0 and 100"));
    }

    @Test
    void rejectsUnknownAction() throws Exception {
        mockMvc.perform(put("/api/study/ranges/7/hands/14/actions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[{\"action\": \"check\", \"frequency\": 100}]"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Malformed request"));
    }

    @Test
    void returnsServiceValidationErrors() throws Exception {
        when(rangeService.replaceHandActions(anyLong(), anyInt(), any()))
                .thenThrow(new BadRequestException("Frequencies must sum to 100, got 90.0"));

        mockMvc.perform(put("/api/study/ranges/7/hands/14/actions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Frequencies must sum to 100, got 90.0"));
    }

    @Test
    void nonNumericIdReturns400() throws Exception {
        mockMvc.perform(get("/api/study/ranges/abc/actions")).andExpect(status().isBadRequest());
    }
}
