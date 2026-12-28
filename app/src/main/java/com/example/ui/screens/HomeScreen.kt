package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Architecture
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SquareFoot
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CountryLocale
import com.example.data.CuratedCatalog
import com.example.data.DesignInspiration
import com.example.data.HeroKey
import com.example.data.RoomProject
import com.example.data.RoomType
import com.example.data.StylePreset
import com.example.data.UnitSystem
import com.example.data.WorkspaceSummary
import com.example.ui.components.EditorialRoomImage
import com.example.ui.components.MiniFloorPlanPreview
import com.example.ui.components.TooltipIconButton
import com.example.ui.components.parseHexColor
import com.example.ui.viewmodel.StudioDraft
import com.example.ui.viewmodel.UiState
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    displayName: String,
    unitSystem: UnitSystem,
    countryLocale: CountryLocale,
    projectsState: UiState<List<RoomProject>>,
    summary: WorkspaceSummary?,
    recoverableDraft: StudioDraft?,
    onRestoreDraft: () -> Unit,
    onDismissDraft: () -> Unit,
    onOpenCommandPalette: () -> Unit,
    onCreateRoomClick: () -> Unit,
    onOpenProject: (RoomProject) -> Unit,
    onTryInspiration: (DesignInspiration) -> Unit,
    onToggleFavorite: (RoomProject) -> Unit,
    onToggleArchive: (RoomProject) -> Unit,
    onDeleteProject: (RoomProject) -> Unit,
    onBulkFavorite: (Set<String>, Boolean) -> Unit,
    onBulkArchive: (Set<String>, Boolean) -> Unit,
    onBulkDelete: (Set<String>) -> Unit,
    onToggleUnits: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var headerVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { headerVisible = true }

    var searchQuery by remember { mutableStateOf("") }
    var filterRoomType by remember { mutableStateOf<RoomType?>(null) }
    var filterStyle by remember { mutableStateOf<StylePreset?>(null) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var showArchived by remember { mutableStateOf(false) }

    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showBulkDeleteConfirm by remember { mutableStateOf(false) }

    val allProjects = (projectsState as? UiState.Success)?.data ?: emptyList()

    // Use materialized view metrics when available, otherwise fallback cleanly
    val activeCount = summary?.activeCount?.toInt() ?: allProjects.count { !it.archived }
    val archivedCount = summary?.archivedCount?.toInt() ?: allProjects.count { it.archived }
    val totalAreaSqm = summary?.totalAreaSqm ?: allProjects.filterNot { it.archived }.sumOf { it.widthMeters * it.lengthMeters }
    val totalBudgetUsd = summary?.totalBudgetUsd ?: allProjects.filterNot { it.archived }.sumOf { it.budgetEstimateUsd }

    val filteredProjects = remember(allProjects, searchQuery, filterRoomType, filterStyle, favoritesOnly, showArchived) {
        val q = searchQuery.trim().lowercase()
        allProjects.filter { p ->
            (if (showArchived) p.archived else !p.archived) &&
                (!favoritesOnly || p.favorite) &&
                (filterRoomType == null || p.roomTypeEnum == filterRoomType) &&
                (filterStyle == null || p.styleEnum == filterStyle) &&
                (q.isEmpty() || p.name.lowercase().contains(q) || p.roomTypeEnum.label.lowercase().contains(q) || p.styleEnum.label.lowercase().contains(q))
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Header with Command Palette trigger + Units chip
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "STUDIO WORKSPACE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Hello, ${displayName.substringBefore(' ')}",
                        style = MaterialTheme.typography.displayMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TooltipIconButton(
                        tooltip = "Command palette (Ctrl+K)",
                        onClick = onOpenCommandPalette,
                        modifier = Modifier.testTag("open_command_palette_button"),
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = "Open command palette")
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(50.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50.dp))
                            .clickable(onClick = onToggleUnits)
                            .testTag("unit_toggle_chip"),
                    ) {
                        Text(
                            text = if (unitSystem == UnitSystem.METRIC) "m²" else "ft²",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                    }
                }
            }
        }

        // Autosaved Draft Recovery Banner
        if (recoverableDraft != null) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .testTag("restore_draft_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestoreFromTrash,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Unsaved draft found", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = recoverableDraft.name,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        TextButton(onClick = onDismissDraft) { Text("Discard") }
                        Button(onClick = onRestoreDraft, shape = RoundedCornerShape(10.dp)) {
                            Text("Restore")
                        }
                    }
                }
            }
        }

        // Hero cutaway architectural banner
        item {
            AnimatedVisibility(
                visible = headerVisible,
                enter = fadeIn() + slideInVertically(spring(dampingRatio = 0.82f)) { 36 },
            ) {
                Card(
                    shape = RoundedCornerShape(28.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                ) {
                    Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9.5f)) {
                        EditorialRoomImage(
                            heroKey = HeroKey.STUDIO,
                            contentDescription = "Sunlit apartment floor plan cutaway",
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Transparent,
                                            Color.Black.copy(alpha = 0.14f),
                                            Color.Black.copy(alpha = 0.78f),
                                        )
                                    )
                                ),
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(20.dp),
                        ) {
                            Text(
                                text = "Plan your next space",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Drag furniture, switch to Iso 3D, and track budgets in ${countryLocale.currencyCode}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.88f),
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = onCreateRoomClick,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                    ),
                                    modifier = Modifier.testTag("hero_new_room_button"),
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("New Room")
                                }
                                FilledTonalButton(
                                    onClick = { onTryInspiration(CuratedCatalog.inspirations.last()) },
                                    shape = RoundedCornerShape(14.dp),
                                ) {
                                    Text("Open Loft")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Materialized summary metrics strip (country-localized budget)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val areaLabel = if (unitSystem == UnitSystem.METRIC) {
                    String.format(Locale.US, "%.0f m²", totalAreaSqm)
                } else {
                    "${(totalAreaSqm * 10.7639).roundToInt()} ft²"
                }
                StatTile(Icons.Rounded.Architecture, "$activeCount", "Active", Modifier.weight(0.85f))
                StatTile(Icons.Rounded.SquareFoot, areaLabel, "Planned", Modifier.weight(1f))
                StatTile(Icons.Rounded.Payments, countryLocale.formatMoneyUsd(totalBudgetUsd), "Est. Budget", Modifier.weight(1.25f))
            }
        }

        // Section Header + Bulk Selection toggle
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (showArchived) "Archived ($archivedCount)" else "Your Layouts ($activeCount)",
                    style = MaterialTheme.typography.headlineSmall,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (allProjects.isNotEmpty()) {
                        TooltipIconButton(
                            tooltip = if (selectionMode) "Exit selection" else "Select multiple layouts",
                            onClick = {
                                selectionMode = !selectionMode
                                if (!selectionMode) selectedIds = emptySet()
                            },
                            modifier = Modifier.testTag("toggle_bulk_select_button"),
                        ) {
                            Icon(
                                imageVector = if (selectionMode) Icons.Rounded.Close else Icons.Rounded.Checklist,
                                contentDescription = if (selectionMode) "Exit selection" else "Select multiple",
                            )
                        }
                    }
                }
            }
        }

        // Search input + multi-facet filter chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search layouts by name, room, or style…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            TooltipIconButton(tooltip = "Clear search", onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .testTag("home_search_input"),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        FilterChip(
                            selected = !showArchived,
                            onClick = { showArchived = false; selectedIds = emptySet() },
                            label = { Text("Active") },
                        )
                    }
                    item {
                        FilterChip(
                            selected = showArchived,
                            onClick = { showArchived = true; selectedIds = emptySet() },
                            label = { Text("Archived ($archivedCount)") },
                        )
                    }
                    item {
                        FilterChip(
                            selected = favoritesOnly,
                            onClick = { favoritesOnly = !favoritesOnly },
                            label = { Text("Starred") },
                            leadingIcon = if (favoritesOnly) {
                                { Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                        )
                    }
                    items(RoomType.entries) { type ->
                        FilterChip(
                            selected = filterRoomType == type,
                            onClick = { filterRoomType = if (filterRoomType == type) null else type },
                            label = { Text(type.label) },
                        )
                    }
                    items(StylePreset.entries) { style ->
                        FilterChip(
                            selected = filterStyle == style,
                            onClick = { filterStyle = if (filterStyle == style) null else style },
                            label = { Text(style.label) },
                        )
                    }
                }
            }
        }

        // Contextual Bulk Action Bar
        if (selectionMode && selectedIds.isNotEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .testTag("bulk_action_bar"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${selectedIds.size} selected",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Row {
                            TooltipIconButton(
                                tooltip = "Star selected",
                                onClick = {
                                    onBulkFavorite(selectedIds, true)
                                    selectedIds = emptySet()
                                    selectionMode = false
                                },
                            ) {
                                Icon(Icons.Rounded.Star, contentDescription = "Star selected")
                            }
                            TooltipIconButton(
                                tooltip = if (showArchived) "Restore selected" else "Archive selected",
                                onClick = {
                                    onBulkArchive(selectedIds, !showArchived)
                                    selectedIds = emptySet()
                                    selectionMode = false
                                },
                            ) {
                                Icon(
                                    imageVector = if (showArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                                    contentDescription = if (showArchived) "Restore selected" else "Archive selected",
                                )
                            }
                            TooltipIconButton(
                                tooltip = "Delete selected",
                                onClick = { showBulkDeleteConfirm = true },
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete selected",
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
            }
        }

        when (projectsState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(strokeWidth = 2.5.dp)
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    ) {
                        Text(
                            text = projectsState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            }
            is UiState.Success -> {
                if (filteredProjects.isEmpty()) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp)),
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Architecture,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = if (allProjects.isEmpty()) "No room plans yet" else "No layouts match filters",
                                    style = MaterialTheme.typography.titleLarge,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (allProjects.isEmpty()) "Start from scratch or launch one of our curated blueprints below."
                                    else "Try clearing search terms or switching filter chips.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                if (allProjects.isEmpty()) {
                                    Button(
                                        onClick = onCreateRoomClick,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.testTag("empty_create_room_button"),
                                    ) {
                                        Text("Create First Room")
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = {
                                            searchQuery = ""
                                            filterRoomType = null
                                            filterStyle = null
                                            favoritesOnly = false
                                            showArchived = false
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                    ) {
                                        Text("Reset Filters")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(filteredProjects, key = { it.id }) { project ->
                        val isSelected = selectedIds.contains(project.id)
                        ProjectRoomCard(
                            project = project,
                            unitSystem = unitSystem,
                            countryLocale = countryLocale,
                            selectionMode = selectionMode,
                            selected = isSelected,
                            onClick = {
                                if (selectionMode) {
                                    selectedIds = if (isSelected) selectedIds - project.id else selectedIds + project.id
                                } else {
                                    onOpenProject(project)
                                }
                            },
                            onLongClick = {
                                selectionMode = true
                                selectedIds = selectedIds + project.id
                            },
                            onToggleFavorite = { onToggleFavorite(project) },
                            onToggleArchive = { onToggleArchive(project) },
                            onDelete = { onDeleteProject(project) },
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                    }
                }
            }
        }

        // Starter Blueprints strip
        item {
            Column {
                Text(
                    text = "Quick-Start Blueprints",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                Spacer(modifier = Modifier.height(12.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(CuratedCatalog.inspirations, key = { it.key }) { item ->
                        StarterBlueprintCard(
                            inspiration = item,
                            unitSystem = unitSystem,
                            countryLocale = countryLocale,
                            onClick = { onTryInspiration(item) },
                        )
                    }
                }
            }
        }
    }

    if (showBulkDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showBulkDeleteConfirm = false },
            title = { Text("Delete ${selectedIds.size} layouts?") },
            text = { Text("This permanently removes the selected room plans from your workspace.") },
            confirmButton = {
                Button(
                    onClick = {
                        val ids = selectedIds
                        showBulkDeleteConfirm = false
                        selectedIds = emptySet()
                        selectionMode = false
                        onBulkDelete(ids)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBulkDeleteConfirm = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun StatTile(
    icon: ImageVector,
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(20.dp),
        tonalElevation = 1.dp,
        modifier = modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), RoundedCornerShape(20.dp)),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ProjectRoomCard(
    project: RoomProject,
    unitSystem: UnitSystem,
    countryLocale: CountryLocale,
    selectionMode: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleArchive: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val updatedLabel = project.updatedAt?.toDate()?.let { countryLocale.formatDate(it) } ?: "Today"
    Surface(
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        else MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(22.dp),
        tonalElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                shape = RoundedCornerShape(22.dp),
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .testTag("project_card_${project.id}"),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer),
            ) {
                MiniFloorPlanPreview(project = project, modifier = Modifier.fillMaxSize())
                if (selectionMode && selected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Selected",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = project.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${project.roomTypeEnum.label} • ${project.styleEnum.label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${unitSystem.formatArea(project.widthMeters, project.lengthMeters)} • ${countryLocale.formatMoneyUsd(project.budgetEstimateUsd)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "$updatedLabel • ${project.furniture.size} pcs",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!selectionMode) {
                Column {
                    TooltipIconButton(
                        tooltip = if (project.favorite) "Remove star" else "Star layout",
                        onClick = onToggleFavorite,
                    ) {
                        Icon(
                            imageVector = if (project.favorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = if (project.favorite) "Unfavorite layout" else "Favorite layout",
                            tint = if (project.favorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row {
                        TooltipIconButton(
                            tooltip = if (project.archived) "Restore layout" else "Archive layout",
                            onClick = onToggleArchive,
                        ) {
                            Icon(
                                imageVector = if (project.archived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                                contentDescription = if (project.archived) "Restore layout" else "Archive layout",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        TooltipIconButton(
                            tooltip = "Delete layout",
                            onClick = onDelete,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete layout",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StarterBlueprintCard(
    inspiration: DesignInspiration,
    unitSystem: UnitSystem,
    countryLocale: CountryLocale,
    onClick: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .width(232.dp)
            .clickable(onClick = onClick)
            .testTag("starter_blueprint_${inspiration.key}"),
    ) {
        Column {
            EditorialRoomImage(
                heroKey = inspiration.heroKey,
                contentDescription = inspiration.title,
                modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f),
            )
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = inspiration.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${unitSystem.formatArea(inspiration.widthMeters, inspiration.lengthMeters)} • ${countryLocale.formatMoneyUsd(inspiration.estimatedBudgetUsd)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        inspiration.paletteHexes.take(3).forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(11.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColor(hex))
                                    .border(0.5.dp, Color.Black.copy(alpha = 0.1f), CircleShape),
                            )
                        }
                    }
                }
            }
        }
    }
}
