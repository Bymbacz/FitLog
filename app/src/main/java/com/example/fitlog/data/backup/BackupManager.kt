package com.example.fitlog.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.fitlog.data.local.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class BackupManager(
    private val context: Context,
    private val database: AppDatabase
) {
    suspend fun exportToUri(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val fitDao = database.fitLogDao()
            val workoutDao = database.workoutDao()
            val progressDao = database.progressDao()

            val root = JSONObject().apply {
                put("schemaVersion", 1)
                put("exportedAtMillis", System.currentTimeMillis())

                put("meals", JSONArray().apply {
                    fitDao.getAllMealsOnce().forEach { m ->
                        put(JSONObject().apply {
                            put("dateEpochDay", m.dateEpochDay)
                            put("timeMinutesOfDay", m.timeMinutesOfDay)
                            put("block", m.block.name)
                            put("name", m.name)
                            put("kcal", m.kcal)
                            put("proteinG", m.proteinG)
                            put("carbsG", m.carbsG)
                            put("fatG", m.fatG)
                        })
                    }
                })

                put("mealTemplates", JSONArray().apply {
                    fitDao.getAllMealTemplatesOnce().forEach { t ->
                        put(JSONObject().apply {
                            put("name", t.name)
                            put("kcal", t.kcal)
                            put("proteinG", t.proteinG)
                            put("carbsG", t.carbsG)
                            put("fatG", t.fatG)
                            put("allowedBlocks", t.allowedBlocks.joinToString(",") { it.name })
                            put("brand", t.brand)
                            put("defaultServingG", t.defaultServingG)
                            put("isPer100Unit", t.isPer100Unit)
                            put("isLiquid", t.isLiquid)
                        })
                    }
                })

                put("dailyHabits", JSONArray().apply {
                    fitDao.getAllHabitsOnce().forEach { h ->
                        put(JSONObject().apply {
                            put("dateEpochDay", h.dateEpochDay)
                            put("waterMl", h.waterMl)
                            put("waterGoalMl", h.waterGoalMl)
                            put("stepsCount", h.stepsCount)
                        })
                    }
                })

                put("supplements", JSONArray().apply {
                    fitDao.getAllSupplementsOnce().forEach { s ->
                        put(JSONObject().apply {
                            put("id", s.id)
                            put("name", s.name)
                            put("dosage", s.dosage)
                            put("isActive", s.isActive)
                        })
                    }
                })

                put("supplementLogs", JSONArray().apply {
                    fitDao.getAllSupplementLogsOnce().forEach { l ->
                        put(JSONObject().apply {
                            put("dateEpochDay", l.dateEpochDay)
                            put("supplementId", l.supplementId)
                            put("takenAtMillis", l.takenAtMillis)
                        })
                    }
                })

                put("measurements", JSONArray().apply {
                    progressDao.getAllMeasurementsOnce().forEach { m ->
                        put(JSONObject().apply {
                            put("dateEpochDay", m.dateEpochDay)
                            m.weightKg?.let { put("weightKg", it.toDouble()) }
                            m.waistCm?.let { put("waistCm", it.toDouble()) }
                            m.chestCm?.let { put("chestCm", it.toDouble()) }
                            m.bicepsCm?.let { put("bicepsCm", it.toDouble()) }
                            m.thighCm?.let { put("thighCm", it.toDouble()) }
                            put("source", m.source)
                            m.externalId?.let { put("externalId", it) }
                        })
                    }
                })

                put("workouts", JSONArray().apply {
                    workoutDao.getAllWorkoutsOnce().forEach { w ->
                        val s = w.session
                        put(JSONObject().apply {
                            put("dateEpochDay", s.dateEpochDay)
                            put("type", s.type.name)
                            put("title", s.title)
                            put("durationMinutes", s.durationMinutes)
                            put("caloriesBurned", s.caloriesBurned)
                            put("distanceMeters", s.distanceMeters)
                            put("subtypeTag", s.subtypeTag)
                            put("peakGrade", s.peakGrade)
                            put("notes", s.notes)
                            put("source", s.source)
                            s.externalId?.let { put("externalId", it) }

                            put("sets", JSONArray().apply {
                                w.strengthSets.forEach { set ->
                                    put(JSONObject().apply {
                                        put("exerciseName", set.exerciseName)
                                        put("setNumber", set.setNumber)
                                        put("reps", set.reps)
                                        put("weightKg", set.weightKg.toDouble())
                                    })
                                }
                            })

                            w.swimmingDetail?.let { swim ->
                                put("swimming", JSONObject().apply {
                                    put("distanceMeters", swim.distanceMeters)
                                    put("poolLengthMeters", swim.poolLengthMeters)
                                    put("style", swim.style)
                                })
                            }
                        })
                    }
                })

                put("workoutPlans", JSONArray().apply {
                    workoutDao.getAllPlansOnce().forEach { p ->
                        put(JSONObject().apply {
                            put("name", p.plan.name)
                            put("notes", p.plan.notes)
                            put("exercises", JSONArray().apply {
                                p.orderedExercises().forEach { ex ->
                                    put(JSONObject().apply {
                                        put("orderIndex", ex.orderIndex)
                                        put("exerciseName", ex.exerciseName)
                                        put("targetSets", ex.targetSets)
                                        put("targetReps", ex.targetReps)
                                    })
                                }
                            })
                        })
                    }
                })
            }

            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(root.toString(2).toByteArray(Charsets.UTF_8))
            } ?: error("Nie można otworzyć pliku do zapisu")
            Unit
        }
    }

    suspend fun importFromUri(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val jsonText = context.contentResolver.openInputStream(uri)
                ?.bufferedReader(Charsets.UTF_8)
                ?.use { it.readText() }
                ?: error("Nie można odczytać pliku kopii")

            val root = JSONObject(jsonText)
            val fitDao = database.fitLogDao()
            val workoutDao = database.workoutDao()
            val progressDao = database.progressDao()
            val converters = FitLogConverters()

            database.withTransaction {
                database.clearAllTables()

                root.optJSONArray("meals")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        fitDao.insertMeal(
                            MealEntry(
                                dateEpochDay = o.getLong("dateEpochDay"),
                                timeMinutesOfDay = o.getInt("timeMinutesOfDay"),
                                block = runCatching { MealBlock.valueOf(o.getString("block")) }
                                    .getOrDefault(MealBlock.SNACK),
                                name = o.getString("name"),
                                kcal = o.getInt("kcal"),
                                proteinG = o.getInt("proteinG"),
                                carbsG = o.getInt("carbsG"),
                                fatG = o.getInt("fatG")
                            )
                        )
                    }
                }
                Unit

                root.optJSONArray("mealTemplates")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        fitDao.insertMealTemplate(
                            MealTemplate(
                                name = o.getString("name"),
                                kcal = o.getInt("kcal"),
                                proteinG = o.getInt("proteinG"),
                                carbsG = o.getInt("carbsG"),
                                fatG = o.getInt("fatG"),
                                allowedBlocks = converters.toMealBlockSet(o.optString("allowedBlocks")),
                                brand = o.optString("brand", ""),
                                defaultServingG = o.optInt("defaultServingG", 100),
                                isPer100Unit = o.optBoolean("isPer100Unit", false),
                                isLiquid = o.optBoolean("isLiquid", false),
                            )
                        )
                    }
                }

                root.optJSONArray("dailyHabits")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        fitDao.upsertDailyHabits(
                            DailyHabits(
                                dateEpochDay = o.getLong("dateEpochDay"),
                                waterMl = o.optInt("waterMl", 0),
                                waterGoalMl = o.optInt("waterGoalMl", 2500),
                                stepsCount = o.optInt("stepsCount", 0)
                            )
                        )
                    }
                }

                root.optJSONArray("supplements")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        fitDao.insertSupplement(
                            SupplementItem(
                                id = o.optLong("id", 0L),
                                name = o.getString("name"),
                                dosage = o.optString("dosage", ""),
                                isActive = o.optBoolean("isActive", true)
                            )
                        )
                    }
                }

                root.optJSONArray("supplementLogs")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        fitDao.insertSupplementLog(
                            SupplementLog(
                                dateEpochDay = o.getLong("dateEpochDay"),
                                supplementId = o.getLong("supplementId"),
                                takenAtMillis = o.optLong("takenAtMillis", System.currentTimeMillis())
                            )
                        )
                    }
                }

                root.optJSONArray("measurements")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        progressDao.insertMeasurement(
                            BodyMeasurement(
                                dateEpochDay = o.getLong("dateEpochDay"),
                                weightKg = o.optFloatOrNull("weightKg"),
                                waistCm = o.optFloatOrNull("waistCm"),
                                chestCm = o.optFloatOrNull("chestCm"),
                                bicepsCm = o.optFloatOrNull("bicepsCm"),
                                thighCm = o.optFloatOrNull("thighCm"),
                                source = o.optString("source", "MANUAL"),
                                externalId = o.optString("externalId").ifBlank { null }
                            )
                        )
                    }
                }

                root.optJSONArray("workouts")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val sessionId = workoutDao.insertSession(
                            WorkoutSession(
                                dateEpochDay = o.getLong("dateEpochDay"),
                                type = runCatching { WorkoutType.valueOf(o.getString("type")) }
                                    .getOrDefault(WorkoutType.OTHER),
                                title = o.getString("title"),
                                durationMinutes = o.optInt("durationMinutes", 0),
                                caloriesBurned = o.optInt("caloriesBurned", 0),
                                distanceMeters = o.optInt("distanceMeters", 0),
                                subtypeTag = o.optString("subtypeTag", ""),
                                peakGrade = o.optString("peakGrade", ""),
                                notes = o.optString("notes", ""),
                                source = o.optString("source", "MANUAL"),
                                externalId = o.optString("externalId").ifBlank { null }
                            )
                        )
                        o.optJSONArray("sets")?.let { setsArr ->
                            val sets = (0 until setsArr.length()).map { idx ->
                                val so = setsArr.getJSONObject(idx)
                                StrengthSet(
                                    sessionId = sessionId,
                                    exerciseName = so.getString("exerciseName"),
                                    setNumber = so.optInt("setNumber", idx + 1),
                                    reps = so.getInt("reps"),
                                    weightKg = so.getDouble("weightKg").toFloat()
                                )
                            }
                            if (sets.isNotEmpty()) workoutDao.insertStrengthSets(sets)
                        }
                        o.optJSONObject("swimming")?.let { swim ->
                            workoutDao.insertSwimmingDetail(
                                SwimmingDetail(
                                    sessionId = sessionId,
                                    distanceMeters = swim.getInt("distanceMeters"),
                                    poolLengthMeters = swim.optInt("poolLengthMeters", 25),
                                    style = swim.optString("style", "Mieszany")
                                )
                            )
                        }
                    }
                }

                root.optJSONArray("workoutPlans")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val planId = workoutDao.insertPlan(
                            WorkoutPlan(name = o.getString("name"), notes = o.optString("notes", ""))
                        )
                        o.optJSONArray("exercises")?.let { exArr ->
                            val exList = (0 until exArr.length()).map { idx ->
                                val eo = exArr.getJSONObject(idx)
                                WorkoutPlanExercise(
                                    planId = planId,
                                    orderIndex = eo.optInt("orderIndex", idx),
                                    exerciseName = eo.getString("exerciseName"),
                                    targetSets = eo.optInt("targetSets", 3),
                                    targetReps = eo.optInt("targetReps", 10)
                                )
                            }
                            if (exList.isNotEmpty()) workoutDao.insertPlanExercises(exList)
                        }
                    }
                }
            }
            Unit
        }
    }

    private fun JSONObject.optFloatOrNull(key: String): Float? =
        if (has(key) && !isNull(key)) optDouble(key).toFloat() else null
}