package com.krish.canopy.data

import android.content.Context
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject

/**
 * Loads the bundled seed content pack from `assets/content.json`.
 *
 * Parsing is tolerant: missing/extra fields never crash the app, unknown
 * extra fields in the JSON (e.g. worksheet promptMeta, lesson summaries kept
 * for a future server-export swap) are ignored, and a missing/corrupt asset
 * yields an empty [ContentPack] rather than a crash — the free core (SOS,
 * streak, check-in, journal, blocker) must work regardless.
 */
object ContentLoader {

    private const val TAG = "ContentLoader"
    private const val ASSET_NAME = "content.json"
    private const val DEFAULT_PROVENANCE = "seed-original"

    fun load(context: Context): ContentPack = try {
        val text = context.assets.open(ASSET_NAME).bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
        parse(text)
    } catch (e: Exception) {
        Log.e(TAG, "Failed to load $ASSET_NAME; continuing with empty content", e)
        ContentPack()
    }

    /** Parses a content pack JSON string. Throws on malformed JSON. */
    fun parse(json: String): ContentPack {
        val root = JSONObject(json)
        return ContentPack(
            exercises = root.optJSONArray("exercises").mapObjects { o ->
                Exercise(
                    id = o.optString("id"),
                    title = o.optString("title"),
                    category = o.optString("category"),
                    minutes = o.optInt("minutes"),
                    premium = o.optBoolean("premium"),
                    body = o.optString("body"),
                    provenance = o.optString("provenance", DEFAULT_PROVENANCE),
                )
            }.filter { it.id.isNotEmpty() },
            affirmations = root.optJSONArray("affirmations").mapObjects { o ->
                Affirmation(
                    id = o.optString("id"),
                    text = o.optString("text"),
                    category = o.optString("category"),
                    premium = o.optBoolean("premium"),
                    provenance = o.optString("provenance", DEFAULT_PROVENANCE),
                )
            }.filter { it.id.isNotEmpty() },
            lessons = root.optJSONArray("lessons").mapObjects { parseLesson(it) }
                .filter { it.id.isNotEmpty() },
            worksheets = root.optJSONArray("worksheets").mapObjects { o ->
                Worksheet(
                    id = o.optString("id"),
                    title = o.optString("title"),
                    category = o.optString("category"),
                    minutes = o.optInt("minutes"),
                    premium = o.optBoolean("premium"),
                    prompts = o.optJSONArray("prompts").mapStrings(),
                    provenance = o.optString("provenance", DEFAULT_PROVENANCE),
                )
            }.filter { it.id.isNotEmpty() },
            courses = root.optJSONArray("courses").mapObjects { o ->
                Course(
                    id = o.optString("id"),
                    title = o.optString("title"),
                    subtitle = o.optString("subtitle"),
                    premium = o.optBoolean("premium"),
                    provenance = o.optString("provenance", DEFAULT_PROVENANCE),
                    sessions = o.optJSONArray("sessions").mapObjects { s ->
                        CourseSession(
                            id = s.optString("id"),
                            title = s.optString("title"),
                            minutes = s.optInt("minutes"),
                            body = s.optString("body"),
                        )
                    }.filter { it.id.isNotEmpty() },
                )
            }.filter { it.id.isNotEmpty() },
            ebookChapters = root.optJSONArray("ebookChapters").mapObjects { parseLesson(it) }
                .filter { it.id.isNotEmpty() },
        )
    }

    private fun parseLesson(o: JSONObject): Lesson = Lesson(
        id = o.optString("id"),
        title = o.optString("title"),
        category = o.optString("category"),
        minutes = o.optInt("minutes"),
        premium = o.optBoolean("premium"),
        body = o.optString("body"),
        provenance = o.optString("provenance", DEFAULT_PROVENANCE),
    )

    private fun <T> JSONArray?.mapObjects(transform: (JSONObject) -> T): List<T> {
        if (this == null) return emptyList()
        val out = ArrayList<T>(length())
        for (i in 0 until length()) {
            optJSONObject(i)?.let { out.add(transform(it)) }
        }
        return out
    }

    private fun JSONArray?.mapStrings(): List<String> {
        if (this == null) return emptyList()
        val out = ArrayList<String>(length())
        for (i in 0 until length()) {
            val value = optString(i)
            if (value.isNotEmpty()) out.add(value)
        }
        return out
    }
}
