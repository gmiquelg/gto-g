package com.gtog.menu;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.gtog.common.error.NotFoundException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MenuServiceTest {

    @Mock
    private MenuRepository menuRepository;

    @InjectMocks
    private MenuService menuService;

    @Test
    void returnsItemsSortedByOrder() {
        Menu menu = new Menu("MMAIN", "Main");
        menu.getItems().add(new MenuItem(menu, "Study", "/study", "book", 3));
        menu.getItems().add(new MenuItem(menu, "Home", "/", "home", 1));
        when(menuRepository.findByCode("MMAIN")).thenReturn(Optional.of(menu));

        List<MenuItemResponse> items = menuService.findItems("MMAIN");

        assertThat(items).extracting(MenuItemResponse::name).containsExactly("Home", "Study");
        assertThat(items.getFirst().icon()).isEqualTo("home");
    }

    @Test
    void unknownMenuIsNotFound() {
        when(menuRepository.findByCode("NOPE")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> menuService.findItems("NOPE"))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("NOPE");
    }
}
