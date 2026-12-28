package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CountryLocale
import com.example.data.FloorFinish
import com.example.data.FurnitureKind
import com.example.data.StylePreset
import com.example.data.UnitSystem
import com.example.ui.components.FloorPlanCanvas
import com.example.ui.components.FurnitureCatalogSheet
import com.example.ui.components.MaterialsSheet
import com.example.ui.components.PlanViewMode
import com.example.ui.components.TooltipIconButton
import com.example.ui.components.parseHexColor
import com.example.ui.viewmodel.StudioDraft

private val FurnitureSwatches = listOf(
    "#DDD3C4", "#B85D3B", "#8FA592", "#A77D52", "#6C8292", "#3E3832", "#DFB870",
)

@Composable
fun StudioScreen(
    draft: StudioDraft,
    unitSystem: UnitSystem,
    countryLocale: CountryLocale,
    canUndo: Boolean,
    canRedo: Boolean,
    onBack: () -> Unit,
    onSelectFurniture: (String?) -> Unit,
    onDragStart: () -> Unit,
    onMoveFurniture: (String, Double, Double, Boolean) -> Unit,
    onAddFurniture: (FurnitureKind) -> Unit,
    onRotateSelected: (Int) -> Unit,
    onScaleSelected: (Double) -> Unit,
    onRecolorSelected: (String) -> Unit,
    onDuplicateSelected: () -> Unit,
    onDeleteSelected: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onUpdateRoomStyle: (String?, Double?, Double?, FloorFinish?, String?, StylePreset?, String?) -> Unit,
    onBuildShareSummary: () -> String,
    onSave: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var viewMode by remember { mutableStateOf(PlanViewMode.STYLED) }
    var snapToGrid by remember { mutableStateOf(true) }
    var showCatalog by remember { mutableStateOf(false) }
    var showMaterials by remember { mutableStateOf(false) }

    val selectedItem = remember(draft.furniture, draft.selectedUid) {
        draft.furniture.firstOrNull { it.uid == draft.selectedUid }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Top studio header
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            tonalElevation = 2.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TooltipIconButton(
                        tooltip = "Back to Home",
                        onClick = onBack,
                        modifier = Modifier.testTag("studio_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Home")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = draft.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${draft.roomType.label} • Est. ${countryLocale.formatMoneyUsd(draft.budgetEstimateUsd)}${if (draft.dirty) " • Draft" else ""}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TooltipIconButton(tooltip = "Undo", onClick = onUndo, enabled = canUndo) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo")
                    }
                    TooltipIconButton(tooltip = "Redo", onClick = onRedo, enabled = canRedo) {
                        Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo")
                    }
                    Button(
                        onClick = onSave,
                        enabled = !draft.saving,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (draft.dirty) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                        ),
                        modifier = Modifier.padding(end = 6.dp).testTag("studio_save_button"),
                    ) {
                        if (draft.saving) {
                            CircularProgressIndicator(Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (draft.dirty) "Save" else "Saved", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                // Animated View Mode Segmented Switcher
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PlanViewMode.entries.forEach { mode ->
                        val active = mode == viewMode
                        Surface(
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { viewMode = mode }
                                .testTag("view_mode_${mode.name.lowercase()}"),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 10.dp),
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Interactive Floor Plan Canvas
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            FloorPlanCanvas(
                widthMeters = draft.widthMeters,
                lengthMeters = draft.lengthMeters,
                floorFinish = draft.floorFinish,
                wallHex = draft.wallHex,
                furniture = draft.furniture,
                selectedUid = draft.selectedUid,
                viewMode = viewMode,
                unitSystem = unitSystem,
                snapToGrid = snapToGrid,
                onSelect = onSelectFurniture,
                onDragStart = onDragStart,
                onMove = { uid, x, y -> onMoveFurniture(uid, x, y, snapToGrid) },
                modifier = Modifier.fillMaxSize(),
            )

            // Floating dimensions badge
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.92f),
                shape = RoundedCornerShape(50.dp),
                tonalElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(14.dp),
            ) {
                Text(
                    text = "${unitSystem.formatDimensions(draft.widthMeters, draft.lengthMeters)}  •  ${unitSystem.formatArea(draft.widthMeters, draft.lengthMeters)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }

            // Snap to grid chip
            Surface(
                color = if (snapToGrid) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.9f),
                shape = RoundedCornerShape(50.dp),
                tonalElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(14.dp)
                    .clip(RoundedCornerShape(50.dp))
                    .clickable { snapToGrid = !snapToGrid },
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GridOn,
                        contentDescription = "Snap to grid",
                        tint = if (snapToGrid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (snapToGrid) "Snap" else "Free",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            if (viewMode == PlanViewMode.ISOMETRIC) {
                Surface(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier.align(Alignment.BottomCenter).padding(14.dp),
                ) {
                    Text(
                        text = "Switch to Plan or Styled to drag furniture",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    )
                }
            }
        }

        // Animated contextual bottom dock
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            tonalElevation = 6.dp,
            shadowElevation = 8.dp,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                AnimatedContent(
                    targetState = selectedItem,
                    transitionSpec = {
                        (fadeIn() + slideInVertically { it / 3 }) togetherWith
                            (fadeOut() + slideOutVertically { it / 3 })
                    },
                    label = "studioDock",
                ) { item ->
                    if (item == null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Button(
                                onClick = { showCatalog = true },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.weight(1.3f).height(50.dp).testTag("studio_add_furniture_button"),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Furniture")
                            }
                            FilledTonalButton(
                                onClick = { showMaterials = true },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.weight(1.1f).height(50.dp).testTag("studio_materials_button"),
                            ) {
                                Icon(Icons.Rounded.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Materials")
                            }
                            TooltipIconButton(
                                tooltip = "Share signed room link",
                                onClick = {
                                    val summary = onBuildShareSummary()
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        putExtra(Intent.EXTRA_TEXT, summary)
                                        type = "text/plain"
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Share Room Specification"))
                                },
                                modifier = Modifier.testTag("studio_share_button"),
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share room spec")
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text(item.label, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "${unitSystem.formatDimensions(item.widthMeters, item.depthMeters)} • ${item.rotationDeg}°",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TooltipIconButton(tooltip = "Shrink piece", onClick = { onScaleSelected(-0.15) }) {
                                        Icon(Icons.Rounded.ZoomOut, contentDescription = "Shrink piece")
                                    }
                                    TooltipIconButton(tooltip = "Enlarge piece", onClick = { onScaleSelected(0.15) }) {
                                        Icon(Icons.Rounded.ZoomIn, contentDescription = "Enlarge piece")
                                    }
                                    TooltipIconButton(tooltip = "Rotate 45°", onClick = { onRotateSelected(45) }) {
                                        Icon(Icons.Rounded.RotateRight, contentDescription = "Rotate 45 degrees")
                                    }
                                    TooltipIconButton(tooltip = "Duplicate", onClick = onDuplicateSelected) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate piece")
                                    }
                                    TooltipIconButton(tooltip = "Delete piece", onClick = onDeleteSelected) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Remove piece",
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                    TooltipIconButton(tooltip = "Done editing", onClick = { onSelectFurniture(null) }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Done editing piece")
                                    }
                                }
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(FurnitureSwatches) { hex ->
                                    val active = hex.equals(item.colorHex, ignoreCase = true)
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(parseHexColor(hex))
                                            .border(
                                                width = if (active) 3.dp else 1.dp,
                                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                                shape = CircleShape,
                                            )
                                            .clickable { onRecolorSelected(hex) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCatalog) {
        FurnitureCatalogSheet(
            unitSystem = unitSystem,
            onAdd = onAddFurniture,
            onDismiss = { showCatalog = false },
        )
    }

    if (showMaterials) {
        MaterialsSheet(
            draft = draft,
            unitSystem = unitSystem,
            onUpdate = onUpdateRoomStyle,
            onDismiss = { showMaterials = false },
        )
    }
}
