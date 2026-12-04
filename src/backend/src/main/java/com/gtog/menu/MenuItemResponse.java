package com.gtog.menu;

public record MenuItemResponse(Long id, String name, String route, String icon, Integer order) {

    static MenuItemResponse from(MenuItem item) {
        return new MenuItemResponse(item.getId(), item.getName(), item.getRoute(), item.getIcon(), item.getSortOrder());
    }
}
