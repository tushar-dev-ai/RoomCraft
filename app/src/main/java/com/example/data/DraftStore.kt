package com.example.data

import android.content.Context
import com.example.ui.viewmodel.StudioDraft
import org.json.JSONArray
import org.json.JSONObject

data class CreateRoomDraft(
    val step: Int = 0,
    val name: String = "",
    val roomType: RoomType = RoomType.LIVING,
    val stylePreset: StylePreset = StylePreset.JAPANDI,
    val widthMeters: Double = 5.2,
    val lengthMeters: Double = 4.0,
    val floorFinish: FloorFinish = FloorFinish.HERRINGBONE,
    val wallHex: String = "#F7F5F0",
    val notes: String = "",
    val savedAtMs: Long = System.currentTimeMillis(),
)

/**
 * Persists unsaved Studio and Create Room drafts locally so work can be restored after exit.
 */
class DraftStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveStudioDraft(userId: String, draft: StudioDraft) {
        if (!draft.dirty) return
        val itemsArray = JSONArray()
        draft.furniture.forEach { item ->
            itemsArray.put(
                JSONObject()
                    .put("uid", item.uid)
                    .put("kind", item.kind)
                    .put("label", item.label)
                    .put("xMeters", item.xMeters)
                    .put("yMeters", item.yMeters)
                    .put("widthMeters", item.widthMeters)
                    .put("depthMeters", item.depthMeters)
                    .put("rotationDeg", item.rotationDeg)
                    .put("colorHex", item.colorHex)
            )
        }
        val json = JSONObject()
            .put("projectId", draft.projectId)
            .put("name", draft.name)
            .put("roomType", draft.roomType.name)
            .put("stylePreset", draft.stylePreset.name)
            .put("widthMeters", draft.widthMeters)
            .put("lengthMeters", draft.lengthMeters)
            .put("floorFinish", draft.floorFinish.name)
            .put("wallHex", draft.wallHex)
            .put("heroKey", draft.heroKey.name)
            .put("budgetEstimateUsd", draft.budgetEstimateUsd)
            .put("favorite", draft.favorite)
            .put("archived", draft.archived)
            .put("notes", draft.notes)
            .put("furniture", itemsArray)
            .put("savedAtMs", System.currentTimeMillis())
        prefs.edit().putString("${KEY_STUDIO}$userId", json.toString()).apply()
    }

    fun loadStudioDraft(userId: String): StudioDraft? {
        val raw = prefs.getString("${KEY_STUDIO}$userId", null) ?: return null
        return try {
            val json = JSONObject(raw)
            val arr = json.optJSONArray("furniture") ?: JSONArray()
            val furniture = buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        FurnitureItem(
                            uid = o.optString("uid"),
                            kind = o.optString("kind", FurnitureKind.SOFA.name),
                            label = o.optString("label", "Piece"),
                            xMeters = o.optDouble("xMeters", 1.0),
                            yMeters = o.optDouble("yMeters", 1.0),
                            widthMeters = o.optDouble("widthMeters", 1.2).coerceIn(0.3, 6.0),
                            depthMeters = o.optDouble("depthMeters", 0.8).coerceIn(0.3, 6.0),
                            rotationDeg = o.optInt("rotationDeg", 0) % 360,
                            colorHex = o.optString("colorHex", "#D9CFC1"),
                        )
                    )
                }
            }
            StudioDraft(
                projectId = json.optString("projectId"),
                name = json.optString("name", "Recovered Room"),
                roomType = RoomType.fromRaw(json.optString("roomType")),
                stylePreset = StylePreset.fromRaw(json.optString("stylePreset")),
                widthMeters = json.optDouble("widthMeters", 5.2).coerceIn(2.0, 18.0),
                lengthMeters = json.optDouble("lengthMeters", 4.0).coerceIn(2.0, 18.0),
                floorFinish = FloorFinish.fromRaw(json.optString("floorFinish")),
                wallHex = json.optString("wallHex", "#F7F5F0"),
                heroKey = HeroKey.fromRaw(json.optString("heroKey")),
                budgetEstimateUsd = json.optInt("budgetEstimateUsd", 0).coerceIn(0, 1_000_000),
                favorite = json.optBoolean("favorite", false),
                archived = json.optBoolean("archived", false),
                notes = json.optString("notes", ""),
                furniture = furniture,
                dirty = true,
                saving = false,
            )
        } catch (_: Exception) {
            null
        }
    }

    fun clearStudioDraft(userId: String) {
        prefs.edit().remove("${KEY_STUDIO}$userId").apply()
    }

    fun saveCreateDraft(userId: String, draft: CreateRoomDraft) {
        val json = JSONObject()
            .put("step", draft.step)
            .put("name", draft.name)
            .put("roomType", draft.roomType.name)
            .put("stylePreset", draft.stylePreset.name)
            .put("widthMeters", draft.widthMeters)
            .put("lengthMeters", draft.lengthMeters)
            .put("floorFinish", draft.floorFinish.name)
            .put("wallHex", draft.wallHex)
            .put("notes", draft.notes)
            .put("savedAtMs", System.currentTimeMillis())
        prefs.edit().putString("${KEY_CREATE}$userId", json.toString()).apply()
    }

    fun loadCreateDraft(userId: String): CreateRoomDraft? {
        val raw = prefs.getString("${KEY_CREATE}$userId", null) ?: return null
        return try {
            val json = JSONObject(raw)
            CreateRoomDraft(
                step = json.optInt("step", 0).coerceIn(0, 2),
                name = json.optString("name", ""),
                roomType = RoomType.fromRaw(json.optString("roomType")),
                stylePreset = StylePreset.fromRaw(json.optString("stylePreset")),
                widthMeters = json.optDouble("widthMeters", 5.2).coerceIn(2.4, 14.0),
                lengthMeters = json.optDouble("lengthMeters", 4.0).coerceIn(2.4, 14.0),
                floorFinish = FloorFinish.fromRaw(json.optString("floorFinish")),
                wallHex = json.optString("wallHex", "#F7F5F0"),
                notes = json.optString("notes", ""),
                savedAtMs = json.optLong("savedAtMs", System.currentTimeMillis()),
            )
        } catch (_: Exception) {
            null
        }
    }

    fun clearCreateDraft(userId: String) {
        prefs.edit().remove("${KEY_CREATE}$userId").apply()
    }

    private companion object {
        const val PREFS_NAME = "roomcraft_drafts"
        const val KEY_STUDIO = "studio_draft_"
        const val KEY_CREATE = "create_draft_"
    }
}
