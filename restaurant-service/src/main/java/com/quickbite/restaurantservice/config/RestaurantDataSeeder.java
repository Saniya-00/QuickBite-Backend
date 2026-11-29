package com.quickbite.restaurantservice.config;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.quickbite.restaurantservice.entity.MenuItem;
import com.quickbite.restaurantservice.entity.Restaurant;
import com.quickbite.restaurantservice.repository.MenuItemRepository;
import com.quickbite.restaurantservice.repository.RestaurantRepository;

@Component
public class RestaurantDataSeeder implements CommandLineRunner {

	private final RestaurantRepository restaurantRepository;
	private final MenuItemRepository menuItemRepository;

	public RestaurantDataSeeder(RestaurantRepository restaurantRepository, MenuItemRepository menuItemRepository) {
		this.restaurantRepository = restaurantRepository;
		this.menuItemRepository = menuItemRepository;
	}

	@Override
	@Transactional
	public void run(String... args) {
		if (restaurantRepository.count() > 0) {
			return;
		}

		Restaurant spice = restaurantRepository.save(
				new Restaurant("The Grand Spice Bazaar", "Heritage Quarter, 42 King Street", 2L));
		Restaurant naples = restaurantRepository.save(
				new Restaurant("Little Naples Trattoria", "Artisan District, 18 Via Roma"));
		Restaurant tokyo = restaurantRepository.save(
				new Restaurant("Tokyo Drift Sushi & Ramen", "Downtown Hub, 88 Neon Alley"));
		Restaurant green = restaurantRepository.save(
				new Restaurant("Green Goddess Botanical Kitchen", "Uptown Gardens, 102 Park Avenue"));
		Restaurant velvet = restaurantRepository.save(
				new Restaurant("Velvet & Crumb French Bakery", "Market Square, 5 Boulangerie Way"));

		menuItemRepository.saveAll(List.of(
				new MenuItem(spice, "Slow-Simmered Dum Handi Biryani", new BigDecimal("24.00"), true),
				new MenuItem(spice, "Smoked Paneer Tikka Angara", new BigDecimal("18.00"), true),
				new MenuItem(spice, "Truffle Butter Garlic Naan", new BigDecimal("6.50"), true),
				new MenuItem(spice, "Old Delhi Style Butter Chicken Bowl", new BigDecimal("22.00"), true),
				new MenuItem(spice, "Rose Petal & Cardamom Kulfi", new BigDecimal("8.50"), true),

				new MenuItem(naples, "Woodfired Truffle Burrata Pizza", new BigDecimal("26.00"), true),
				new MenuItem(naples, "Wild Mushroom Tagliatelle", new BigDecimal("22.50"), true),
				new MenuItem(naples, "San Marzano Margherita D.O.P.", new BigDecimal("19.00"), true),
				new MenuItem(naples, "Crispy Calamari Fritti", new BigDecimal("15.00"), true),
				new MenuItem(naples, "Classic Espresso Tiramisu", new BigDecimal("9.50"), true),

				new MenuItem(tokyo, "24-Hour Rich Tonkotsu Ramen", new BigDecimal("21.00"), true),
				new MenuItem(tokyo, "Torched Salmon & Truffle Nigiri", new BigDecimal("23.50"), true),
				new MenuItem(tokyo, "Crispy Wagyu Beef Gyoza", new BigDecimal("14.00"), true),
				new MenuItem(tokyo, "Spicy Sesame Tan Tan Men", new BigDecimal("19.50"), true),
				new MenuItem(tokyo, "Matcha Crepe Cake", new BigDecimal("9.00"), true),

				new MenuItem(green, "Avocado & Ancient Grain Harvest Bowl", new BigDecimal("17.50"), true),
				new MenuItem(green, "Crispy Za'atar Cauliflower Steaks", new BigDecimal("16.00"), true),
				new MenuItem(green, "Superfood Acai & Dragonfruit Bowl", new BigDecimal("13.50"), true),
				new MenuItem(green, "Cold-Pressed Green Glow Elixir", new BigDecimal("7.50"), true),

				new MenuItem(velvet, "Artisan Almond Croissant Duo", new BigDecimal("9.00"), true),
				new MenuItem(velvet, "Salted Caramel Valrhona Tart", new BigDecimal("8.50"), true),
				new MenuItem(velvet, "Pain Au Chocolat Grand Cru", new BigDecimal("6.00"), true),
				new MenuItem(velvet, "Madagascan Vanilla Bean Mille-Feuille", new BigDecimal("10.50"), true)));
	}
}

