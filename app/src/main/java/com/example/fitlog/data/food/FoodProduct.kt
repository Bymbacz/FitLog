package com.example.fitlog.data.food

import com.example.fitlog.data.local.MealBlock

data class FoodProduct(
    val id: String,
    val name: String,
    val brand: String = "",
    val kcalPer100g: Int,
    val proteinPer100g: Float,
    val carbsPer100g: Float,
    val fatPer100g: Float,
    val defaultPortionG: Int = 100,
    val suggestedBlocks: Set<MealBlock> = MealBlock.entries.toSet(),
    val isOnline: Boolean = false,
    val isLiquid: Boolean = false
) {
    fun scaledKcal(grams: Int): Int = ((kcalPer100g * grams) / 100f).toInt()
    fun scaledProtein(grams: Int): Int = ((proteinPer100g * grams) / 100f).toInt()
    fun scaledCarbs(grams: Int): Int = ((carbsPer100g * grams) / 100f).toInt()
    fun scaledFat(grams: Int): Int = ((fatPer100g * grams) / 100f).toInt()
}