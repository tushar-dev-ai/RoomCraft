package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Locale
import kotlin.math.roundToInt

enum class UnitSystem(val label: String, val shortUnit: String, val areaUnit: String) {
    METRIC("Metric (m)", "m", "m²"),
    IMPERIAL("Imperial (ft)", "ft", "ft²");

    fun formatLength(meters: Double): String {
        return if (this == METRIC) {
            String.format(Locale.US, "%.1f m", meters)
        } else {
            String.format(Locale.US, "%.1f ft", meters * 3.28084)
        }
    }

    fun formatArea(widthMeters: Double, lengthMeters: Double): String {
        val sqm = widthMeters * lengthMeters
        return if (this == METRIC) {
            String.format(Locale.US, "%.1f m²", sqm)
        } else {
            String.format(Locale.US, "%d ft²", (sqm * 10.7639).roundToInt())
        }
    }

    fun formatDimensions(widthMeters: Double, lengthMeters: Double): String {
        return if (this == METRIC) {
            String.format(Locale.US, "%.1f × %.1f m", widthMeters, lengthMeters)
        } else {
            String.format(Locale.US, "%.1f × %.1f ft", widthMeters * 3.28084, lengthMeters * 3.28084)
        }
    }

    companion object {
        fun fromRaw(raw: String?): UnitSystem =
            entries.firstOrNull { it.name == raw } ?: METRIC
    }
}

enum class RoomType(val label: String) {
    LIVING("Living"),
    BEDROOM("Bedroom"),
    KITCHEN("Kitchen"),
    DINING("Dining"),
    OFFICE("Office"),
    STUDIO("Studio");

    companion object {
        fun fromRaw(raw: String?): RoomType =
            entries.firstOrNull { it.name == raw } ?: LIVING
    }
}

enum class StylePreset(val label: String, val accentHex: String, val defaultWallHex: String, val defaultFloor: FloorFinish) {
    JAPANDI("Japandi", "#8F7E68", "#F7F5F0", FloorFinish.LIGHT_OAK),
    ORGANIC_MODERN("Organic", "#6B7C67", "#EDE6DA", FloorFinish.TRAVERTINE),
    SCANDINAVIAN("Nordic", "#6C8292", "#F5F7F6", FloorFinish.LIGHT_OAK),
    TERRACOTTA_WARM("Terracotta", "#B85D3B", "#EFE0D6", FloorFinish.TERRACOTTA_TILE),
    MID_CENTURY("Mid-Century", "#C28E36", "#F1ECE3", FloorFinish.WALNUT);

    companion object {
        fun fromRaw(raw: String?): StylePreset =
            entries.firstOrNull { it.name == raw } ?: JAPANDI
    }
}

enum class FloorFinish(val label: String, val hex: String) {
    LIGHT_OAK("Light Oak", "#E2CCA9"),
    HERRINGBONE("Herringbone", "#D7B78E"),
    TERRACOTTA_TILE("Terracotta", "#C98A6C"),
    TRAVERTINE("Travertine", "#E4DDD1"),
    CONCRETE("Microcement", "#CBCBC6"),
    WALNUT("Walnut", "#8F6B4E");

    companion object {
        fun fromRaw(raw: String?): FloorFinish =
            entries.firstOrNull { it.name == raw } ?: LIGHT_OAK
    }
}

enum class HeroKey {
    STUDIO, LIVING, KITCHEN, BEDROOM;

    companion object {
        fun fromRaw(raw: String?): HeroKey =
            entries.firstOrNull { it.name == raw } ?: LIVING
    }
}

enum class FurnitureKind(
    val label: String,
    val category: String,
    val defaultWidthM: Double,
    val defaultDepthM: Double,
    val defaultHex: String,
    val estimatedCostUsd: Int,
) {
    SOFA("Sofa", "Seating", 2.2, 0.95, "#D9CFC1", 1450),
    ARMCHAIR("Armchair", "Seating", 0.85, 0.85, "#B85D3B", 520),
    COFFEE_TABLE("Coffee Table", "Living", 1.2, 0.65, "#B08963", 480),
    RUG("Area Rug", "Decor", 2.8, 1.9, "#A3B3A1", 390),
    BED("Queen Bed", "Sleeping", 1.65, 2.05, "#8FA592", 1250),
    NIGHTSTAND("Nightstand", "Sleeping", 0.5, 0.45, "#A88765", 220),
    WARDROBE("Wardrobe", "Storage", 1.8, 0.6, "#8D7B68", 980),
    DINING_TABLE("Dining Table", "Dining", 1.8, 0.95, "#A77D52", 1100),
    DESK("Work Desk", "Office", 1.4, 0.65, "#9C7A56", 540),
    BOOKSHELF("Bookshelf", "Storage", 1.5, 0.38, "#7D6650", 420),
    ISLAND("Kitchen Island", "Kitchen", 2.1, 0.95, "#C7A479", 2100),
    COUNTER("Counter Run", "Kitchen", 2.6, 0.65, "#D8D2C8", 1850),
    PLANT("Olive Tree", "Decor", 0.6, 0.6, "#5F7E62", 140),
    LAMP("Floor Lamp", "Decor", 0.45, 0.45, "#DFB870", 210);

    companion object {
        fun fromRaw(raw: String?): FurnitureKind =
            entries.firstOrNull { it.name == raw } ?: SOFA
    }
}

@Keep
@IgnoreExtraProperties
data class FurnitureItem(
    val uid: String = "",
    val kind: String = FurnitureKind.SOFA.name,
    val label: String = "Sofa",
    val xMeters: Double = 1.0,
    val yMeters: Double = 1.0,
    val widthMeters: Double = 2.0,
    val depthMeters: Double = 0.9,
    val rotationDeg: Int = 0,
    val colorHex: String = "#D9CFC1",
) {
    val kindEnum: FurnitureKind get() = FurnitureKind.fromRaw(kind)

    fun toMap(): Map<String, Any> = mapOf(
        "uid" to uid,
        "kind" to kind,
        "label" to label.take(40),
        "xMeters" to xMeters,
        "yMeters" to yMeters,
        "widthMeters" to widthMeters,
        "depthMeters" to depthMeters,
        "rotationDeg" to rotationDeg,
        "colorHex" to colorHex,
    )

    companion object {
        fun fromMap(map: Map<*, *>): FurnitureItem {
            val rawKind = map["kind"] as? String ?: FurnitureKind.SOFA.name
            val resolvedKind = FurnitureKind.fromRaw(rawKind)
            return FurnitureItem(
                uid = map["uid"] as? String ?: "",
                kind = resolvedKind.name,
                label = map["label"] as? String ?: resolvedKind.label,
                xMeters = (map["xMeters"] as? Number)?.toDouble() ?: 1.0,
                yMeters = (map["yMeters"] as? Number)?.toDouble() ?: 1.0,
                widthMeters = ((map["widthMeters"] as? Number)?.toDouble() ?: resolvedKind.defaultWidthM)
                    .coerceIn(0.3, 6.0),
                depthMeters = ((map["depthMeters"] as? Number)?.toDouble() ?: resolvedKind.defaultDepthM)
                    .coerceIn(0.3, 6.0),
                rotationDeg = ((map["rotationDeg"] as? Number)?.toInt() ?: 0) % 360,
                colorHex = (map["colorHex"] as? String)?.takeIf { it.matches(Regex("^#[0-9A-Fa-f]{6}$")) }
                    ?: resolvedKind.defaultHex,
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Designer",
    val unitSystem: String = UnitSystem.METRIC.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val units: UnitSystem get() = UnitSystem.fromRaw(unitSystem)
}

@Keep
@IgnoreExtraProperties
data class RoomProject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val roomType: String = RoomType.LIVING.name,
    val stylePreset: String = StylePreset.JAPANDI.name,
    val widthMeters: Double = 5.2,
    val lengthMeters: Double = 4.0,
    val floorFinish: String = FloorFinish.HERRINGBONE.name,
    val wallHex: String = "#F7F5F0",
    val heroKey: String = HeroKey.LIVING.name,
    val budgetEstimateUsd: Long = 0L,
    val favorite: Boolean = false,
    val archived: Boolean = false,
    val notes: String = "",
    val furniture: List<Map<String, Any>> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val roomTypeEnum: RoomType get() = RoomType.fromRaw(roomType)
    val styleEnum: StylePreset get() = StylePreset.fromRaw(stylePreset)
    val floorEnum: FloorFinish get() = FloorFinish.fromRaw(floorFinish)
    val heroEnum: HeroKey get() = HeroKey.fromRaw(heroKey)
    val furnitureItems: List<FurnitureItem> get() = furniture.map { FurnitureItem.fromMap(it) }
}

@Keep
@IgnoreExtraProperties
data class SavedIdea(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = RoomType.LIVING.name,
    val styleTag: String = "JAPANDI",
    val heroKey: String = HeroKey.LIVING.name,
    val paletteHexes: List<String> = emptyList(),
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val categoryEnum: RoomType get() = RoomType.fromRaw(category)
    val heroEnum: HeroKey get() = HeroKey.fromRaw(heroKey)
}

enum class AuditEventType(val label: String) {
    SIGN_IN("Signed In"),
    SIGN_OUT("Signed Out"),
    PROJECT_CREATED("Room Created"),
    PROJECT_UPDATED("Room Updated"),
    PROJECT_DELETED("Room Deleted"),
    DEVICE_REVOKED("Device Revoked"),
    PREFERENCES_UPDATED("Preferences Saved"),
    SHARE_LINK_CREATED("Signed Link Created"),
    LINK_BLOCKED("Unsafe Link Blocked"),
    PROJECT_ARCHIVED("Room Archived"),
    BULK_ACTION("Bulk Action");

    companion object {
        fun fromRaw(raw: String?): AuditEventType =
            entries.firstOrNull { it.name == raw } ?: SIGN_IN
    }
}

@Keep
@IgnoreExtraProperties
data class DeviceSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val deviceName: String = "Android Device",
    val platform: String = "Android",
    val active: Boolean = true,
    @ServerTimestamp val lastSeenAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AuditLogEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val eventType: String = AuditEventType.SIGN_IN.name,
    val summary: String = "",
    val prevHash: String = "",
    val entryHash: String = "",
    val seq: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    val eventEnum: AuditEventType get() = AuditEventType.fromRaw(eventType)
}

@Keep
@IgnoreExtraProperties
data class WorkspaceSummary(
    @DocumentId val id: String = "summary",
    val userId: String = "",
    val activeCount: Long = 0L,
    val archivedCount: Long = 0L,
    val favoriteCount: Long = 0L,
    val savedIdeasCount: Long = 0L,
    val totalAreaSqm: Double = 0.0,
    val totalBudgetUsd: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class DesignInspiration(
    val key: String,
    val title: String,
    val subtitle: String,
    val category: RoomType,
    val stylePreset: StylePreset,
    val heroKey: HeroKey,
    val widthMeters: Double,
    val lengthMeters: Double,
    val floorFinish: FloorFinish,
    val wallHex: String,
    val paletteHexes: List<String>,
    val estimatedBudgetUsd: Int,
    val starterFurniture: List<FurnitureItem>,
)

object CuratedCatalog {
    val inspirations: List<DesignInspiration> = listOf(
        DesignInspiration(
            key = "japandi_living",
            title = "Arched Limewash Lounge",
            subtitle = "Low linen sofa, sculpted oak table & arched daylight",
            category = RoomType.LIVING,
            stylePreset = StylePreset.JAPANDI,
            heroKey = HeroKey.LIVING,
            widthMeters = 5.4,
            lengthMeters = 4.2,
            floorFinish = FloorFinish.LIGHT_OAK,
            wallHex = "#F7F5F0",
            paletteHexes = listOf("#F7F5F0", "#D9CFC1", "#B85D3B", "#5F7E62"),
            estimatedBudgetUsd = 3850,
            starterFurniture = listOf(
                FurnitureItem("f1", FurnitureKind.RUG.name, "Jute Rug", 1.3, 1.15, 2.8, 1.9, 0, "#C9B99F"),
                FurnitureItem("f2", FurnitureKind.SOFA.name, "Linen Sofa", 1.6, 0.75, 2.25, 0.92, 0, "#DDD3C4"),
                FurnitureItem("f3", FurnitureKind.COFFEE_TABLE.name, "Oak Table", 2.1, 1.95, 1.2, 0.65, 0, "#B08963"),
                FurnitureItem("f4", FurnitureKind.ARMCHAIR.name, "Bouclé Chair", 0.55, 2.1, 0.85, 0.85, 35, "#B85D3B"),
                FurnitureItem("f5", FurnitureKind.PLANT.name, "Olive Tree", 4.35, 0.55, 0.6, 0.6, 0, "#5F7E62"),
                FurnitureItem("f6", FurnitureKind.LAMP.name, "Paper Lamp", 0.55, 0.6, 0.45, 0.45, 0, "#E7C582"),
            ),
        ),
        DesignInspiration(
            key = "terracotta_kitchen",
            title = "Fluted Oak & Zellige Kitchen",
            subtitle = "Warm terracotta tile, honed travertine & brushed brass",
            category = RoomType.KITCHEN,
            stylePreset = StylePreset.TERRACOTTA_WARM,
            heroKey = HeroKey.KITCHEN,
            widthMeters = 5.0,
            lengthMeters = 3.8,
            floorFinish = FloorFinish.TERRACOTTA_TILE,
            wallHex = "#EFE0D6",
            paletteHexes = listOf("#EFE0D6", "#B85D3B", "#C7A479", "#C28E36"),
            estimatedBudgetUsd = 6400,
            starterFurniture = listOf(
                FurnitureItem("k1", FurnitureKind.COUNTER.name, "Range Run", 1.1, 0.25, 2.8, 0.65, 0, "#E2D7C7"),
                FurnitureItem("k2", FurnitureKind.ISLAND.name, "Oak Island", 1.45, 1.65, 2.1, 0.95, 0, "#C7A479"),
                FurnitureItem("k3", FurnitureKind.PLANT.name, "Herb Planter", 4.05, 0.45, 0.55, 0.55, 0, "#5F7E62"),
                FurnitureItem("k4", FurnitureKind.DINING_TABLE.name, "Breakfast Nook", 3.6, 2.45, 1.1, 0.75, 90, "#A77D52"),
            ),
        ),
        DesignInspiration(
            key = "sage_bedroom",
            title = "Sage Linen Sanctuary",
            subtitle = "Pale oak bed, woven bouclé bench & lantern glow",
            category = RoomType.BEDROOM,
            stylePreset = StylePreset.SCANDINAVIAN,
            heroKey = HeroKey.BEDROOM,
            widthMeters = 4.4,
            lengthMeters = 3.8,
            floorFinish = FloorFinish.LIGHT_OAK,
            wallHex = "#E3E8E2",
            paletteHexes = listOf("#E3E8E2", "#8FA592", "#D7B78E", "#F7F5F0"),
            estimatedBudgetUsd = 2950,
            starterFurniture = listOf(
                FurnitureItem("b1", FurnitureKind.RUG.name, "Wool Rug", 0.8, 1.1, 2.8, 2.0, 0, "#DFD8CA"),
                FurnitureItem("b2", FurnitureKind.BED.name, "Oak Queen Bed", 1.38, 0.35, 1.65, 2.05, 0, "#8FA592"),
                FurnitureItem("b3", FurnitureKind.NIGHTSTAND.name, "Left Stand", 0.75, 0.4, 0.5, 0.45, 0, "#B89A78"),
                FurnitureItem("b4", FurnitureKind.NIGHTSTAND.name, "Right Stand", 3.15, 0.4, 0.5, 0.45, 0, "#B89A78"),
                FurnitureItem("b5", FurnitureKind.WARDROBE.name, "Linen Closet", 1.3, 3.0, 1.8, 0.58, 0, "#9E8D7B"),
                FurnitureItem("b6", FurnitureKind.LAMP.name, "Paper Lantern", 3.45, 1.25, 0.45, 0.45, 0, "#EAD092"),
            ),
        ),
        DesignInspiration(
            key = "open_studio",
            title = "Sunlit Open-Plan Loft",
            subtitle = "Flowing living, dining & bedroom zones on herringbone oak",
            category = RoomType.STUDIO,
            stylePreset = StylePreset.ORGANIC_MODERN,
            heroKey = HeroKey.STUDIO,
            widthMeters = 7.4,
            lengthMeters = 5.4,
            floorFinish = FloorFinish.HERRINGBONE,
            wallHex = "#EDE6DA",
            paletteHexes = listOf("#EDE6DA", "#4F6D5A", "#C7A479", "#32302E"),
            estimatedBudgetUsd = 8200,
            starterFurniture = listOf(
                FurnitureItem("s1", FurnitureKind.RUG.name, "Sage Rug", 0.55, 0.65, 2.8, 2.0, 0, "#8FA592"),
                FurnitureItem("s2", FurnitureKind.SOFA.name, "Bouclé Sofa", 0.85, 0.85, 2.2, 0.92, 0, "#E7DFD2"),
                FurnitureItem("s3", FurnitureKind.COFFEE_TABLE.name, "Round Oak", 1.45, 1.95, 1.0, 0.65, 0, "#B08963"),
                FurnitureItem("s4", FurnitureKind.ISLAND.name, "Kitchen Bar", 3.85, 1.35, 0.95, 2.1, 0, "#9C7856"),
                FurnitureItem("s5", FurnitureKind.BED.name, "Loft Bed", 5.25, 0.6, 1.65, 2.0, 0, "#7C917D"),
                FurnitureItem("s6", FurnitureKind.DINING_TABLE.name, "Dining Nook", 1.15, 3.65, 1.5, 0.95, 0, "#A77D52"),
                FurnitureItem("s7", FurnitureKind.DESK.name, "Studio Desk", 5.2, 3.85, 1.4, 0.65, 0, "#8A715A"),
                FurnitureItem("s8", FurnitureKind.PLANT.name, "Fiddle Leaf", 3.15, 0.55, 0.6, 0.6, 0, "#4F6D5A"),
            ),
        ),
    )
}
