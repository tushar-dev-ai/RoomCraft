package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.data.FloorFinish
import com.example.data.FurnitureItem
import com.example.data.FurnitureKind
import com.example.data.RoomProject
import com.example.data.UnitSystem
import com.example.ui.theme.BlueprintGrid
import com.example.ui.theme.BlueprintInk
import com.example.ui.theme.BlueprintNavy
import com.example.ui.theme.FloorConcrete
import com.example.ui.theme.FloorHerringbone
import com.example.ui.theme.FloorLightOak
import com.example.ui.theme.FloorTerracotta
import com.example.ui.theme.FloorTravertine
import com.example.ui.theme.FloorWalnut
import com.example.ui.theme.TerracottaPrimary
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

enum class PlanViewMode(val label: String) {
    BLUEPRINT("Plan"),
    STYLED("Styled"),
    ISOMETRIC("Iso 3D"),
}

fun parseHexColor(hex: String, fallback: Color = Color(0xFFD9CFC1)): Color = try {
    Color(android.graphics.Color.parseColor(hex))
} catch (_: Exception) {
    fallback
}

private fun floorBaseColor(finish: FloorFinish): Color = when (finish) {
    FloorFinish.LIGHT_OAK -> FloorLightOak
    FloorFinish.HERRINGBONE -> FloorHerringbone
    FloorFinish.TERRACOTTA_TILE -> FloorTerracotta
    FloorFinish.TRAVERTINE -> FloorTravertine
    FloorFinish.CONCRETE -> FloorConcrete
    FloorFinish.WALNUT -> FloorWalnut
}

@Composable
fun FloorPlanCanvas(
    widthMeters: Double,
    lengthMeters: Double,
    floorFinish: FloorFinish,
    wallHex: String,
    furniture: List<FurnitureItem>,
    selectedUid: String?,
    viewMode: PlanViewMode,
    unitSystem: UnitSystem,
    snapToGrid: Boolean,
    onSelect: (String?) -> Unit,
    onDragStart: () -> Unit,
    onMove: (uid: String, newXMeters: Double, newYMeters: Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isBlueprint = viewMode == PlanViewMode.BLUEPRINT
    val isIso = viewMode == PlanViewMode.ISOMETRIC

    val animatedWallColor by animateColorAsState(
        targetValue = if (isBlueprint) BlueprintInk else parseHexColor(wallHex, Color(0xFFF7F5F0)),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "wallColor",
    )
    val animatedBgColor by animateColorAsState(
        targetValue = if (isBlueprint) BlueprintNavy else Color(0xFFEBE5DB),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "canvasBg",
    )
    val animatedFloorTint by animateColorAsState(
        targetValue = if (isBlueprint) BlueprintNavy else floorBaseColor(floorFinish),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "floorColor",
    )

    val rotX by animateFloatAsState(
        targetValue = if (isIso) 48f else 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow),
        label = "isoRotX",
    )
    val rotZ by animateFloatAsState(
        targetValue = if (isIso) -24f else 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow),
        label = "isoRotZ",
    )
    val isoScale by animateFloatAsState(
        targetValue = if (isIso) 0.84f else 1f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow),
        label = "isoScale",
    )
    val slabDepth by animateFloatAsState(
        targetValue = if (isIso) 26f else 0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow),
        label = "slabDepth",
    )

    val latestFurniture by rememberUpdatedState(furniture)
    val latestWidth by rememberUpdatedState(widthMeters)
    val latestLength by rememberUpdatedState(lengthMeters)
    val latestOnSelect by rememberUpdatedState(onSelect)
    val latestOnDragStart by rememberUpdatedState(onDragStart)
    val latestOnMove by rememberUpdatedState(onMove)
    val density = LocalDensity.current

    var draggingUid by remember { mutableStateOf<String?>(null) }
    var dragOriginItem by remember { mutableStateOf<FurnitureItem?>(null) }
    var dragAccumulatedPx by remember { mutableStateOf(Offset.Zero) }

    BoxWithConstraints(
        modifier = modifier
            .background(animatedBgColor)
            .semantics {
                contentDescription = "Interactive ${unitSystem.formatDimensions(widthMeters, lengthMeters)} floor plan with ${furniture.size} items"
            },
        contentAlignment = Alignment.Center,
    ) {
        val canvasWidthPx = with(density) { maxWidth.toPx() }
        val canvasHeightPx = with(density) { maxHeight.toPx() }
        val paddingPx = with(density) { 44.dp.toPx() }
        val availW = (canvasWidthPx - paddingPx * 2).coerceAtLeast(80f)
        val availH = (canvasHeightPx - paddingPx * 2).coerceAtLeast(80f)
        val pxPerMeter = min(
            availW / widthMeters.toFloat().coerceAtLeast(1f),
            availH / lengthMeters.toFloat().coerceAtLeast(1f),
        )
        val roomWPx = (widthMeters * pxPerMeter).toFloat()
        val roomHPx = (lengthMeters * pxPerMeter).toFloat()
        val originX = (canvasWidthPx - roomWPx) / 2f
        val originY = (canvasHeightPx - roomHPx) / 2f

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    cameraDistance = 16f * density.density
                    rotationX = rotX
                    rotationZ = rotZ
                    scaleX = isoScale
                    scaleY = isoScale
                }
                .pointerInput(isIso) {
                    if (isIso) return@pointerInput
                    detectTapGestures { offset ->
                        val mx = (offset.x - originX) / pxPerMeter
                        val my = (offset.y - originY) / pxPerMeter
                        val hit = latestFurniture.asReversed().firstOrNull { item ->
                            hitTestItem(mx.toDouble(), my.toDouble(), item)
                        }
                        latestOnSelect(hit?.uid)
                    }
                }
                .pointerInput(isIso, snapToGrid, pxPerMeter) {
                    if (isIso) return@pointerInput
                    detectDragGestures(
                        onDragStart = { startOffset ->
                            val mx = (startOffset.x - originX) / pxPerMeter
                            val my = (startOffset.y - originY) / pxPerMeter
                            val hit = latestFurniture.asReversed().firstOrNull { item ->
                                hitTestItem(mx.toDouble(), my.toDouble(), item)
                            }
                            if (hit != null) {
                                latestOnSelect(hit.uid)
                                latestOnDragStart()
                                draggingUid = hit.uid
                                dragOriginItem = hit
                                dragAccumulatedPx = Offset.Zero
                            } else {
                                draggingUid = null
                                dragOriginItem = null
                            }
                        },
                        onDrag = { change, dragAmount ->
                            val uid = draggingUid ?: return@detectDragGestures
                            val origin = dragOriginItem ?: return@detectDragGestures
                            change.consume()
                            dragAccumulatedPx += dragAmount
                            val newX = origin.xMeters + dragAccumulatedPx.x / pxPerMeter
                            val newY = origin.yMeters + dragAccumulatedPx.y / pxPerMeter
                            latestOnMove(uid, newX, newY)
                        },
                        onDragEnd = {
                            draggingUid = null
                            dragOriginItem = null
                            dragAccumulatedPx = Offset.Zero
                        },
                        onDragCancel = {
                            draggingUid = null
                            dragOriginItem = null
                            dragAccumulatedPx = Offset.Zero
                        },
                    )
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val roomLeft = (size.width - roomWPx) / 2f
                val roomTop = (size.height - roomHPx) / 2f

                // Outer architectural grid for Blueprint mode
                if (isBlueprint) {
                    val gridStep = (pxPerMeter * 0.5f).coerceAtLeast(18f)
                    var gx = 0f
                    while (gx < size.width) {
                        drawLine(BlueprintGrid.copy(alpha = 0.45f), Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
                        gx += gridStep
                    }
                    var gy = 0f
                    while (gy < size.height) {
                        drawLine(BlueprintGrid.copy(alpha = 0.45f), Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
                        gy += gridStep
                    }
                }

                // Soft ambient shadow beneath floor slab
                val shadowOffset = if (isIso) slabDepth * 1.4f else 14f
                drawRoundRect(
                    color = Color.Black.copy(alpha = if (isBlueprint) 0.25f else 0.14f),
                    topLeft = Offset(roomLeft - 10f + shadowOffset * 0.3f, roomTop - 10f + shadowOffset),
                    size = Size(roomWPx + 20f, roomHPx + 20f),
                    cornerRadius = CornerRadius(14f, 14f),
                )

                // Extruded floor slab thickness for Isometric 3D feel
                if (slabDepth > 2f) {
                    drawRoundRect(
                        color = Color(0xFF7D7469),
                        topLeft = Offset(roomLeft - 10f, roomTop - 10f + slabDepth),
                        size = Size(roomWPx + 20f, roomHPx + 20f),
                        cornerRadius = CornerRadius(8f, 8f),
                    )
                    drawRect(
                        color = Color(0xFF9F9588),
                        topLeft = Offset(roomLeft - 10f, roomTop + roomHPx),
                        size = Size(roomWPx + 20f, slabDepth),
                    )
                }

                // Exterior wall frame
                val wallThick = (11.dp.toPx()).coerceAtLeast(10f)
                drawRoundRect(
                    color = if (isBlueprint) Color(0xFF233A52) else animatedWallColor,
                    topLeft = Offset(roomLeft - wallThick, roomTop - wallThick),
                    size = Size(roomWPx + wallThick * 2, roomHPx + wallThick * 2),
                    cornerRadius = CornerRadius(10f, 10f),
                )

                // Floor base
                drawRect(
                    color = animatedFloorTint,
                    topLeft = Offset(roomLeft, roomTop),
                    size = Size(roomWPx, roomHPx),
                )

                // Procedural floor texture
                drawFloorTexture(
                    finish = floorFinish,
                    left = roomLeft,
                    top = roomTop,
                    width = roomWPx,
                    height = roomHPx,
                    pxPerMeter = pxPerMeter,
                    isBlueprint = isBlueprint,
                )

                // Inner subtle meter grid
                val gridLineColor = if (isBlueprint) BlueprintInk.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.06f)
                var m = 1.0
                while (m < latestWidth) {
                    val x = roomLeft + (m * pxPerMeter).toFloat()
                    drawLine(gridLineColor, Offset(x, roomTop), Offset(x, roomTop + roomHPx), strokeWidth = 1f)
                    m += 1.0
                }
                var my = 1.0
                while (my < latestLength) {
                    val y = roomTop + (my * pxPerMeter).toFloat()
                    drawLine(gridLineColor, Offset(roomLeft, y), Offset(roomLeft + roomWPx, y), strokeWidth = 1f)
                    my += 1.0
                }

                // Subtle window highlight on top wall & door swing arc on bottom wall
                val windowW = (roomWPx * 0.42f).coerceAtLeast(48f)
                val windowX = roomLeft + (roomWPx - windowW) / 2f
                drawRect(
                    color = if (isBlueprint) Color(0xFF6AB2DF) else Color(0xFFBFD9E6),
                    topLeft = Offset(windowX, roomTop - wallThick * 0.72f),
                    size = Size(windowW, wallThick * 0.45f),
                )
                drawDoorSwing(
                    hinge = Offset(roomLeft + roomWPx * 0.14f, roomTop + roomHPx),
                    radius = (0.8f * pxPerMeter).coerceIn(22f, 54f),
                    isBlueprint = isBlueprint,
                )

                // Crisp wall outline
                drawRect(
                    color = if (isBlueprint) BlueprintInk else Color(0xFF3E3832),
                    topLeft = Offset(roomLeft, roomTop),
                    size = Size(roomWPx, roomHPx),
                    style = Stroke(width = if (isBlueprint) 3f else 2.5f),
                )

                // Draw rugs first, then everything else
                val ordered = furniture.sortedBy { if (it.kindEnum == FurnitureKind.RUG) 0 else 1 }
                ordered.forEach { item ->
                    val isSelected = item.uid == selectedUid
                    drawFurniturePiece(
                        item = item,
                        roomLeft = roomLeft,
                        roomTop = roomTop,
                        pxPerMeter = pxPerMeter,
                        isBlueprint = isBlueprint,
                        isSelected = isSelected,
                        isDragging = item.uid == draggingUid,
                        elevateIso = slabDepth > 4f,
                    )
                }

                // Clearance guides when an item is selected
                if (!isIso && selectedUid != null) {
                    val sel = furniture.firstOrNull { it.uid == selectedUid }
                    if (sel != null) {
                        val cx = roomLeft + ((sel.xMeters + sel.widthMeters / 2.0) * pxPerMeter).toFloat()
                        val cy = roomTop + ((sel.yMeters + sel.depthMeters / 2.0) * pxPerMeter).toFloat()
                        val leftEdge = roomLeft + (sel.xMeters * pxPerMeter).toFloat()
                        val topEdge = roomTop + (sel.yMeters * pxPerMeter).toFloat()
                        val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                        val guideColor = if (isBlueprint) Color(0xFFF6C273) else TerracottaPrimary
                        drawLine(guideColor, Offset(roomLeft, cy), Offset(leftEdge, cy), strokeWidth = 2f, pathEffect = dash)
                        drawLine(guideColor, Offset(cx, roomTop), Offset(cx, topEdge), strokeWidth = 2f, pathEffect = dash)
                    }
                }

                // Dimension callout lines
                drawDimensionLabels(
                    roomLeft = roomLeft,
                    roomTop = roomTop,
                    roomWPx = roomWPx,
                    roomHPx = roomHPx,
                    wallThick = wallThick,
                    widthMeters = widthMeters,
                    lengthMeters = lengthMeters,
                    unitSystem = unitSystem,
                    isBlueprint = isBlueprint,
                )
            }
        }
    }
}

private fun hitTestItem(mx: Double, my: Double, item: FurnitureItem): Boolean {
    val cx = item.xMeters + item.widthMeters / 2.0
    val cy = item.yMeters + item.depthMeters / 2.0
    val rad = -Math.toRadians(item.rotationDeg.toDouble())
    val dx = mx - cx
    val dy = my - cy
    val lx = dx * cos(rad) - dy * sin(rad)
    val ly = dx * sin(rad) + dy * cos(rad)
    val pad = 0.12
    return lx >= -(item.widthMeters / 2.0 + pad) &&
        lx <= (item.widthMeters / 2.0 + pad) &&
        ly >= -(item.depthMeters / 2.0 + pad) &&
        ly <= (item.depthMeters / 2.0 + pad)
}

private fun DrawScope.drawFloorTexture(
    finish: FloorFinish,
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    pxPerMeter: Float,
    isBlueprint: Boolean,
) {
    if (isBlueprint) return
    when (finish) {
        FloorFinish.LIGHT_OAK, FloorFinish.WALNUT -> {
            val plankStep = (0.28f * pxPerMeter).coerceAtLeast(10f)
            val lineColor = Color.Black.copy(alpha = if (finish == FloorFinish.WALNUT) 0.16f else 0.08f)
            var y = top + plankStep
            while (y < top + height) {
                drawLine(lineColor, Offset(left, y), Offset(left + width, y), strokeWidth = 1.1f)
                y += plankStep
            }
        }
        FloorFinish.HERRINGBONE -> {
            val step = (0.42f * pxPerMeter).coerceAtLeast(14f)
            val lineColor = Color(0xFF8E6D47).copy(alpha = 0.22f)
            var x = left - height
            while (x < left + width + height) {
                drawLine(
                    color = lineColor,
                    start = Offset(x.coerceIn(left, left + width), top + (left - x).coerceAtLeast(0f)),
                    end = Offset((x + height).coerceIn(left, left + width), top + height),
                    strokeWidth = 1f,
                )
                x += step
            }
            var x2 = left
            while (x2 < left + width + height) {
                val endY = (top + (x2 - left)).coerceAtMost(top + height)
                drawLine(
                    color = lineColor.copy(alpha = 0.14f),
                    start = Offset(x2.coerceIn(left, left + width), top),
                    end = Offset((x2 - height).coerceIn(left, left + width), endY),
                    strokeWidth = 1f,
                )
                x2 += step
            }
        }
        FloorFinish.TERRACOTTA_TILE, FloorFinish.TRAVERTINE -> {
            val tile = (0.55f * pxPerMeter).coerceAtLeast(18f)
            val grout = if (finish == FloorFinish.TERRACOTTA_TILE) {
                Color(0xFF8E5135).copy(alpha = 0.24f)
            } else {
                Color(0xFFA89F92).copy(alpha = 0.26f)
            }
            var gx = left + tile
            while (gx < left + width) {
                drawLine(grout, Offset(gx, top), Offset(gx, top + height), strokeWidth = 1.4f)
                gx += tile
            }
            var gy = top + tile
            while (gy < top + height) {
                drawLine(grout, Offset(left, gy), Offset(left + width, gy), strokeWidth = 1.4f)
                gy += tile
            }
        }
        FloorFinish.CONCRETE -> {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = 0.12f), Color.Black.copy(alpha = 0.08f)),
                    start = Offset(left, top),
                    end = Offset(left + width, top + height),
                ),
                topLeft = Offset(left, top),
                size = Size(width, height),
            )
        }
    }
}

private fun DrawScope.drawDoorSwing(hinge: Offset, radius: Float, isBlueprint: Boolean) {
    val lineColor = if (isBlueprint) BlueprintInk else Color(0xFF5D534A)
    drawLine(
        color = lineColor,
        start = hinge,
        end = Offset(hinge.x, hinge.y - radius),
        strokeWidth = 3f,
    )
    drawArc(
        color = lineColor.copy(alpha = 0.55f),
        startAngle = 270f,
        sweepAngle = 90f,
        useCenter = false,
        topLeft = Offset(hinge.x - radius, hinge.y - radius),
        size = Size(radius * 2f, radius * 2f),
        style = Stroke(width = 1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))),
    )
}

private fun DrawScope.drawFurniturePiece(
    item: FurnitureItem,
    roomLeft: Float,
    roomTop: Float,
    pxPerMeter: Float,
    isBlueprint: Boolean,
    isSelected: Boolean,
    isDragging: Boolean,
    elevateIso: Boolean,
) {
    val w = (item.widthMeters * pxPerMeter).toFloat()
    val h = (item.depthMeters * pxPerMeter).toFloat()
    val left = roomLeft + (item.xMeters * pxPerMeter).toFloat()
    val top = roomTop + (item.yMeters * pxPerMeter).toFloat()
    val pivot = Offset(left + w / 2f, top + h / 2f)
    val baseFill = if (isBlueprint) Color(0xFF284866) else parseHexColor(item.colorHex)
    val strokeColor = if (isBlueprint) BlueprintInk else Color(0xFF3E352E).copy(alpha = 0.65f)
    val selScale = if (isDragging) 1.05f else 1f

    withTransform({
        rotate(degrees = item.rotationDeg.toFloat(), pivot = pivot)
        scale(scaleX = selScale, scaleY = selScale, pivot = pivot)
    }) {
        // Drop shadow for depth (except rugs)
        if (item.kindEnum != FurnitureKind.RUG) {
            val shOff = if (elevateIso) 10f else if (isDragging) 10f else 4f
            drawRoundRect(
                color = Color.Black.copy(alpha = if (isBlueprint) 0.25f else 0.16f),
                topLeft = Offset(left + shOff * 0.5f, top + shOff),
                size = Size(w, h),
                cornerRadius = CornerRadius(8f, 8f),
            )
        }

        when (item.kindEnum) {
            FurnitureKind.RUG -> {
                drawRoundRect(
                    color = if (isBlueprint) BlueprintInk.copy(alpha = 0.1f) else baseFill.copy(alpha = 0.72f),
                    topLeft = Offset(left, top),
                    size = Size(w, h),
                    cornerRadius = CornerRadius(6f, 6f),
                )
                drawRoundRect(
                    color = strokeColor.copy(alpha = 0.4f),
                    topLeft = Offset(left + 4f, top + 4f),
                    size = Size((w - 8f).coerceAtLeast(1f), (h - 8f).coerceAtLeast(1f)),
                    cornerRadius = CornerRadius(4f, 4f),
                    style = Stroke(width = 1.4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f))),
                )
            }
            FurnitureKind.SOFA -> {
                drawRoundRect(baseFill, Offset(left, top), Size(w, h), CornerRadius(10f, 10f))
                // Backrest
                drawRoundRect(
                    color = baseFill.darken(0.14f),
                    topLeft = Offset(left, top),
                    size = Size(w, h * 0.28f),
                    cornerRadius = CornerRadius(8f, 8f),
                )
                // Armrests
                drawRoundRect(baseFill.darken(0.12f), Offset(left, top), Size(w * 0.1f, h), CornerRadius(6f, 6f))
                drawRoundRect(baseFill.darken(0.12f), Offset(left + w * 0.9f, top), Size(w * 0.1f, h), CornerRadius(6f, 6f))
                // Cushion divider
                drawLine(strokeColor.copy(alpha = 0.4f), Offset(left + w * 0.5f, top + h * 0.28f), Offset(left + w * 0.5f, top + h), 1.5f)
                drawRoundRect(strokeColor, Offset(left, top), Size(w, h), CornerRadius(10f, 10f), style = Stroke(2f))
            }
            FurnitureKind.BED -> {
                drawRoundRect(baseFill, Offset(left, top), Size(w, h), CornerRadius(10f, 10f))
                // Headboard
                drawRoundRect(baseFill.darken(0.26f), Offset(left, top), Size(w, h * 0.08f), CornerRadius(4f, 4f))
                // Two pillows
                val pillowColor = if (isBlueprint) BlueprintInk.copy(alpha = 0.35f) else Color(0xFFF7F4EE)
                drawRoundRect(pillowColor, Offset(left + w * 0.08f, top + h * 0.12f), Size(w * 0.38f, h * 0.19f), CornerRadius(8f, 8f))
                drawRoundRect(pillowColor, Offset(left + w * 0.54f, top + h * 0.12f), Size(w * 0.38f, h * 0.19f), CornerRadius(8f, 8f))
                // Folded blanket
                drawRoundRect(baseFill.darken(0.12f), Offset(left + 2f, top + h * 0.42f), Size(w - 4f, h * 0.56f), CornerRadius(6f, 6f))
                drawRoundRect(strokeColor, Offset(left, top), Size(w, h), CornerRadius(10f, 10f), style = Stroke(2f))
            }
            FurnitureKind.PLANT -> {
                val r = min(w, h) / 2f
                drawCircle(if (isBlueprint) Color(0xFF396B5E) else Color(0xFFD6CBBF), r * 0.72f, pivot)
                val leafColor = if (isBlueprint) Color(0xFF7FD1AE) else baseFill
                for (i in 0 until 6) {
                    val angle = i * 60.0
                    val rad = Math.toRadians(angle)
                    val lx = pivot.x + (cos(rad) * r * 0.46f).toFloat()
                    val ly = pivot.y + (sin(rad) * r * 0.46f).toFloat()
                    drawCircle(leafColor.copy(alpha = 0.9f), r * 0.38f, Offset(lx, ly))
                }
                drawCircle(leafColor.darken(0.2f), r * 0.2f, pivot)
            }
            FurnitureKind.LAMP -> {
                val r = min(w, h) / 2f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(baseFill.copy(alpha = 0.55f), Color.Transparent),
                        center = pivot,
                        radius = r * 1.9f,
                    ),
                    radius = r * 1.9f,
                    center = pivot,
                )
                drawCircle(baseFill, r * 0.75f, pivot)
                drawCircle(strokeColor, r * 0.75f, pivot, style = Stroke(2f))
            }
            FurnitureKind.DINING_TABLE -> {
                drawRoundRect(baseFill, Offset(left, top), Size(w, h), CornerRadius(8f, 8f))
                val chairC = baseFill.darken(0.16f)
                val chairW = w * 0.22f
                val chairH = h * 0.14f
                drawRoundRect(chairC, Offset(left + w * 0.16f, top - chairH * 0.7f), Size(chairW, chairH), CornerRadius(4f, 4f))
                drawRoundRect(chairC, Offset(left + w * 0.62f, top - chairH * 0.7f), Size(chairW, chairH), CornerRadius(4f, 4f))
                drawRoundRect(chairC, Offset(left + w * 0.16f, top + h - chairH * 0.3f), Size(chairW, chairH), CornerRadius(4f, 4f))
                drawRoundRect(chairC, Offset(left + w * 0.62f, top + h - chairH * 0.3f), Size(chairW, chairH), CornerRadius(4f, 4f))
                drawRoundRect(strokeColor, Offset(left, top), Size(w, h), CornerRadius(8f, 8f), style = Stroke(2f))
            }
            else -> {
                drawRoundRect(baseFill, Offset(left, top), Size(w, h), CornerRadius(8f, 8f))
                drawRoundRect(strokeColor, Offset(left, top), Size(w, h), CornerRadius(8f, 8f), style = Stroke(2f))
            }
        }

        // Selection halo
        if (isSelected) {
            val haloColor = if (isBlueprint) Color(0xFFF6C273) else TerracottaPrimary
            drawRoundRect(
                color = haloColor,
                topLeft = Offset(left - 5f, top - 5f),
                size = Size(w + 10f, h + 10f),
                cornerRadius = CornerRadius(12f, 12f),
                style = Stroke(width = 3.5f),
            )
            // Corner handle dots
            drawCircle(haloColor, 6f, Offset(left - 5f, top - 5f))
            drawCircle(haloColor, 6f, Offset(left + w + 5f, top - 5f))
            drawCircle(haloColor, 6f, Offset(left - 5f, top + h + 5f))
            drawCircle(haloColor, 6f, Offset(left + w + 5f, top + h + 5f))
        }
    }
}

private fun DrawScope.drawDimensionLabels(
    roomLeft: Float,
    roomTop: Float,
    roomWPx: Float,
    roomHPx: Float,
    wallThick: Float,
    widthMeters: Double,
    lengthMeters: Double,
    unitSystem: UnitSystem,
    isBlueprint: Boolean,
) {
    val labelPaint = Paint().apply {
        color = if (isBlueprint) android.graphics.Color.parseColor("#E5F0FA") else android.graphics.Color.parseColor("#4F473F")
        textSize = 28f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.MONOSPACE
        isAntiAlias = true
    }
    val wText = unitSystem.formatLength(widthMeters)
    val lText = unitSystem.formatLength(lengthMeters)

    drawContext.canvas.nativeCanvas.drawText(
        wText,
        roomLeft + roomWPx / 2f,
        roomTop - wallThick - 16f,
        labelPaint,
    )
    rotate(degrees = -90f, pivot = Offset(roomLeft - wallThick - 20f, roomTop + roomHPx / 2f)) {
        drawContext.canvas.nativeCanvas.drawText(
            lText,
            roomLeft - wallThick - 20f,
            roomTop + roomHPx / 2f + 10f,
            labelPaint,
        )
    }
}

private fun Color.darken(amount: Float): Color = Color(
    red = (red * (1f - amount)).coerceIn(0f, 1f),
    green = (green * (1f - amount)).coerceIn(0f, 1f),
    blue = (blue * (1f - amount)).coerceIn(0f, 1f),
    alpha = alpha,
)

@Composable
fun MiniFloorPlanPreview(
    project: RoomProject,
    modifier: Modifier = Modifier,
) {
    val floorColor = floorBaseColor(project.floorEnum)
    val wallColor = parseHexColor(project.wallHex, Color(0xFFF7F5F0))
    val items = remember(project.furniture) { project.furnitureItems }

    Canvas(modifier = modifier) {
        val pad = 16f
        val availW = (size.width - pad * 2).coerceAtLeast(10f)
        val availH = (size.height - pad * 2).coerceAtLeast(10f)
        val scale = min(
            availW / project.widthMeters.toFloat().coerceAtLeast(1f),
            availH / project.lengthMeters.toFloat().coerceAtLeast(1f),
        )
        val roomW = (project.widthMeters * scale).toFloat()
        val roomH = (project.lengthMeters * scale).toFloat()
        val left = (size.width - roomW) / 2f
        val top = (size.height - roomH) / 2f

        drawRoundRect(
            color = wallColor,
            topLeft = Offset(left - 5f, top - 5f),
            size = Size(roomW + 10f, roomH + 10f),
            cornerRadius = CornerRadius(6f, 6f),
        )
        drawRect(floorColor, Offset(left, top), Size(roomW, roomH))
        drawRect(Color(0xFF473E36).copy(alpha = 0.55f), Offset(left, top), Size(roomW, roomH), style = Stroke(1.5f))

        items.forEach { item ->
            val ix = left + (item.xMeters * scale).toFloat()
            val iy = top + (item.yMeters * scale).toFloat()
            val iw = (item.widthMeters * scale).toFloat()
            val ih = (item.depthMeters * scale).toFloat()
            val color = parseHexColor(item.colorHex)
            withTransform({
                rotate(item.rotationDeg.toFloat(), Offset(ix + iw / 2f, iy + ih / 2f))
            }) {
                drawRoundRect(
                    color = if (item.kindEnum == FurnitureKind.RUG) color.copy(alpha = 0.65f) else color,
                    topLeft = Offset(ix, iy),
                    size = Size(iw.coerceAtLeast(4f), ih.coerceAtLeast(4f)),
                    cornerRadius = CornerRadius(3f, 3f),
                )
            }
        }
    }
}
