package com.example.fitlog.data.workout

import com.example.fitlog.data.local.WorkoutType

data class ExerciseCatalogItem(
    val name: String,
    val muscleGroup: String
)

object PolishExerciseCatalog {

    val strengthExercises: List<ExerciseCatalogItem> = listOf(
        // Klatka piersiowa
        ExerciseCatalogItem("Wyciskanie sztangi na ławce płaskiej", "Klatka"),
        ExerciseCatalogItem("Wyciskanie hantli na ławce skośnej", "Klatka"),
        ExerciseCatalogItem("Pompki na poręczach (dipy)", "Klatka"),
        ExerciseCatalogItem("Rozpiętki na maszynie / bramie", "Klatka"),
        ExerciseCatalogItem("Pompki klasyczne", "Klatka"),

        // Plecy
        ExerciseCatalogItem("Podciąganie na drążku nachwytem", "Plecy"),
        ExerciseCatalogItem("Wiosłowanie sztangą w opadzie", "Plecy"),
        ExerciseCatalogItem("Wiosłowanie hantlem jednorącz", "Plecy"),
        ExerciseCatalogItem("Ściąganie drążka wyciągu górnego", "Plecy"),
        ExerciseCatalogItem("Przyciąganie uchwytu wyciągu dolnego", "Plecy"),
        ExerciseCatalogItem("Face pull na wyciągu", "Plecy"),

        // Nogi i pośladki
        ExerciseCatalogItem("Przysiad ze sztangą na plecach", "Nogi"),
        ExerciseCatalogItem("Martwy ciąg klasyczny", "Nogi"),
        ExerciseCatalogItem("Martwy ciąg rumuński (RDL)", "Nogi"),
        ExerciseCatalogItem("Przysiad bułgarski z hantlami", "Nogi"),
        ExerciseCatalogItem("Wypychanie nóg na suwnicy", "Nogi"),
        ExerciseCatalogItem("Uginanie nóg na maszynie (dwugłowe)", "Nogi"),
        ExerciseCatalogItem("Wyprosty nóg na maszynie (czworogłowe)", "Nogi"),
        ExerciseCatalogItem("Hip thrust ze sztangą", "Nogi"),
        ExerciseCatalogItem("Wspięcia na palce (łydki)", "Nogi"),

        // Barki
        ExerciseCatalogItem("Wyciskanie żołnierskie (OHP)", "Barki"),
        ExerciseCatalogItem("Wyciskanie hantli siedząc", "Barki"),
        ExerciseCatalogItem("Wznosy hantli bokiem", "Barki"),
        ExerciseCatalogItem("Odwrotne rozpiętki (tył barku)", "Barki"),

        // Ramiona
        ExerciseCatalogItem("Uginanie ramion ze sztangą łamaną", "Ramiona"),
        ExerciseCatalogItem("Uginanie młotkowe z hantlami", "Ramiona"),
        ExerciseCatalogItem("Prostowanie ramion na wyciągu (triceps)", "Ramiona"),
        ExerciseCatalogItem("Wyciskanie francuskie", "Ramiona"),

        // Brzuch / Core
        ExerciseCatalogItem("Unoszenie nóg w zwisie na drążku", "Brzuch"),
        ExerciseCatalogItem("Allahy (skłony na wyciągu górnym)", "Brzuch"),
        ExerciseCatalogItem("Deska (Plank)", "Brzuch"),
        ExerciseCatalogItem("Kółko (Ab wheel)", "Brzuch")
    )

    val muscleGroups: List<String> = listOf("Klatka", "Plecy", "Nogi", "Barki", "Ramiona", "Brzuch")

    fun presetsFor(type: WorkoutType): List<String> = when (type) {
        WorkoutType.CLIMBING -> listOf("Obwody", "Maksy (Siła)", "Technika", "Bouldering", "Lina")
        WorkoutType.RUNNING -> listOf("Rozbieganie", "Interwały", "Bieg długi", "Tempo", "Bieżnia")
        WorkoutType.SKATING -> listOf("Rekreacja", "Szybkościowe", "Technika", "Hokej")
        WorkoutType.SKIING -> listOf("Stok", "Skitour", "Biegówki", "Freeride")
        WorkoutType.CYCLING -> listOf("Szosa", "MTB / Teren", "Trenażer", "Interwały")
        WorkoutType.HIKING -> listOf("Szlak górski", "Szybki marsz", "Spacer regeneracyjny")
        WorkoutType.CARDIO -> listOf("Orbitrek", "Ergometr wioślarski", "HIIT", "Skakanka")
        WorkoutType.OTHER -> listOf("Trening ogólny", "Mobilność / Stretching", "Gry zespołowe")
        WorkoutType.STRENGTH -> listOf("FBW", "Push", "Pull", "Legs", "Upper / Lower")
        WorkoutType.SWIMMING -> listOf("Kraul", "Żabka", "Grzbiet", "Mieszany")
    }
}