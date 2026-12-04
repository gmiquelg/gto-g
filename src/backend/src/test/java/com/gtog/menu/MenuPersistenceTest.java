package com.gtog.menu;

import static org.assertj.core.api.Assertions.assertThat;

import com.gtog.common.TestDatabaseConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import(TestDatabaseConfiguration.class)
class MenuPersistenceTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private MenuRepository menuRepository;

    @Test
    void loadsMenuWithItemsInOrder() {
        Menu menu = entityManager.persist(new Menu("MMAIN", "Main menu"));
        entityManager.persist(new MenuItem(menu, "Study", "/study", "book", 3));
        entityManager.persist(new MenuItem(menu, "Home", "/", "home", 1));
        entityManager.persist(new MenuItem(menu, "Trainer", "/trainer", "spade", 2));
        entityManager.flush();
        entityManager.clear();

        assertThat(menuRepository.findByCode("MMAIN"))
                .get()
                .extracting(Menu::getItems)
                .asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.list(MenuItem.class))
                .extracting(MenuItem::getName)
                .containsExactly("Home", "Trainer", "Study");
    }

    @Test
    void unknownCodeIsEmpty() {
        assertThat(menuRepository.findByCode("NOPE")).isEmpty();
    }
}
