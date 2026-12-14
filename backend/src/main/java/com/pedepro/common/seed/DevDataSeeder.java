package com.pedepro.common.seed;

import com.pedepro.auth.User;
import com.pedepro.auth.UserRepository;
import com.pedepro.auth.UserRole;
import com.pedepro.menu.Category;
import com.pedepro.menu.CategoryRepository;
import com.pedepro.menu.MenuItem;
import com.pedepro.menu.MenuItemRepository;
import com.pedepro.restaurant.PlanType;
import com.pedepro.restaurant.Restaurant;
import com.pedepro.restaurant.RestaurantRepository;
import java.math.BigDecimal;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("dev")
public class DevDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DevDataSeeder.class);

    private final RestaurantRepository restaurantRepository;
    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final MenuItemRepository menuItemRepository;
    private final PasswordEncoder passwordEncoder;

    public DevDataSeeder(
            RestaurantRepository restaurantRepository,
            UserRepository userRepository,
            CategoryRepository categoryRepository,
            MenuItemRepository menuItemRepository,
            PasswordEncoder passwordEncoder) {
        this.restaurantRepository = restaurantRepository;
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
        this.menuItemRepository = menuItemRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seedIfAbsent();
    }

    public void seedIfAbsent() {
        seedBurgerDoZe();
        seedAcaiDaPraca();
    }

    private void seedBurgerDoZe() {
        String slug = "burger-do-ze";
        if (restaurantRepository.existsBySlug(slug)) {
            log.debug("Skipping dev seed for '{}' (already exists)", slug);
            return;
        }

        Restaurant restaurant = restaurantRepository.save(
                new Restaurant("Burger do Zé", slug, PlanType.FREE, "5511999991111", new BigDecimal("6.50"), true));

        userRepository.save(new User(
                restaurant,
                "José \"Zé\" Silva",
                "ze@burgerdoze.com.br",
                passwordEncoder.encode("pedepro123"),
                UserRole.OWNER));

        Category burgers = categoryRepository.save(new Category(restaurant, "Burgers Artesanais"));
        Category sides = categoryRepository.save(new Category(restaurant, "Acompanhamentos"));
        Category drinks = categoryRepository.save(new Category(restaurant, "Bebidas"));

        menuItemRepository.saveAll(List.of(
                new MenuItem(
                        restaurant,
                        burgers,
                        "X-Bacon do Zé",
                        "Pão brioche, blend 180g, bacon crocante, queijo cheddar e maionese da casa",
                        new BigDecimal("32.90"),
                        null,
                        true),
                new MenuItem(
                        restaurant,
                        burgers,
                        "Clássico da Casa",
                        "Pão brioche, blend 160g, queijo prato, alface americana, tomate e molho especial",
                        new BigDecimal("27.90"),
                        null,
                        true),
                new MenuItem(
                        restaurant,
                        burgers,
                        "Smash Duplo Cheddar",
                        "Dois smash burgers 90g, cheddar cremoso e cebola caramelizada",
                        new BigDecimal("34.90"),
                        null,
                        true),
                new MenuItem(
                        restaurant,
                        burgers,
                        "Burger Vegano Grão-de-Bico",
                        "Hambúrguer artesanal de grão-de-bico, rúcula, tomate seco e molho tahine",
                        new BigDecimal("29.90"),
                        null,
                        false),
                new MenuItem(
                        restaurant,
                        sides,
                        "Batata Frita Rústica",
                        "Porção 300g com páprica defumada e alecrim",
                        new BigDecimal("16.90"),
                        null,
                        true),
                new MenuItem(
                        restaurant,
                        sides,
                        "Onion Rings",
                        "Anéis de cebola empanados crocantes com molho barbecue",
                        new BigDecimal("18.90"),
                        null,
                        true),
                new MenuItem(
                        restaurant,
                        drinks,
                        "Refrigerante Lata 350ml",
                        "Coca-Cola, Guaraná Antarctica ou Sprite",
                        new BigDecimal("7.00"),
                        null,
                        true),
                new MenuItem(
                        restaurant,
                        drinks,
                        "Suco Natural de Laranja 500ml",
                        "Feito na hora, sem adição de açúcar",
                        new BigDecimal("11.50"),
                        null,
                        true)));

        log.info("Seeded dev restaurant '{}' with 8 menu items", slug);
    }

    private void seedAcaiDaPraca() {
        String slug = "acai-da-praca";
        if (restaurantRepository.existsBySlug(slug)) {
            log.debug("Skipping dev seed for '{}' (already exists)", slug);
            return;
        }

        Restaurant restaurant = restaurantRepository.save(
                new Restaurant("Açaí da Praça", slug, PlanType.PRO, "5585988882222", new BigDecimal("5.00"), true));

        userRepository.save(new User(
                restaurant,
                "Marina Costa",
                "marina@acaidapraca.com.br",
                passwordEncoder.encode("pedepro123"),
                UserRole.OWNER));

        Category bowls = categoryRepository.save(new Category(restaurant, "Tigelas de Açaí"));
        Category creams = categoryRepository.save(new Category(restaurant, "Cremes & Vitaminas"));
        Category drinks = categoryRepository.save(new Category(restaurant, "Bebidas"));

        menuItemRepository.saveAll(List.of(
                new MenuItem(
                        restaurant,
                        bowls,
                        "Açaí Tradicional 300ml",
                        "Açaí puro batido com banana, granola artesanal e leite condensado",
                        new BigDecimal("18.00"),
                        null,
                        true),
                new MenuItem(
                        restaurant,
                        bowls,
                        "Açaí Turbinado 500ml",
                        "Açaí cremoso com morango, banana, leite em pó, paçoca e creme de avelã",
                        new BigDecimal("26.50"),
                        null,
                        true),
                new MenuItem(
                        restaurant,
                        bowls,
                        "Açaí Zero Açúcar 400ml",
                        "Açaí adoçado com stevia, chia, morango e coco ralado",
                        new BigDecimal("23.00"),
                        null,
                        true),
                new MenuItem(
                        restaurant,
                        creams,
                        "Creme de Cupuaçu 400ml",
                        "Creme artesanal de cupuaçu com castanha-de-caju triturada",
                        new BigDecimal("22.00"),
                        null,
                        true),
                new MenuItem(
                        restaurant,
                        creams,
                        "Vitamina de Açaí com Guaraná 500ml",
                        "Batida energética com xarope de guaraná e amendoim",
                        new BigDecimal("19.50"),
                        null,
                        true),
                new MenuItem(
                        restaurant,
                        drinks,
                        "Água de Coco 500ml",
                        "Natural e bem gelada",
                        new BigDecimal("8.50"),
                        null,
                        true),
                new MenuItem(
                        restaurant,
                        drinks,
                        "Água Mineral 500ml",
                        "Com ou sem gás",
                        new BigDecimal("4.50"),
                        null,
                        true)));

        log.info("Seeded dev restaurant '{}' with 7 menu items", slug);
    }
}
