package com.example.ui.screens

import android.content.Context
import android.util.Patterns
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.example.data.CountryLocale
import com.example.data.CuratedCatalog
import com.example.data.DesignInspiration
import com.example.data.HeroKey
import com.example.data.UnitSystem
import com.example.ui.components.EditorialRoomImage
import com.example.ui.components.FloorPlanCanvas
import com.example.ui.components.PlanViewMode
import com.example.ui.components.TooltipIconButton
import kotlin.math.roundToInt

private data class GuideStep(
    val number: String,
    val title: String,
    val body: String,
)

private data class PlanTier(
    val id: String,
    val badge: String,
    val name: String,
    val monthlyUsd: Int,
    val description: String,
    val features: List<String>,
    val highlighted: Boolean,
)

private data class FaqEntry(
    val question: String,
    val answer: String,
)

private data class StoryQuote(
    val quote: String,
    val author: String,
    val role: String,
)

private val GUIDE_STEPS = listOf(
    GuideStep("01", "Measure & pick a mood", "Start with the 3-step room wizard or a curated blueprint in metric or imperial dimensions."),
    GuideStep("02", "Arrange in three views", "Switch live between 2D Plan, warm Styled rendering, and extruded Isometric 3D with autosaved drafts."),
    GuideStep("03", "Share with confidence", "Create 60-minute expiring signed links and track every change in an append-only activity log."),
)

private val PLAN_TIERS = listOf(
    PlanTier(
        id = "starter",
        badge = "Free Forever",
        name = "Starter",
        monthlyUsd = 0,
        description = "Plan single rooms or your apartment right on your device.",
        features = listOf(
            "2D Plan, Styled & Iso 3D views",
            "Up to 10 saved room layouts",
            "Autosaved local drafts",
            "Ctrl+K command palette",
        ),
        highlighted = false,
    ),
    PlanTier(
        id = "studio_pro",
        badge = "Most Popular",
        name = "Studio Pro",
        monthlyUsd = 12,
        description = "For homeowners renovating multiple rooms and independent stylists.",
        features = listOf(
            "Up to 50 active & archived layouts",
            "60-min expiring signed share links",
            "7-region currency & date formatting",
            "Hash-chained activity log & Trust Center",
        ),
        highlighted = true,
    ),
    PlanTier(
        id = "teams",
        badge = "Studios & Firms",
        name = "Teams",
        monthlyUsd = 32,
        description = "Multi-region hosting and shared team workflows when you deploy.",
        features = listOf(
            "Shared client blueprint archives",
            "Admin gateway & device sessions",
            "Priority job pools & live events",
            "Mobile & static web bundle ready",
        ),
        highlighted = false,
    ),
)

private val STORIES = listOf(
    StoryQuote(
        "“We re-planned our entire living room in twenty minutes. The isometric 3D view saved us from ordering a table that was too wide.”",
        "Maya Patel",
        "Homeowner · London",
    ),
    StoryQuote(
        "“Quick unit switching between m² and ft² and crisp blueprints make client walk-throughs calm and effortless.”",
        "Daniel Okafor",
        "Interior Stylist · Toronto",
    ),
    StoryQuote(
        "“Expiring signed share links and encrypted room notes let me collaborate with contractors securely.”",
        "Hana Takahashi",
        "Architect · Tokyo",
    ),
)

private val FAQS = listOf(
    FaqEntry(
        "How do the website and mobile app work together?",
        "This native Android app provides Google Sign-In, cloud sync, encrypted notes, and on-site editing. The companion web studio in Profile → Website & Web App runs as an installable PWA.",
    ),
    FaqEntry(
        "Can I try a room layout before committing?",
        "Yes. Use the live interactive preview above to switch between 2D Plan, Styled, and Isometric 3D, then tap Edit in Studio to customize any curated blueprint.",
    ),
    FaqEntry(
        "How do expiring share links protect my plans?",
        "Share links include a signed token that expires after 60 minutes, and you can verify link safety in the Security Center anytime.",
    ),
    FaqEntry(
        "Do prices and budgets update by country?",
        "Yes. Pick any of the 7 regions below to preview budgets, dates, and plan pricing in USD, GBP, EUR, INR, JPY, CAD, or AUD.",
    ),
)

@Composable
fun AppOverviewScreen(
    unitSystem: UnitSystem,
    countryLocale: CountryLocale,
    onSelectCountry: (CountryLocale) -> Unit,
    onTryInspiration: (DesignInspiration) -> Unit,
    onOpenWebApp: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.applicationContext.getSharedPreferences("roomcraft_updates_prefs", Context.MODE_PRIVATE)
    }

    var previewMode by remember { mutableStateOf(PlanViewMode.STYLED) }
    var selectedInspKey by remember { mutableStateOf(CuratedCatalog.inspirations.first().key) }
    var isYearly by remember { mutableStateOf(false) }
    var expandedFaqIndex by remember { mutableIntStateOf(0) }
    var emailInput by remember { mutableStateOf(prefs.getString("updates_email", "").orEmpty()) }
    var emailStatus by remember { mutableStateOf<String?>(null) }

    val selectedInsp = remember(selectedInspKey) {
        CuratedCatalog.inspirations.firstOrNull { it.key == selectedInspKey }
            ?: CuratedCatalog.inspirations.first()
    }

    BackHandler(onBack = onBack)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TooltipIconButton(
                tooltip = "Back",
                onClick = onBack,
                modifier = Modifier.testTag("overview_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                )
            }
            Text(
                text = "Plans & App Guide",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = countryLocale.shortBadge,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(end = 12.dp),
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                // Hero card
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(270.dp)
                            .clip(RoundedCornerShape(26.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(26.dp)),
                    ) {
                        EditorialRoomImage(
                            heroKey = HeroKey.STUDIO,
                            contentDescription = "Sunlit architectural floor plan loft",
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color.Black.copy(alpha = 0.78f),
                                        ),
                                    ),
                                ),
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "ROOMCRAFT · MOBILE & WEB",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primaryContainer,
                            )
                            Text(
                                text = "Shape calm, sunlit rooms before you move a single chair.",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { onTryInspiration(selectedInsp) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("overview_try_studio_button"),
                                ) {
                                    Text("Open Studio")
                                }
                                OutlinedButton(
                                    onClick = onOpenWebApp,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("overview_open_web_button"),
                                ) {
                                    Text("Web Version", color = Color.White)
                                }
                            }
                        }
                    }
                }

                // Live Interactive 3-View Preview
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp)),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = "INTERACTIVE PREVIEW",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = selectedInsp.title,
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Text(
                                text = "${selectedInsp.subtitle} • ${countryLocale.formatMoneyUsd(selectedInsp.estimatedBudgetUsd)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PlanViewMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = previewMode == mode,
                                        onClick = { previewMode = mode },
                                        label = { Text(mode.label) },
                                        modifier = Modifier.testTag("overview_mode_${mode.name.lowercase()}"),
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp)),
                            ) {
                                FloorPlanCanvas(
                                    widthMeters = selectedInsp.widthMeters,
                                    lengthMeters = selectedInsp.lengthMeters,
                                    floorFinish = selectedInsp.floorFinish,
                                    wallHex = selectedInsp.wallHex,
                                    furniture = selectedInsp.starterFurniture,
                                    selectedUid = null,
                                    viewMode = previewMode,
                                    unitSystem = unitSystem,
                                    snapToGrid = true,
                                    onSelect = {},
                                    onDragStart = {},
                                    onMove = { _, _, _ -> },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(CuratedCatalog.inspirations, key = { it.key }) { insp ->
                                    FilterChip(
                                        selected = insp.key == selectedInsp.key,
                                        onClick = { selectedInspKey = insp.key },
                                        label = { Text(insp.category.label) },
                                    )
                                }
                            }

                            Button(
                                onClick = { onTryInspiration(selectedInsp) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Edit in Full Studio")
                            }
                        }
                    }
                }

                // How It Works
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "HOW IT WORKS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text("From blueprint to shareable room", style = MaterialTheme.typography.titleLarge)
                        GUIDE_STEPS.forEach { step ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(10.dp),
                                    ) {
                                        Text(
                                            text = step.number,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(step.title, style = MaterialTheme.typography.titleMedium)
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = step.body,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Plans & Pricing
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "PLANS & PRICING",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text("Plan your home at your own pace", style = MaterialTheme.typography.titleLarge)

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !isYearly,
                                onClick = { isYearly = false },
                                label = { Text("Monthly") },
                                modifier = Modifier.testTag("billing_monthly_chip"),
                            )
                            FilterChip(
                                selected = isYearly,
                                onClick = { isYearly = true },
                                label = { Text("Yearly (-20%)") },
                                modifier = Modifier.testTag("billing_yearly_chip"),
                            )
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(CountryLocale.entries) { loc ->
                                FilterChip(
                                    selected = loc == countryLocale,
                                    onClick = { onSelectCountry(loc) },
                                    label = { Text(loc.shortBadge) },
                                )
                            }
                        }

                        PLAN_TIERS.forEach { tier ->
                            val effectiveUsd = if (isYearly) (tier.monthlyUsd * 0.8).roundToInt() else tier.monthlyUsd
                            val borderColor = if (tier.highlighted) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                shape = RoundedCornerShape(22.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(if (tier.highlighted) 2.dp else 1.dp, borderColor, RoundedCornerShape(22.dp)),
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = tier.badge.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Bottom,
                                    ) {
                                        Text(tier.name, style = MaterialTheme.typography.titleLarge)
                                        Text(
                                            text = if (effectiveUsd == 0) {
                                                "${countryLocale.formatMoneyUsd(0)} / forever"
                                            } else {
                                                "${countryLocale.formatMoneyUsd(effectiveUsd)} / mo"
                                            },
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    Text(
                                        text = tier.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    tier.features.forEach { feat ->
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(feat, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Stories
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "STORIES",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        STORIES.forEach { item ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = item.quote,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontStyle = FontStyle.Italic,
                                    )
                                    Text(
                                        text = "${item.author} • ${item.role}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                // FAQ Accordion
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "COMMON QUESTIONS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        FAQS.forEachIndexed { index, faq ->
                            val expanded = expandedFaqIndex == index
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                                    .clickable { expandedFaqIndex = if (expanded) -1 else index },
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = faq.question,
                                            style = MaterialTheme.typography.titleSmall,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Icon(
                                            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                            contentDescription = if (expanded) "Collapse answer" else "Expand answer",
                                        )
                                    }
                                    AnimatedVisibility(visible = expanded) {
                                        Text(
                                            text = faq.answer,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(top = 10.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Release Updates (saved locally as preview)
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp)),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text("Release Updates", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Save an email locally on this device to track upcoming releases before connecting a mailing service.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedTextField(
                                value = emailInput,
                                onValueChange = { emailInput = it },
                                label = { Text("Email address") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().testTag("overview_email_input"),
                            )
                            Button(
                                onClick = {
                                    val trimmed = emailInput.trim()
                                    if (!Patterns.EMAIL_ADDRESS.matcher(trimmed).matches()) {
                                        emailStatus = "Please enter a valid email address."
                                    } else {
                                        prefs.edit().putString("updates_email", trimmed).apply()
                                        emailStatus = "Saved locally on this device for release updates."
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().testTag("overview_email_submit"),
                            ) {
                                Text("Save Email")
                            }
                            if (emailStatus != null) {
                                Text(
                                    text = emailStatus.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}
