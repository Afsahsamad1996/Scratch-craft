package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CraftProject
import com.example.data.PinterestAesthetics
import com.example.data.UserProfile
import java.util.Locale

private data class StrategyPhase(
    val number: String,
    val title: String,
    val summary: String
)

private val ViralFromScratchPlaybook = listOf(
    StrategyPhase(
        "01",
        "Scroll-Stopping \"From Scratch\" Hook (0–3s)",
        "Open with the raw salvaged object in frame beside a flash of the finished Pinterest reveal + exact cost vs boutique value."
    ),
    StrategyPhase(
        "02",
        "Competence & Zero-Waste Sourcing (3–12s)",
        "Show where to score parts free (Buy Nothing, thrift salvage) or at a local hardware aisle—builds trust and high save rates."
    ),
    StrategyPhase(
        "03",
        "Maker Character Stage-by-Stage Build (12–40s)",
        "Your signature maker character explains every cut, sand, and finish with bold burned-in step captions so muted viewers stay hooked."
    ),
    StrategyPhase(
        "04",
        "Real-Time AR Transformation & ASMR Reveal (40–52s)",
        "Match-cut the AR overlay blueprint directly into sunlit Pinterest editorial styling—triggers replays and shares."
    ),
    StrategyPhase(
        "05",
        "Audience Demand & Marketplace Drop (52–60s)",
        "Route viewers from Pinterest Idea Pins, Reels & Shorts to your Etsy/Shop drop or digital blueprint link while demand peaks."
    )
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StrategyAndProfileScreen(
    profile: UserProfile,
    projects: List<CraftProject>,
    onSaveProfile: (
        displayName: String,
        makerCharacterName: String,
        makerCharacterStyle: String,
        preferredAesthetic: String,
        cityOrRegion: String
    ) -> Unit,
    onSignOut: () -> Unit
) {
    var displayName by remember { mutableStateOf(profile.displayName) }
    var characterName by remember { mutableStateOf(profile.makerCharacterName) }
    var characterStyle by remember { mutableStateOf(profile.makerCharacterStyle) }
    var preferredAesthetic by remember { mutableStateOf(profile.preferredAesthetic) }
    var cityOrRegion by remember { mutableStateOf(profile.cityOrRegion) }
    var monthlyUnits by remember { mutableFloatStateOf(12f) }

    LaunchedEffect(profile) {
        displayName = profile.displayName
        characterName = profile.makerCharacterName
        characterStyle = profile.makerCharacterStyle
        preferredAesthetic = profile.preferredAesthetic
        cityOrRegion = profile.cityOrRegion
    }

    val avgProfitPerUnit = remember(projects) {
        if (projects.isEmpty()) 58.0
        else projects.map { it.estimatedProfitUsd }.average()
    }
    val projectedMonthlyNet = avgProfitPerUnit * monthlyUnits.toDouble()

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "CONTENT STRATEGY & MONETIZATION",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Grow, Go Viral & Sell",
                    style = MaterialTheme.typography.headlineMedium
                )
            }

            // Revenue Estimator Card
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoGraph,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "Monthly Handmade Revenue Estimator",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    Text(
                        text = "$${String.format(Locale.US, "%,.0f", projectedMonthlyNet)} / month",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = "Based on ${monthlyUnits.toInt()} pieces/mo × $${avgProfitPerUnit.toInt()} avg net margin across ${projects.size.coerceAtLeast(1)} blueprint(s).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                    )
                    Slider(
                        value = monthlyUnits,
                        onValueChange = { monthlyUnits = it },
                        valueRange = 2f..50f
                    )
                }
            }

            // 5-Stage Repeatable Content Strategy Outline
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(22.dp),
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "THE 5-STAGE VIRAL DIY PLAYBOOK",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    ViralFromScratchPlaybook.forEach { phase ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = phase.number,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = phase.title,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = phase.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Maker Persona & Local Sourcing Profile Form
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(22.dp),
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_maker_avatar_1796289947275),
                            contentDescription = "Maker persona portrait",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Studio & Character Settings",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Synced to your private cloud account",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text("Studio Brand Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = characterName,
                        onValueChange = { characterName = it },
                        label = { Text("Default Maker Character Host") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = characterStyle,
                        onValueChange = { characterStyle = it },
                        label = { Text("Character Appearance for AI Step Visuals") },
                        minLines = 2,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = cityOrRegion,
                        onValueChange = { cityOrRegion = it },
                        label = { Text("City / Area for Local Store & Salvage Search") },
                        placeholder = { Text("e.g. Austin, TX or Brooklyn, NY") },
                        leadingIcon = { Icon(Icons.Rounded.LocationOn, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "DEFAULT PINTEREST AESTHETIC",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PinterestAesthetics.forEach { style ->
                            FilterChip(
                                selected = preferredAesthetic == style,
                                onClick = { preferredAesthetic = style },
                                label = { Text(style) }
                            )
                        }
                    }

                    Button(
                        onClick = {
                            onSaveProfile(
                                displayName,
                                characterName,
                                characterStyle,
                                preferredAesthetic,
                                cityOrRegion
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_profile_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Save Studio Settings")
                    }
                }
            }

            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Sign Out")
            }
        }
    }
}
