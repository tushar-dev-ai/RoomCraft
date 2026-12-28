package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.CuratedCatalog
import com.example.data.DesignInspiration
import com.example.data.RoomType
import com.example.data.SavedIdea
import com.example.data.UnitSystem
import com.example.ui.components.EditorialRoomImage
import com.example.ui.components.parseHexColor
import com.example.ui.viewmodel.UiState

@Composable
fun IdeasScreen(
    unitSystem: UnitSystem,
    savedIdeasState: UiState<List<SavedIdea>>,
    onToggleBookmark: (DesignInspiration, Boolean) -> Unit,
    onRemoveSavedIdea: (String) -> Unit,
    onTryInspiration: (DesignInspiration) -> Unit,
    modifier: Modifier = Modifier,
) {
    var tabIndex by remember { mutableIntStateOf(0) }
    var selectedCategory by remember { mutableStateOf<RoomType?>(null) }

    val savedIdeas = (savedIdeasState as? UiState.Success)?.data ?: emptyList()
    val savedKeys = remember(savedIdeas) { savedIdeas.map { it.id }.toSet() }

    val filteredCurated = remember(selectedCategory) {
        if (selectedCategory == null) CuratedCatalog.inspirations
        else CuratedCatalog.inspirations.filter { it.category == selectedCategory }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            Text(
                text = "INTERIOR ARCHIVE",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = "Design Ideas", style = MaterialTheme.typography.displayMedium)
            Spacer(modifier = Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Curated", "Saved (${savedIdeas.size})").forEachIndexed { idx, label ->
                    val active = tabIndex == idx
                    Surface(
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { tabIndex = idx }
                            .testTag("ideas_tab_$idx"),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 12.dp)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        AnimatedContent(
            targetState = tabIndex,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "ideasTabContent",
        ) { activeTab ->
            if (activeTab == 0) {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            item {
                                FilterChip(
                                    selected = selectedCategory == null,
                                    onClick = { selectedCategory = null },
                                    label = { Text("All") },
                                )
                            }
                            items(listOf(RoomType.LIVING, RoomType.KITCHEN, RoomType.BEDROOM, RoomType.STUDIO)) { type ->
                                FilterChip(
                                    selected = selectedCategory == type,
                                    onClick = { selectedCategory = type },
                                    label = { Text(type.label) },
                                )
                            }
                        }
                    }

                    items(filteredCurated, key = { it.key }) { item ->
                        val isSaved = savedKeys.contains("idea_${item.key}")
                        InspirationCard(
                            inspiration = item,
                            unitSystem = unitSystem,
                            isSaved = isSaved,
                            onBookmark = { onToggleBookmark(item, isSaved) },
                            onTry = { onTryInspiration(item) },
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    if (savedIdeas.isEmpty()) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(22.dp),
                                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                            ) {
                                Column(
                                    modifier = Modifier.padding(28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.BookmarkBorder,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(34.dp),
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text("No saved boards yet", style = MaterialTheme.typography.titleLarge)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Tap the bookmark icon on any interior look to collect palettes here.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    } else {
                        items(savedIdeas, key = { it.id }) { idea ->
                            SavedIdeaCard(
                                idea = idea,
                                onDelete = { onRemoveSavedIdea(idea.id) },
                                onTry = {
                                    val match = CuratedCatalog.inspirations.firstOrNull {
                                        "idea_${it.key}" == idea.id || it.heroKey == idea.heroEnum
                                    } ?: CuratedCatalog.inspirations.first()
                                    onTryInspiration(match)
                                },
                            )
                        }
                    }
                    item { Spacer(modifier = Modifier.height(88.dp)) }
                }
            }
        }
    }
}

@Composable
private fun InspirationCard(
    inspiration: DesignInspiration,
    unitSystem: UnitSystem,
    isSaved: Boolean,
    onBookmark: () -> Unit,
    onTry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f)) {
                EditorialRoomImage(
                    heroKey = inspiration.heroKey,
                    contentDescription = inspiration.title,
                    modifier = Modifier.fillMaxSize(),
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.9f),
                    shape = CircleShape,
                    modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
                ) {
                    IconButton(onClick = onBookmark, modifier = Modifier.testTag("bookmark_${inspiration.key}")) {
                        Icon(
                            imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = if (isSaved) "Remove bookmark" else "Bookmark idea",
                            tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                Surface(
                    color = Color.Black.copy(alpha = 0.58f),
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier.align(Alignment.BottomStart).padding(14.dp),
                ) {
                    Text(
                        text = "${inspiration.stylePreset.label.uppercase()} • ${unitSystem.formatArea(inspiration.widthMeters, inspiration.lengthMeters)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
            Column(modifier = Modifier.padding(18.dp)) {
                Text(inspiration.title, style = MaterialTheme.typography.headlineSmall)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = inspiration.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        inspiration.paletteHexes.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColor(hex))
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                            )
                        }
                    }
                    Button(
                        onClick = onTry,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("try_layout_${inspiration.key}"),
                    ) {
                        Text("Try Layout")
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedIdeaCard(
    idea: SavedIdea,
    onDelete: () -> Unit,
    onTry: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(20.dp),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            .clickable(onClick = onTry),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            EditorialRoomImage(
                heroKey = idea.heroEnum,
                contentDescription = idea.title,
                modifier = Modifier.size(84.dp).clip(RoundedCornerShape(14.dp)),
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(idea.title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = idea.categoryEnum.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    idea.paletteHexes.take(5).forEach { hex ->
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(parseHexColor(hex))
                                .border(0.6.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                        )
                    }
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Remove saved idea",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
