package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.CreateRoomDraft
import com.example.data.FloorFinish
import com.example.data.RoomType
import com.example.data.StylePreset
import com.example.data.UnitSystem
import com.example.ui.theme.WallPresets

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateProjectSheet(
    unitSystem: UnitSystem,
    draft: CreateRoomDraft,
    onDraftChange: (CreateRoomDraft) -> Unit,
    onResetDraft: () -> Unit,
    onCreate: (
        name: String,
        roomType: RoomType,
        stylePreset: StylePreset,
        widthMeters: Double,
        lengthMeters: Double,
        floorFinish: FloorFinish,
        wallHex: String,
        notes: String,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showAdvanced by remember { mutableStateOf(false) }
    val stepTitles = listOf("Basics", "Size & Style", "Review")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "New Room Layout",
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Text(
                        text = "Step ${draft.step + 1} of 3 • ${stepTitles[draft.step]} (autosaved)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (draft.name.isNotBlank() || draft.notes.isNotBlank() || draft.step > 0) {
                    TooltipIconButton(
                        tooltip = "Reset draft",
                        onClick = onResetDraft,
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset draft")
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { (draft.step + 1) / 3f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50.dp)),
            )
            Spacer(modifier = Modifier.height(18.dp))

            AnimatedContent(
                targetState = draft.step,
                transitionSpec = {
                    val forward = targetState >= initialState
                    (slideInHorizontally { if (forward) it / 3 else -it / 3 } + fadeIn()) togetherWith
                        (slideOutHorizontally { if (forward) -it / 3 else it / 3 } + fadeOut())
                },
                label = "createRoomStep",
            ) { step ->
                when (step) {
                    0 -> Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        OutlinedTextField(
                            value = draft.name,
                            onValueChange = { if (it.length <= 80) onDraftChange(draft.copy(name = it)) },
                            label = { Text("Room Name") },
                            placeholder = { Text("e.g. Sunlit Corner Lounge") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("create_room_name_input"),
                        )

                        Text("Room Type", style = MaterialTheme.typography.titleSmall)
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(end = 8.dp),
                        ) {
                            items(RoomType.entries) { type ->
                                FilterChip(
                                    selected = type == draft.roomType,
                                    onClick = { onDraftChange(draft.copy(roomType = type)) },
                                    label = { Text(type.label) },
                                )
                            }
                        }

                        Text("Design Aesthetic", style = MaterialTheme.typography.titleSmall)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(StylePreset.entries) { preset ->
                                FilterChip(
                                    selected = preset == draft.stylePreset,
                                    onClick = {
                                        onDraftChange(
                                            draft.copy(
                                                stylePreset = preset,
                                                wallHex = preset.defaultWallHex,
                                                floorFinish = preset.defaultFloor,
                                            )
                                        )
                                    },
                                    label = { Text(preset.label) },
                                )
                            }
                        }
                    }

                    1 -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Dimensions", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${unitSystem.formatDimensions(draft.widthMeters, draft.lengthMeters)} • ${unitSystem.formatArea(draft.widthMeters, draft.lengthMeters)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Text(
                            text = "Width: ${unitSystem.formatLength(draft.widthMeters)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Slider(
                            value = draft.widthMeters.toFloat(),
                            onValueChange = { onDraftChange(draft.copy(widthMeters = (it * 5).toInt() / 5.0)) },
                            valueRange = 2.4f..14.0f,
                        )
                        Text(
                            text = "Length: ${unitSystem.formatLength(draft.lengthMeters)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Slider(
                            value = draft.lengthMeters.toFloat(),
                            onValueChange = { onDraftChange(draft.copy(lengthMeters = (it * 5).toInt() / 5.0)) },
                            valueRange = 2.4f..14.0f,
                        )

                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Floor Finish", style = MaterialTheme.typography.titleSmall)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(FloorFinish.entries) { finish ->
                                val selected = finish == draft.floorFinish
                                Surface(
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .border(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                            shape = RoundedCornerShape(14.dp),
                                        )
                                        .clickable { onDraftChange(draft.copy(floorFinish = finish)) },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(parseHexColor(finish.hex)),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(finish.label, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }

                    else -> Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = draft.name.ifBlank { "${draft.roomType.label} Plan" },
                                    style = MaterialTheme.typography.titleLarge,
                                )
                                Text(
                                    text = "${draft.roomType.label} • ${draft.stylePreset.label}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "${unitSystem.formatDimensions(draft.widthMeters, draft.lengthMeters)} (${unitSystem.formatArea(draft.widthMeters, draft.lengthMeters)}) • ${draft.floorFinish.label}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }

                        // Progressive disclosure: hide advanced options by default
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                                .clickable { showAdvanced = !showAdvanced }
                                .testTag("create_room_advanced_toggle"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text("Advanced Options", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "Custom wall color & encrypted notes",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Icon(
                                    imageVector = if (showAdvanced) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = if (showAdvanced) "Hide advanced options" else "Show advanced options",
                                )
                            }
                        }

                        AnimatedVisibility(visible = showAdvanced) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("Wall Paint", style = MaterialTheme.typography.titleSmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    WallPresets.forEach { hex ->
                                        val selected = hex.equals(draft.wallHex, ignoreCase = true)
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(parseHexColor(hex))
                                                .border(
                                                    width = if (selected) 3.dp else 1.dp,
                                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                                    shape = CircleShape,
                                                )
                                                .clickable { onDraftChange(draft.copy(wallHex = hex)) },
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = draft.notes,
                                    onValueChange = { if (it.length <= 600) onDraftChange(draft.copy(notes = it)) },
                                    label = { Text("Design Notes (Encrypted)") },
                                    placeholder = { Text("Lighting, rug textures, storage goals…") },
                                    maxLines = 3,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (draft.step > 0) {
                    OutlinedButton(
                        onClick = { onDraftChange(draft.copy(step = draft.step - 1)) },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f).height(52.dp).testTag("create_room_back_button"),
                    ) {
                        Text("Back")
                    }
                }
                Button(
                    onClick = {
                        if (draft.step < 2) {
                            onDraftChange(draft.copy(step = draft.step + 1))
                        } else {
                            onCreate(
                                draft.name,
                                draft.roomType,
                                draft.stylePreset,
                                draft.widthMeters,
                                draft.lengthMeters,
                                draft.floorFinish,
                                draft.wallHex,
                                draft.notes,
                            )
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(52.dp)
                        .testTag(if (draft.step < 2) "create_room_next_button" else "create_room_submit_button"),
                ) {
                    Text(
                        text = if (draft.step < 2) "Next" else "Open in Studio",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}
