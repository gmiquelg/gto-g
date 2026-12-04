-- Menu names become translation keys; the frontend shows them in the user's language (see src/frontend/src/I18n).
UPDATE menu_item SET name = 'menu.home' WHERE route = '/';
UPDATE menu_item SET name = 'menu.trainer' WHERE route = '/trainer';
UPDATE menu_item SET name = 'menu.study' WHERE route = '/study';
