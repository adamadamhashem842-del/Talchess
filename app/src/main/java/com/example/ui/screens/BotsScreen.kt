package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.example.chess.BotCatalog
import com.example.chess.BotTier
import com.example.chess.ChessBot
import com.example.chess.PieceColor

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BotsScreen(
    activeBotId: String?,
    onChallengeBot: (ChessBot, PieceColor) -> Unit,
    onAuditionBotVoiceline: (ChessBot, String) -> Unit = { _, _ -> },
    onBack: () -> Unit
) {
    var selectedTier by remember { mutableStateOf<BotTier?>(null) }
    var colorChoice by remember { mutableStateOf<PieceColor?>(PieceColor.WHITE) }

    val filteredBots = remember(selectedTier) {
        if (selectedTier == null) BotCatalog.all else BotCatalog.all.filter { it.tier == selectedTier }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("bots_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Chess Bots Arena",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "8 voiced personality bots from 450 to 2100 ELO — free & offline-ready",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Tier Filters
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedTier == null,
                            onClick = { selectedTier = null },
                            label = { Text("All (${BotCatalog.all.size})") }
                        )
                    }
                    items(BotTier.entries) { tier ->
                        FilterChip(
                            selected = selectedTier == tier,
                            onClick = { selectedTier = tier },
                            label = { Text(tier.label) }
                        )
                    }
                }
            }

            // Side Selector
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = colorChoice == PieceColor.WHITE,
                        onClick = { colorChoice = PieceColor.WHITE },
                        label = { Text("Play White") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = colorChoice == PieceColor.BLACK,
                        onClick = { colorChoice = PieceColor.BLACK },
                        label = { Text("Play Black") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = colorChoice == null,
                        onClick = { colorChoice = null },
                        label = { Text("Random") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            items(filteredBots, key = { it.id }) { bot ->
                val isCurrent = bot.id == activeBotId
                val accent = botTierAccentColor(bot.tier)
                var previewQuote by remember(bot.id) { mutableStateOf(bot.openingLine) }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (isCurrent) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
                    tonalElevation = if (isCurrent) 5.dp else 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (isCurrent) {
                                Modifier.border(1.5.dp, accent, RoundedCornerShape(20.dp))
                            } else Modifier
                        )
                        .testTag("bot_card_${bot.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            BotAvatarBadge(bot = bot, sizeDp = 64)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = bot.name,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = accent.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = "${bot.elo} ELO",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accent,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${bot.tier.label} • ${bot.tagline} • ${bot.playStyleLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }

                        Text(
                            text = bot.bio,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Text(
                            text = "\"$previewQuote\"",
                            style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(
                                "Opening" to { bot.randomOpening() },
                                "Capture" to { bot.randomCapture() },
                                "Check" to { bot.randomCheck() },
                                "Sacrifice" to { bot.randomSacrifice() }
                            ).forEach { (label, picker) ->
                                AssistChip(
                                    onClick = {
                                        val line = picker()
                                        previewQuote = line
                                        onAuditionBotVoiceline(bot, line)
                                    },
                                    label = { Text(label) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = "Hear ${bot.name} $label voiceline",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                )
                            }
                        }

                        Button(
                            onClick = {
                                val resolvedColor = colorChoice ?: listOf(PieceColor.WHITE, PieceColor.BLACK).random()
                                onChallengeBot(bot, resolvedColor)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("play_chess_bot_${bot.id}"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = MaterialTheme.colorScheme.surface
                            )
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Play vs ${bot.name}")
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }
}

@Composable
fun BotAvatarBadge(
    bot: ChessBot,
    sizeDp: Int = 48
) {
    val accent = botTierAccentColor(bot.tier)
    Image(
        painter = painterResource(id = bot.avatarRes),
        contentDescription = "${bot.name} portrait",
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .border(2.dp, accent, CircleShape)
    )
}

@Composable
private fun botTierAccentColor(tier: BotTier): Color = when (tier) {
    BotTier.BEGINNER -> MaterialTheme.colorScheme.primary
    BotTier.INTERMEDIATE -> MaterialTheme.colorScheme.secondary
    BotTier.ADVANCED -> MaterialTheme.colorScheme.tertiary
    BotTier.MASTER -> MaterialTheme.colorScheme.error
}
