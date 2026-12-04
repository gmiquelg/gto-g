package com.gtog.menu;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gtog.common.error.NotFoundException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(MenuController.class)
class MenuControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MenuService menuService;

    @Test
    void returnsMenuItems() throws Exception {
        when(menuService.findItems("MMAIN")).thenReturn(List.of(new MenuItemResponse(1L, "Home", "/", "home", 1)));

        mockMvc.perform(get("/api/menus/MMAIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Home"))
                .andExpect(jsonPath("$[0].route").value("/"))
                .andExpect(jsonPath("$[0].icon").value("home"))
                .andExpect(jsonPath("$[0].order").value(1));
    }

    @Test
    void unknownMenuReturns404WithDetail() throws Exception {
        when(menuService.findItems("NOPE")).thenThrow(new NotFoundException("Menu NOPE not found"));

        mockMvc.perform(get("/api/menus/NOPE"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Menu NOPE not found"));
    }
}
