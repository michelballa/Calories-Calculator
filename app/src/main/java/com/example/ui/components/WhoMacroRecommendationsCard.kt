package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.calculator.WhoMacroFoodRecommender
import com.example.domain.calculator.WhoMacroFoodRecommender.RecommendationFocus
import com.example.domain.calculator.WhoMacroFoodRecommender.RecommendedFoodEntry
import com.example.domain.calculator.WhoMacroFoodRecommender.WhoRecommendationSummary
import com.example.ui.theme.CalorieFitTheme
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun WhoMacroRecommendationsCard(
    summary: WhoRecommendationSummary,
    selectedFocus: RecommendationFocus,
    onSelectFocus: (RecommendationFocus) -> Unit,
    onQuickLogRecommendation: (RecommendedFoodEntry) -> Unit,
    onCustomizeRecommendation: (RecommendedFoodEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val gaps = summary.gaps
    val semantic = CalorieFitTheme.colors

    CalorieFitCard(
        modifier = modifier.testTag("diary_who_recommendations_card"),
        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.HealthAndSafety,
                    contentDescription = "WHO nutrition recommendations",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "WHO Macro Gap Picks",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Healthy foods to fill today's remaining macros",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (gaps.isOverWhoFatCap) {
                    semantic.errorBg
                } else {
                    semantic.brandSoftBg
                }
            ) {
                Text(
                    text = if (gaps.isOverWhoFatCap) {
                        "Fat ${gaps.currentFatPercentOfEnergy.roundToInt()}% (>30%)"
                    } else {
                        "WHO <=30% Fat"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (gaps.isOverWhoFatCap) semantic.onErrorBg else semantic.onBrandSoftBg,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Remaining macro gap pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("who_rec_gaps_row"),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MacroGapPill(
                label = "Protein left",
                grams = gaps.remainingProteinGrams,
                accent = semantic.proteinAccent,
                containerBg = semantic.proteinSoftBg,
                modifier = Modifier.weight(1f)
            )
            MacroGapPill(
                label = "Carbs left",
                grams = gaps.remainingCarbsGrams,
                accent = semantic.carbsAccent,
                containerBg = semantic.carbsSoftBg,
                modifier = Modifier.weight(1f)
            )
            MacroGapPill(
                label = "Fat left",
                grams = gaps.remainingFatGrams,
                accent = semantic.fatAccent,
                containerBg = semantic.fatSoftBg,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = summary.whoGuidanceBanner,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("who_rec_guidance_banner")
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Focus filter chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(RecommendationFocus.entries) { focus ->
                FilterChip(
                    selected = selectedFocus == focus,
                    onClick = { onSelectFocus(focus) },
                    label = {
                        Text(
                            text = focus.label,
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier.testTag("who_rec_focus_${focus.name.lowercase(Locale.US)}")
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        if (summary.recommendations.isEmpty()) {
            Text(
                text = "Food catalog loading — recommendations will appear shortly.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(end = 4.dp),
                modifier = Modifier.testTag("who_rec_carousel")
            ) {
                items(summary.recommendations, key = { it.food.id }) { item ->
                    RecommendedFoodMiniCard(
                        item = item,
                        onQuickLog = { onQuickLogRecommendation(item) },
                        onCustomize = { onCustomizeRecommendation(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun MacroGapPill(
    label: String,
    grams: Double,
    accent: Color,
    containerBg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = containerBg,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "${grams.roundToInt()}g",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RecommendedFoodMiniCard(
    item: RecommendedFoodEntry,
    onQuickLog: () -> Unit,
    onCustomize: () -> Unit
) {
    val semantic = CalorieFitTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .width(232.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onCustomize)
            .testTag("who_rec_card_${item.food.id}")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = semantic.brandSoftBg
                ) {
                    Text(
                        text = item.whoBadge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = semantic.onBrandSoftBg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = "${item.calories} kcal",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Text(
                text = item.food.name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = "${item.servingLabel} · P ${formatG(item.proteinGrams)} · C ${formatG(item.carbsGrams)} · F ${formatG(item.fatGrams)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = item.reasonText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tap to adjust",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    onClick = onQuickLog,
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("who_rec_log_${item.food.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Log ${item.food.name}",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Log ${item.suggestedMealType.title}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }
    }
}

private fun formatG(value: Double): String = "${value.roundToInt()}g"
