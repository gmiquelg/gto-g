package com.gtog.menu;

import com.gtog.common.error.NotFoundException;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MenuService {

    private final MenuRepository menuRepository;

    public MenuService(MenuRepository menuRepository) {
        this.menuRepository = menuRepository;
    }

    @Transactional(readOnly = true)
    public List<MenuItemResponse> findItems(String code) {
        Menu menu =
                menuRepository.findByCode(code).orElseThrow(() -> new NotFoundException("Menu " + code + " not found"));
        return menu.getItems().stream()
                .sorted(Comparator.comparing(MenuItem::getSortOrder))
                .map(MenuItemResponse::from)
                .toList();
    }
}
