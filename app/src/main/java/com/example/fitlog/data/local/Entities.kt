package com.example.fitlog.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter

enum class MealBlock(val label: String) {
    BREAKFAST("Śniadanie"),
    LUNCH("Obiad"),
    DINNER("Kolacja"),
    SNACK("Przekąski")
}

class FitLogConverters {
    @TypeConverter
    fun fromMealBlock(value: MealBlock): String = value.name

    @TypeConverter
    fun toMealBlock(value: String): MealBlock = MealBlock.valueOf(value)

    @TypeConverter
    fun fromMealBlockSet(blocks: Set<MealBlock>): String =
        blocks.joinToString(",") { it.name }

    @TypeConverter
    fun toMealBlockSet(raw: String): Set<MealBlock> =
        if (raw.isBlank()) {
            MealBlock.entries.toSet()
        } else {
            raw.split(",").mapNotNull { runCatching { MealBlock.valueOf(it) }.getOrNull() }.toSet()
        }
}

@Entity(tableName = "meal_entries")
data class MealEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val timeMinutesOfDay: Int, // np. 8:30 -> 510 (łatwe sortowanie i formatowanie)
    val block: MealBlock,
    val name: String,
    val kcal: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int
) {
    fun formattedTime(): String {
        val h = (timeMinutesOfDay / 60).coerceIn(0, 23)
        val m = (timeMinutesOfDay % 60).coerceIn(0, 59)
        return "%02d:%02d".format(h, m)
    }
}

@Entity(tableName = "meal_templates")
data class MealTemplate(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val brand: String = "",
    val kcal: Int,                 // na 100g/ml (gdy isPer100Unit = true) LUB na 1 porcję (gdy false)
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
    val defaultServingG: Int = 100, // waga 1 opakowania / sztuki (np. Skyr = 150g)
    val isPer100Unit: Boolean = true,
    val isLiquid: Boolean = false,
    val allowedBlocks: Set<MealBlock> = MealBlock.entries.toSet()
)

@Entity(tableName = "daily_habits")
data class DailyHabits(
    @PrimaryKey val dateEpochDay: Long,
    val waterMl: Int = 0,
    val waterGoalMl: Int = 2500,
    val stepsCount: Int = 0
)

@Entity(tableName = "supplement_items")
data class SupplementItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val dosage: String,
    val isActive: Boolean = true
)

@Entity(
    tableName = "supplement_logs",
    primaryKeys = ["dateEpochDay", "supplementId"]
)
data class SupplementLog(
    val dateEpochDay: Long,
    val supplementId: Long,
    val takenAtMillis: Long = System.currentTimeMillis()
)