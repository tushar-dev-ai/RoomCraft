package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.unit.dp
import com.example.data.FloorFinish
import com.example.data.StylePreset
import com.example.data.UnitSystem
import com.example.ui.theme.WallPresets
import com.example.ui.viewmodel.StudioDraft

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaterialsSheet(
    draft: StudioDraft,
    unitSystem: UnitSystem,
    onUpdate: (
        name: String?,
        widthMeters: Double?,
        lengthMeters: Double?,
        floorFinish: FloorFinish?,
        wallHex: String?,
        stylePreset: StylePreset?,
        notes: String?,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showAdvanced by remember { mutableStateOf(false) }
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
            Text(
                text = "Materials & Scale",
                style = MaterialTheme.typography.headlineMedium,
            )
            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = draft.name,
                onValueChange = { if (it.length <= 80) onUpdate(it, null, null, null, null, null, null) },
                label = { Text("Room Name") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(16.dp))

            Text("Wall Paint", style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                WallPresets.forEach { hex ->
                    val selected = hex.equals(draft.wallHex, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(parseHexColor(hex))
                            .border(
                                width = if (selected) 3.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                shape = CircleShape,
                            )
                            .clickable { onUpdate(null, null, null, null, hex, null, null) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            Text("Floor Finish", style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(FloorFinish.entries) { finish ->
                    val selected = finish == draft.floorFinish
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(14.dp),
                            )
                            .clickable { onUpdate(null, null, null, finish, null, null, null) }
                            .padding(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(58.dp)
                                .height(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(parseHexColor(finish.hex)),
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(finish.label, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Width: ${unitSystem.formatLength(draft.widthMeters)}", style = MaterialTheme.typography.titleSmall)
                Text(unitSystem.formatArea(draft.widthMeters, draft.lengthMeters), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            Slider(
                value = draft.widthMeters.toFloat(),
                onValueChange = { onUpdate(null, (it * 5).toInt() / 5.0, null, null, null, null, null) },
                valueRange = 2.4f..14.0f,
            )
            Text("Length: ${unitSystem.formatLength(draft.lengthMeters)}", style = MaterialTheme.typography.titleSmall)
            Slider(
                value = draft.lengthMeters.toFloat(),
                onValueChange = { onUpdate(null, null, (it * 5).toInt() / 5.0, null, null, null, null) },
                valueRange = 2.4f..14.0f,
            )

            Spacer(modifier = Modifier.height(14.dp))
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { showAdvanced = !showAdvanced },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Advanced Options", style = MaterialTheme.typography.titleSmall)
                    Icon(
                        imageVector = if (showAdvanced) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (showAdvanced) "Hide advanced options" else "Show advanced options",
                    )
                }
            }

            AnimatedVisibility(visible = showAdvanced) {
                Column(
                    modifier = Modifier.padding(top = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("Style Preset", style = MaterialTheme.typography.titleSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(StylePreset.entries) { preset ->
                            FilterChip(
                                selected = preset == draft.stylePreset,
                                onClick = { onUpdate(null, null, null, preset.defaultFloor, preset.defaultWallHex, preset, null) },
                                label = { Text(preset.label) },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = draft.notes,
                        onValueChange = { if (it.length <= 600) onUpdate(null, null, null, null, null, null, it) },
                        label = { Text("Project Notes (Encrypted)") },
                        maxLines = 3,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
