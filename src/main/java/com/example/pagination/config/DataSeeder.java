package com.example.pagination.config;

import com.example.pagination.entity.Product;
import com.example.pagination.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.util.List;

@Configuration
@RequiredArgsConstructor
@Slf4j
public class DataSeeder {

    @Bean
    CommandLineRunner seedDatabase(ProductRepository productRepository) {
        return args -> {
            if (productRepository.count() > 0) {
                log.info("Database already seeded — skipping.");
                return;
            }

            List<Product> products = List.of(
                // Electronics
                product("Apple MacBook Pro 16\"", "M3 Pro chip, 18GB RAM, 512GB SSD", "3499.99", "Electronics", 30, true),
                product("Apple MacBook Air 13\"", "M3 chip, 8GB RAM, 256GB SSD", "1099.99", "Electronics", 60, true),
                product("Dell XPS 15", "Intel Core i9, 32GB RAM, 1TB SSD", "2199.99", "Electronics", 25, true),
                product("HP Spectre x360", "Intel Evo, 16GB RAM, 512GB SSD", "1499.99", "Electronics", 40, true),
                product("Lenovo ThinkPad X1 Carbon", "14\" OLED, 32GB RAM, 1TB SSD", "1899.99", "Electronics", 20, true),
                product("Microsoft Surface Pro 9", "Intel i7, 16GB RAM, 256GB SSD", "1299.99", "Electronics", 35, true),
                product("Samsung Galaxy Tab S9 Ultra", "14.6\" AMOLED, 12GB RAM", "1099.99", "Electronics", 50, true),
                product("iPad Pro 12.9\"", "M2 chip, 256GB, Wi-Fi", "1099.99", "Electronics", 45, true),
                product("Sony WH-1000XM5", "Noise-cancelling wireless headphones", "349.99", "Electronics", 100, true),
                product("Bose QuietComfort 45", "Premium noise-cancelling headphones", "279.99", "Electronics", 80, true),

                // Accessories
                product("Logitech MX Master 3S", "Wireless mouse, ergonomic design", "99.99", "Accessories", 150, true),
                product("Apple Magic Keyboard", "Wireless, Touch ID, numeric keypad", "129.99", "Accessories", 90, true),
                product("Samsung 27\" 4K Monitor", "IPS, 144Hz, USB-C", "599.99", "Accessories", 55, true),
                product("Anker USB-C Hub 10-in-1", "HDMI, USB-A, SD card, PD charging", "49.99", "Accessories", 200, true),
                product("Belkin MagSafe Charger", "15W wireless charging pad", "39.99", "Accessories", 300, true),
                product("CalDigit TS4 Thunderbolt 4 Dock", "18-port Thunderbolt 4 docking station", "349.99", "Accessories", 30, true),
                product("Keychron K2 Mechanical Keyboard", "Compact 75% layout, RGB", "89.99", "Accessories", 75, true),
                product("LG 34\" UltraWide Monitor", "3440x1440 IPS, FreeSync", "799.99", "Accessories", 20, false),

                // Mobile
                product("iPhone 15 Pro Max", "6.7\" Super Retina XDR, 256GB", "1199.99", "Mobile", 70, true),
                product("Samsung Galaxy S24 Ultra", "200MP camera, 512GB storage", "1299.99", "Mobile", 60, true),
                product("Google Pixel 8 Pro", "7-year Android updates, Tensor G3", "999.99", "Mobile", 50, true),
                product("OnePlus 12", "Snapdragon 8 Gen 3, 50W wireless", "799.99", "Mobile", 40, true),
                product("iPhone 15", "6.1\" Super Retina, A16 Bionic, 128GB", "799.99", "Mobile", 90, true),
                product("Samsung Galaxy A54", "Budget flagship, 5000mAh battery", "449.99", "Mobile", 110, true),
                product("Xiaomi 14 Ultra", "Leica co-engineered cameras", "899.99", "Mobile", 30, false),

                // Gaming
                product("PlayStation 5 Console", "4K gaming, DualSense controller", "499.99", "Gaming", 15, true),
                product("Xbox Series X", "4K 120fps gaming, 1TB SSD", "499.99", "Gaming", 10, true),
                product("Nintendo Switch OLED", "7\" OLED screen, enhanced audio", "349.99", "Gaming", 45, true),
                product("Razer DeathAdder V3 Pro", "Wireless gaming mouse, 30K DPI", "149.99", "Gaming", 80, true),
                product("SteelSeries Arctis Nova Pro", "Hi-Fi gaming headset, ANC", "249.99", "Gaming", 55, true),

                // Home Office
                product("Autonomous SmartDesk Pro", "Motorized sit-stand desk", "599.99", "Home Office", 20, true),
                product("Herman Miller Aeron Chair", "Ergonomic office chair, PostureFit SL", "1495.00", "Home Office", 10, true),
                product("Elgato Key Light Air", "Professional LED panel for streaming", "129.99", "Home Office", 60, true),
                product("Jabra Evolve2 85", "Wireless business headset, ANC", "449.99", "Home Office", 35, true),
                product("Brother HL-L8360CDW", "Color laser printer, duplex", "349.99", "Home Office", 25, false)
            );

            productRepository.saveAll(products);
            log.info("Seeded {} products into the database.", products.size());
        };
    }

    private Product product(String name, String description, String price,
                            String category, int stock, boolean active) {
        return Product.builder()
                .name(name)
                .description(description)
                .price(new BigDecimal(price))
                .category(category)
                .stock(stock)
                .active(active)
                .build();
    }
}
