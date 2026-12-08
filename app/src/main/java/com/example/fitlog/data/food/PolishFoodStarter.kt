package com.example.fitlog.data.food

import com.example.fitlog.data.local.MealBlock

object PolishFoodStarter {
    private val BREAKFAST_DINNER = setOf(MealBlock.BREAKFAST, MealBlock.DINNER)
    private val BREAKFAST_SNACK = setOf(MealBlock.BREAKFAST, MealBlock.SNACK)
    private val LUNCH_DINNER = setOf(MealBlock.LUNCH, MealBlock.DINNER)
    private val ALL = MealBlock.entries.toSet()

    val items: List<FoodProduct> = listOf(
        // Nabiał i jaja
        FoodProduct("pl_1", "Serek wiejski klasyczny", "Nabiał", 97, 11.0f, 2.0f, 5.0f, 200, BREAKFAST_DINNER),
        FoodProduct("pl_2", "Serek wiejski lekki", "Nabiał", 81, 11.0f, 2.4f, 3.0f, 200, BREAKFAST_DINNER),
        FoodProduct("pl_3", "Skyr naturalny", "Nabiał", 64, 12.0f, 4.1f, 0.2f, 150, BREAKFAST_SNACK),
        FoodProduct("pl_4", "Twaróg półtłusty", "Nabiał", 133, 18.7f, 3.7f, 4.7f, 125, BREAKFAST_DINNER),
        FoodProduct("pl_5", "Twaróg chudy", "Nabiał", 99, 19.8f, 3.5f, 0.5f, 125, BREAKFAST_DINNER),
        FoodProduct("pl_6", "Jajko kurze (całe)", "Jaja", 143, 12.6f, 0.7f, 9.5f, 120, BREAKFAST_DINNER),
        FoodProduct("pl_7", "Jogurt grecki lekki", "Nabiał", 59, 10.0f, 3.6f, 0.4f, 150, BREAKFAST_SNACK),
        FoodProduct("pl_8", "Mozzarella light", "Nabiał", 163, 20.5f, 1.5f, 8.5f, 125, BREAKFAST_DINNER),
        FoodProduct("pl_9", "Kefir naturalny", "Nabiał", 51, 3.4f, 4.7f, 2.0f, 250, BREAKFAST_SNACK, isLiquid = true),
        // Mięso i ryby
        FoodProduct("pl_10", "Pierś z kurczaka (surowa)", "Mięso", 110, 21.5f, 0.0f, 1.3f, 200, LUNCH_DINNER),
        FoodProduct("pl_11", "Pierś z indyka (surowa)", "Mięso", 104, 22.0f, 0.0f, 1.0f, 200, LUNCH_DINNER),
        FoodProduct("pl_12", "Wołowina chuda (polędwica/rostbef)", "Mięso", 135, 21.0f, 0.0f, 5.5f, 180, LUNCH_DINNER),
        FoodProduct("pl_13", "Łosoś świeży", "Ryby", 208, 20.0f, 0.0f, 13.4f, 150, LUNCH_DINNER),
        FoodProduct("pl_14", "Tuńczyk w sosie własnym", "Ryby", 108, 25.0f, 0.0f, 0.8f, 130, LUNCH_DINNER),
        FoodProduct("pl_15", "Szynka z piersi kurczaka/indyka", "Wędliny", 96, 18.0f, 1.5f, 1.8f, 60, BREAKFAST_DINNER),

        // Węglowodany i pieczywo
        FoodProduct("pl_16", "Płatki owsiane górskie", "Zboża", 376, 13.0f, 62.0f, 7.0f, 70, setOf(MealBlock.BREAKFAST)),
        FoodProduct("pl_17", "Ryż basmati / jaśminowy (suchy)", "Zboża", 352, 7.5f, 78.0f, 0.7f, 100, setOf(MealBlock.LUNCH)),
        FoodProduct("pl_18", "Kasza gryczana (sucha)", "Zboża", 343, 13.0f, 69.0f, 3.1f, 100, setOf(MealBlock.LUNCH)),
        FoodProduct("pl_19", "Makaron pełnoziarnisty (suchy)", "Zboża", 348, 13.5f, 65.0f, 2.5f, 100, LUNCH_DINNER),
        FoodProduct("pl_20", "Ziemniaki gotowane", "Warzywa", 77, 2.0f, 17.0f, 0.1f, 250, setOf(MealBlock.LUNCH)),
        FoodProduct("pl_21", "Chleb żytni razowy", "Pieczywo", 223, 5.6f, 45.0f, 1.7f, 80, BREAKFAST_DINNER),
        FoodProduct("pl_22", "Bułka grahamka", "Pieczywo", 258, 8.2f, 52.0f, 1.7f, 70, BREAKFAST_DINNER),
        FoodProduct("pl_23", "Tortilla pełnoziarnista", "Pieczywo", 302, 8.5f, 49.0f, 7.5f, 62, LUNCH_DINNER),

        // Owoce, tłuszcze i odżywki
        FoodProduct("pl_24", "Banan (bez skórki)", "Owoce", 89, 1.1f, 22.8f, 0.3f, 120, BREAKFAST_SNACK),
        FoodProduct("pl_25", "Jabłko", "Owoce", 52, 0.3f, 13.8f, 0.2f, 180, setOf(MealBlock.SNACK)),
        FoodProduct("pl_26", "Borówki amerykańskie", "Owoce", 57, 0.7f, 14.5f, 0.3f, 100, BREAKFAST_SNACK),
        FoodProduct("pl_27", "Awokado", "Tłuszcze", 160, 2.0f, 8.5f, 14.7f, 70, BREAKFAST_DINNER),
        FoodProduct("pl_28", "Masło orzechowe 100%", "Tłuszcze", 588, 25.0f, 14.0f, 50.0f, 20, BREAKFAST_SNACK),
        FoodProduct("pl_29", "Oliwa z oliwek", "Tłuszcze", 884, 0.0f, 0.0f, 100.0f, 10, ALL),
        FoodProduct("pl_30", "Odżywka białkowa WPC", "Suplementy", 390, 78.0f, 6.0f, 6.0f, 30, BREAKFAST_SNACK),

        FoodProduct("pl_31", "Mleko 2%", "Nabiał", 50, 3.3f, 4.8f, 2.0f, 250, BREAKFAST_SNACK, isLiquid = true),
        FoodProduct("pl_32", "Mleko 1,5%", "Nabiał", 45, 3.3f, 4.8f, 1.5f, 250, BREAKFAST_SNACK, isLiquid = true),
        FoodProduct("pl_33", "Napój owsiany bez cukru", "Roślinne", 44, 0.8f, 6.7f, 1.5f, 250, BREAKFAST_SNACK, isLiquid = true)
    )
}