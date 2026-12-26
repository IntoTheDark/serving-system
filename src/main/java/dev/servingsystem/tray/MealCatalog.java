package dev.servingsystem.tray;

import dev.servingsystem.block.BowlGeometry;
import java.util.List;
import vectorwing.farmersdelight.common.registry.ModItems;

// Generated from tools/meals.txt. IDs are part of the world save format.
public final class MealCatalog {
    private MealCatalog() {}
    static final float[] WIDTH = {BowlGeometry.WIDTH, 10, 10, 10, 14, 8, 8, 8, 8, 8, 8, 8, 8, 8, 10, 14, 14, 10, 8, 8, 8, 8, 8, 8, 8, 8, 8, 14, 14, 14, 8, 14, 14, 8, 8, 8};
    public static float width(int kind) { return WIDTH[kind]; }
    public static List<String> names() {
        return List.of("apple_cider",
            "hot_cocoa",
            "melon_juice",
            "bacon_and_eggs",
            "baked_cod_stew",
            "beef_stew",
            "bone_broth",
            "chicken_soup",
            "cooked_rice",
            "dog_food",
            "fish_stew",
            "fruit_salad",
            "gleaming_salad",
            "glow_berry_custard",
            "grilled_salmon",
            "honey_glazed_ham",
            "milk",
            "mixed_salad",
            "mushroom_rice",
            "nether_salad",
            "noodle_soup",
            "onion_soup",
            "pasta_with_meatballs",
            "pasta_with_mutton_chop",
            "pumpkin_soup",
            "ratatouille",
            "roast_chicken",
            "roasted_mutton_chops",
            "shepherds_pie",
            "squid_ink_pasta",
            "steak_and_potatoes",
            "stuffed_pumpkin",
            "tomato_sauce",
            "vegetable_noodles",
            "vegetable_soup");
    }

    static void register() {
        Trays.registerMeal(1, "apple_cider", ModItems.APPLE_CIDER, "bottle", 11.25);
        Trays.registerMeal(2, "hot_cocoa", ModItems.HOT_COCOA, "bottle", 10.5);
        Trays.registerMeal(3, "melon_juice", ModItems.MELON_JUICE, "bottle", 11.0);
        Trays.registerMeal(4, "bacon_and_eggs", ModItems.BACON_AND_EGGS, "plate", 3.625);
        Trays.registerMeal(5, "baked_cod_stew", ModItems.BAKED_COD_STEW, "bowl", 5.375);
        Trays.registerMeal(6, "beef_stew", ModItems.BEEF_STEW, "bowl", 5.25);
        Trays.registerMeal(7, "bone_broth", ModItems.BONE_BROTH, "bowl", 6.25);
        Trays.registerMeal(8, "chicken_soup", ModItems.CHICKEN_SOUP, "bowl", 5.25);
        Trays.registerMeal(9, "cooked_rice", ModItems.COOKED_RICE, "bowl", 5.25);
        Trays.registerMeal(10, "dog_food", ModItems.DOG_FOOD, "bowl", 5.625);
        Trays.registerMeal(11, "fish_stew", ModItems.FISH_STEW, "bowl", 5.25);
        Trays.registerMeal(12, "fruit_salad", ModItems.FRUIT_SALAD, "bowl", 6.5);
        Trays.registerMeal(13, "gleaming_salad", ModItems.GLEAMING_SALAD, "bowl", 6.5);
        Trays.registerMeal(14, "glow_berry_custard", ModItems.GLOW_BERRY_CUSTARD, "bottle", 10.75);
        Trays.registerMeal(15, "grilled_salmon", ModItems.GRILLED_SALMON, "plate", 4);
        Trays.registerMeal(16, "honey_glazed_ham", ModItems.HONEY_GLAZED_HAM, "plate", 6.25);
        Trays.registerMeal(17, "milk", ModItems.MILK_BOTTLE, "bottle", 10);
        Trays.registerMeal(18, "mixed_salad", ModItems.MIXED_SALAD, "bowl", 6.5);
        Trays.registerMeal(19, "mushroom_rice", ModItems.MUSHROOM_RICE, "bowl", 6.5);
        Trays.registerMeal(20, "nether_salad", ModItems.NETHER_SALAD, "bowl", 6.0);
        Trays.registerMeal(21, "noodle_soup", ModItems.NOODLE_SOUP, "bowl", 5.875);
        Trays.registerMeal(22, "onion_soup", ModItems.ONION_SOUP, "bowl", 5.25);
        Trays.registerMeal(23, "pasta_with_meatballs", ModItems.PASTA_WITH_MEATBALLS, "bowl", 5.875);
        Trays.registerMeal(24, "pasta_with_mutton_chop", ModItems.PASTA_WITH_MUTTON_CHOP, "bowl", 5.875);
        Trays.registerMeal(25, "pumpkin_soup", ModItems.PUMPKIN_SOUP, "bowl", 5.25);
        Trays.registerMeal(26, "ratatouille", ModItems.RATATOUILLE, "bowl", 5.25);
        Trays.registerMeal(27, "roast_chicken", ModItems.ROAST_CHICKEN, "plate", 6);
        Trays.registerMeal(28, "roasted_mutton_chops", ModItems.ROASTED_MUTTON_CHOPS, "plate", 4.75);
        Trays.registerMeal(29, "shepherds_pie", ModItems.SHEPHERDS_PIE, "plate", 6.125);
        Trays.registerMeal(30, "squid_ink_pasta", ModItems.SQUID_INK_PASTA, "bowl", 5.875);
        Trays.registerMeal(31, "steak_and_potatoes", ModItems.STEAK_AND_POTATOES, "plate", 4.75);
        Trays.registerMeal(32, "stuffed_pumpkin", ModItems.STUFFED_PUMPKIN, "plate", 8);
        Trays.registerMeal(33, "tomato_sauce", ModItems.TOMATO_SAUCE, "bowl", 4.25);
        Trays.registerMeal(34, "vegetable_noodles", ModItems.VEGETABLE_NOODLES, "bowl", 5.875);
        Trays.registerMeal(35, "vegetable_soup", ModItems.VEGETABLE_SOUP, "bowl", 5.25);
    }
}
