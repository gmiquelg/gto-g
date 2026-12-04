package com.gtog;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gtog.common.TestDatabaseConfiguration;
import com.gtog.position.Position;
import com.gtog.position.PositionRepository;
import com.gtog.study.Range;
import com.gtog.study.RangeRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** Full application against the MySQL test database: wiring, Flyway schema validation and the Study save flow. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestDatabaseConfiguration.class)
@Transactional
class GtogApplicationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PositionRepository positionRepository;

    @Autowired
    private RangeRepository rangeRepository;

    @Test
    void healthIsUp() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void savesAndReadsHandActions() throws Exception {
        Position utg = positionRepository.save(new Position("LJ", 6, 1));
        Range range = rangeRepository.save(new Range(utg.getId(), null, "RFI", "Raise first in", 1));
        String actionsUrl = "/api/study/ranges/" + range.getId() + "/actions";

        mockMvc.perform(
                        put("/api/study/ranges/" + range.getId() + "/hands/14/actions")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "[{\"action\": \"raise\", \"frequency\": 70}, {\"action\": \"call\", \"frequency\": 30}]"))
                .andExpect(status().isOk());

        mockMvc.perform(get(actionsUrl))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].handId").value(14))
                .andExpect(jsonPath("$[0].action").value("raise"))
                .andExpect(jsonPath("$[0].frequency").value(70.0));
    }

    @Test
    void unknownPathReturns404WithDetail() throws Exception {
        mockMvc.perform(get("/api/does-not-exist"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Resource not found"));
    }
}
