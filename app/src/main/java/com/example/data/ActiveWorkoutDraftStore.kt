package com.example.data

import android.content.Context
import com.example.model.PerformedExercise
import com.example.model.PerformedSet
import com.example.model.PreviousSetRecord
import com.example.model.PreviousWorkoutReference
import com.example.model.SetSubEntry
import com.example.model.WorkoutSetType
import com.example.viewmodel.ActiveWorkoutDraft
import java.util.Locale

interface WorkoutDraftStorage {
    fun saveDraft(userId: String, draft: ActiveWorkoutDraft)
    fun loadDraft(userId: String): ActiveWorkoutDraft?
    fun clearDraft(userId: String)
}

/**
 * Persists an in-progress workout session (programmed or freestyle) locally in SharedPreferences
 * scoped per Firebase UID so accidental app closure or OS process death never loses active workout logs.
 */
class ActiveWorkoutDraftStore(context: Context) : WorkoutDraftStorage {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun saveDraft(userId: String, draft: ActiveWorkoutDraft) {
        if (userId.isBlank()) return
        val encoded = ActiveWorkoutDraftCodec.encode(draft)
        prefs.edit().putString(keyFor(userId), encoded).apply()
    }

    override fun loadDraft(userId: String): ActiveWorkoutDraft? {
        if (userId.isBlank()) return null
        val raw = prefs.getString(keyFor(userId), null) ?: return null
        return ActiveWorkoutDraftCodec.decode(raw)
    }

    override fun clearDraft(userId: String) {
        if (userId.isBlank()) return
        prefs.edit().remove(keyFor(userId)).apply()
    }

    private fun keyFor(userId: String): String = "active_draft_$userId"

    private companion object {
        const val PREFS_NAME = "ironmetric_active_workout_drafts"
    }
}

/**
 * Pure-Kotlin JSON codec for [ActiveWorkoutDraft] with zero Android framework dependencies,
 * making crash-recovery round-trips 100% unit-testable on the local JVM.
 */
object ActiveWorkoutDraftCodec {

    fun encode(draft: ActiveWorkoutDraft): String {
        val sb = StringBuilder(2048)
        sb.append('{')
        sb.append("\"templateName\":${jsonString(draft.templateName)},")
        sb.append("\"startTimeMillis\":${draft.startTimeMillis},")
        sb.append("\"fatigueRating\":${draft.fatigueRating},")

        // exercises
        sb.append("\"exercises\":[")
        draft.exercises.forEachIndexed { exIdx, ex ->
            if (exIdx > 0) sb.append(',')
            sb.append('{')
            sb.append("\"exerciseName\":${jsonString(ex.exerciseName)},")
            sb.append("\"sets\":[")
            ex.sets.forEachIndexed { sIdx, s ->
                if (sIdx > 0) sb.append(',')
                sb.append('{')
                sb.append("\"weightKg\":${s.weightKg},")
                sb.append("\"reps\":${s.reps},")
                sb.append("\"targetRpe\":${s.targetRpe},")
                sb.append("\"actualRpe\":${s.actualRpe ?: "null"},")
                sb.append("\"estimatedRpe\":${s.estimatedRpe ?: "null"},")
                sb.append("\"completed\":${s.completed},")
                sb.append("\"setType\":${jsonString(s.resolvedSetType().name)},")
                sb.append("\"subSets\":[")
                s.subSets.forEachIndexed { subIdx, sub ->
                    if (subIdx > 0) sb.append(',')
                    sb.append('{')
                    sb.append("\"weightKg\":${sub.weightKg},")
                    sb.append("\"reps\":${sub.reps},")
                    sb.append("\"exerciseName\":${jsonString(sub.exerciseName)}")
                    sb.append('}')
                }
                sb.append("]}")
            }
            sb.append("]}")
        }
        sb.append("],")

        // reference1RmByExercise
        sb.append("\"reference1RmByExercise\":{")
        var firstRef = true
        draft.reference1RmByExercise.forEach { (k, v) ->
            if (!firstRef) sb.append(',')
            firstRef = false
            sb.append("${jsonString(k)}:$v")
        }
        sb.append("},")

        // previousWorkout
        val prev = draft.previousWorkout
        if (prev == null) {
            sb.append("\"previousWorkout\":null")
        } else {
            sb.append("\"previousWorkout\":{")
            sb.append("\"workoutName\":${jsonString(prev.workoutName)},")
            sb.append("\"dateIso\":${jsonString(prev.dateIso)},")
            sb.append("\"setsByExerciseKey\":{")
            var firstKey = true
            prev.setsByExerciseKey.forEach { (k, records) ->
                if (!firstKey) sb.append(',')
                firstKey = false
                sb.append("${jsonString(k)}:[")
                records.forEachIndexed { rIdx, rec ->
                    if (rIdx > 0) sb.append(',')
                    sb.append('{')
                    sb.append("\"weightKg\":${rec.weightKg},")
                    sb.append("\"reps\":${rec.reps},")
                    sb.append("\"actualRpe\":${rec.actualRpe ?: "null"}")
                    sb.append('}')
                }
                sb.append(']')
            }
            sb.append("}}")
        }

        sb.append('}')
        return sb.toString()
    }

    @Suppress("UNCHECKED_CAST")
    fun decode(raw: String): ActiveWorkoutDraft? {
        return try {
            val root = SimpleJsonParser(raw).parseValue() as? Map<String, Any?> ?: return null
            val templateName = (root["templateName"] as? String)?.takeIf { it.isNotBlank() } ?: return null
            val startTimeMillis = (root["startTimeMillis"] as? Number)?.toLong() ?: System.currentTimeMillis()
            val fatigueRating = ((root["fatigueRating"] as? Number)?.toInt() ?: 3).coerceIn(1, 5)

            val rawExercises = root["exercises"] as? List<Any?> ?: emptyList()
            val exercises = rawExercises.mapNotNull { item ->
                val map = item as? Map<String, Any?> ?: return@mapNotNull null
                val exName = map["exerciseName"] as? String ?: return@mapNotNull null
                val rawSets = map["sets"] as? List<Any?> ?: emptyList()
                val sets = rawSets.mapNotNull { setItem ->
                    val sMap = setItem as? Map<String, Any?> ?: return@mapNotNull null
                    val targetRpe = (sMap["targetRpe"] as? Number)?.toDouble() ?: 8.0
                    val setType = WorkoutSetType.fromRaw(sMap["setType"] as? String).name
                    val rawSubSets = sMap["subSets"] as? List<Any?> ?: emptyList()
                    val subSets = rawSubSets.mapNotNull { subItem ->
                        val subMap = subItem as? Map<String, Any?> ?: return@mapNotNull null
                        SetSubEntry(
                            weightKg = (subMap["weightKg"] as? Number)?.toDouble() ?: 0.0,
                            reps = (subMap["reps"] as? Number)?.toInt() ?: 0,
                            exerciseName = (subMap["exerciseName"] as? String).orEmpty()
                        )
                    }
                    PerformedSet(
                        weightKg = (sMap["weightKg"] as? Number)?.toDouble() ?: 0.0,
                        reps = (sMap["reps"] as? Number)?.toInt() ?: 0,
                        targetRpe = targetRpe,
                        actualRpe = (sMap["actualRpe"] as? Number)?.toDouble(),
                        estimatedRpe = (sMap["estimatedRpe"] as? Number)?.toDouble() ?: targetRpe,
                        completed = sMap["completed"] as? Boolean ?: false,
                        setType = setType,
                        subSets = subSets
                    )
                }
                PerformedExercise(exerciseName = exName, sets = sets)
            }

            val rawRefMap = root["reference1RmByExercise"] as? Map<String, Any?> ?: emptyMap()
            val refMap = linkedMapOf<String, Double>()
            rawRefMap.forEach { (k, v) ->
                (v as? Number)?.toDouble()?.let { refMap[k] = it }
            }

            val prevObj = root["previousWorkout"] as? Map<String, Any?>
            val prevRef = if (prevObj != null) {
                val pName = prevObj["workoutName"] as? String ?: ""
                val pDate = prevObj["dateIso"] as? String ?: ""
                val rawByEx = prevObj["setsByExerciseKey"] as? Map<String, Any?> ?: emptyMap()
                val setsByKey = linkedMapOf<String, List<PreviousSetRecord>>()
                rawByEx.forEach { (k, v) ->
                    val list = v as? List<Any?> ?: return@forEach
                    val parsedRecords = list.mapNotNull { recItem ->
                        val rMap = recItem as? Map<String, Any?> ?: return@mapNotNull null
                        PreviousSetRecord(
                            weightKg = (rMap["weightKg"] as? Number)?.toDouble() ?: 0.0,
                            reps = (rMap["reps"] as? Number)?.toInt() ?: 0,
                            actualRpe = (rMap["actualRpe"] as? Number)?.toDouble()
                        )
                    }
                    if (parsedRecords.isNotEmpty()) setsByKey[k] = parsedRecords
                }
                if (pName.isNotBlank()) {
                    PreviousWorkoutReference(
                        workoutName = pName,
                        dateIso = pDate,
                        setsByExerciseKey = setsByKey
                    )
                } else null
            } else null

            ActiveWorkoutDraft(
                templateName = templateName,
                startTimeMillis = startTimeMillis,
                exercises = exercises,
                reference1RmByExercise = refMap,
                previousWorkout = prevRef,
                fatigueRating = fatigueRating
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun jsonString(value: String): String {
        val sb = StringBuilder(value.length + 2)
        sb.append('"')
        for (ch in value) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> {
                    if (ch.code < 0x20) sb.append(String.format(Locale.US, "\\u%04x", ch.code))
                    else sb.append(ch)
                }
            }
        }
        sb.append('"')
        return sb.toString()
    }

    private class SimpleJsonParser(private val input: String) {
        private var pos = 0

        fun parseValue(): Any? {
            skipWhitespace()
            if (pos >= input.length) return null
            return when (input[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't', 'f' -> parseBoolean()
                'n' -> parseNull()
                else -> parseNumber()
            }
        }

        private fun parseObject(): Map<String, Any?> {
            pos++ // skip '{'
            val map = linkedMapOf<String, Any?>()
            skipWhitespace()
            if (pos < input.length && input[pos] == '}') {
                pos++
                return map
            }
            while (pos < input.length) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                if (pos >= input.length || input[pos] != ':') error("Expected ':'")
                pos++
                val value = parseValue()
                map[key] = value
                skipWhitespace()
                if (pos < input.length && input[pos] == ',') {
                    pos++
                } else if (pos < input.length && input[pos] == '}') {
                    pos++
                    break
                } else {
                    error("Expected ',' or '}'")
                }
            }
            return map
        }

        private fun parseArray(): List<Any?> {
            pos++ // skip '['
            val list = mutableListOf<Any?>()
            skipWhitespace()
            if (pos < input.length && input[pos] == ']') {
                pos++
                return list
            }
            while (pos < input.length) {
                list.add(parseValue())
                skipWhitespace()
                if (pos < input.length && input[pos] == ',') {
                    pos++
                } else if (pos < input.length && input[pos] == ']') {
                    pos++
                    break
                } else {
                    error("Expected ',' or ']'")
                }
            }
            return list
        }

        private fun parseString(): String {
            if (input[pos] != '"') error("Expected '\"'")
            pos++
            val sb = StringBuilder()
            while (pos < input.length) {
                val ch = input[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= input.length) error("Unterminated escape")
                        when (val esc = input[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                val hex = input.substring(pos, pos + 4)
                                pos += 4
                                sb.append(hex.toInt(16).toChar())
                            }
                            else -> sb.append(esc)
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            error("Unterminated string")
        }

        private fun parseBoolean(): Boolean {
            return if (input.startsWith("true", pos)) {
                pos += 4
                true
            } else if (input.startsWith("false", pos)) {
                pos += 5
                false
            } else {
                error("Invalid boolean")
            }
        }

        private fun parseNull(): Any? {
            if (input.startsWith("null", pos)) {
                pos += 4
                return null
            }
            error("Invalid null")
        }

        private fun parseNumber(): Number {
            val start = pos
            if (pos < input.length && input[pos] == '-') pos++
            while (pos < input.length && input[pos].isDigit()) pos++
            var isFloat = false
            if (pos < input.length && input[pos] == '.') {
                isFloat = true
                pos++
                while (pos < input.length && input[pos].isDigit()) pos++
            }
            if (pos < input.length && (input[pos] == 'e' || input[pos] == 'E')) {
                isFloat = true
                pos++
                if (pos < input.length && (input[pos] == '+' || input[pos] == '-')) pos++
                while (pos < input.length && input[pos].isDigit()) pos++
            }
            val token = input.substring(start, pos)
            return if (isFloat) token.toDouble() else token.toLong()
        }

        private fun skipWhitespace() {
            while (pos < input.length && input[pos].isWhitespace()) pos++
        }
    }
}
