package com.gtog;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gtog.common.TestDatabaseConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** Full application against the MySQL test database: wiring, Flyway schema validation and the read API. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestDatabaseConfiguration.class)
@Transactional
class GtogApplicationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void healthIsUp() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void listsTheFormatsAndAnswersComingSoonForAFormatWithoutSpots() throws Exception {
        mockMvc.perform(get("/api/formats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(17))
                .andExpect(jsonPath("$[0].code").value("cash-6max-100bb"));
        mockMvc.perform(get("/api/formats/mtt-6max-20bb/spot").param("path", ""))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Format mtt-6max-20bb has no spots yet (coming soon)"));
    }

    @Test
    void theOldRangesApiIsGone() throws Exception {
        mockMvc.perform(get("/api/study/ranges")).andExpect(status().isNotFound());
    }

    @Test
    void unknownPathReturns404WithDetail() throws Exception {
        mockMvc.perform(get("/api/does-not-exist"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Resource not found"));
    }
}
