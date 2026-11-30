package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsSubway
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocalPharmacy
import androidx.compose.material.icons.filled.LocalPolice
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.SatelliteAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.SafeWalkSession
import com.example.data.SafetyPreferences
import com.example.data.TrustedContact
import com.example.ui.theme.KavachThemeTokens
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SafeWalkScreen(
    preferences: SafetyPreferences,
    contacts: List<TrustedContact>,
    activeWalk: SafeWalkSession?,
    isSubmitting: Boolean,
    onAutoSosToggle: (Boolean) -> Unit,
    onStartSafeWalk: (destination: String, etaMinutes: Int, autoSos: Boolean) -> Unit,
    onMarkArrivedSafe: () -> Unit,
    onEscalateToSos: () -> Unit,
    onRecenterGpsClick: () -> Unit,
    onToastMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val extended = KavachThemeTokens.extended
    var destination by remember { mutableStateOf("Green Park Metro Gate 2") }
    var selectedEtaMinutes by remember { mutableIntStateOf(15) }
    var isCustomEtaSelected by remember { mutableStateOf(false) }
    var showCustomEtaDialog by remember { mutableStateOf(false) }
    var highContrastNightLayer by remember { mutableStateOf(false) }
    var routeDistanceLabel by remember { mutableStateOf("0.9 km • 4 verified CCTV booths • 3 Safe Havens") }
    var routeScore by remember { mutableIntStateOf(94) }

    val arrivalClockText = remember(selectedEtaMinutes) {
        val targetMillis = System.currentTimeMillis() + selectedEtaMinutes * 60_000L
        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        "In $selectedEtaMinutes mins (${fmt.format(Date(targetMillis))})"
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            // Interactive Visual Map Container
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(470.dp)
                    .background(
                        if (highContrastNightLayer) {
                            MaterialTheme.colorScheme.inverseSurface
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        }
                    ),
            ) {
                val mapWidth = maxWidth
                val mapHeight = maxHeight

                SafeWalkMapCanvas(
                    nightMode = highContrastNightLayer,
                    modifier = Modifier.fillMaxSize(),
                )

                // Floating Search Bar & Quick Bookmark Chips
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.96f),
                        shadowElevation = 6.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerLow),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }

                            BasicTextField(
                                value = destination,
                                onValueChange = { destination = it.take(120) },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.labelMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Medium,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("safe_walk_destination_input"),
                                decorationBox = { innerTextField ->
                                    if (destination.isEmpty()) {
                                        Text(
                                            text = "Where are you walking to?",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.outline,
                                        )
                                    }
                                    innerTextField()
                                },
                            )

                            IconButton(
                                onClick = {
                                    onToastMessage("Voice destination ready — speak or tap a safe bookmark")
                                },
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("safe_walk_voice_search_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Mic,
                                    contentDescription = "Voice search",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        BookmarkChip(
                            icon = Icons.Filled.Home,
                            iconTint = MaterialTheme.colorScheme.primary,
                            label = "Home (1.2 km)",
                            onClick = {
                                destination = "Home • Koregaon Park"
                                selectedEtaMinutes = 15
                                isCustomEtaSelected = false
                                routeScore = 96
                                routeDistanceLabel = "1.2 km • 6 verified CCTV booths • 4 Safe Havens"
                            },
                        )
                        BookmarkChip(
                            icon = Icons.Filled.Apartment,
                            iconTint = MaterialTheme.colorScheme.primary,
                            label = "Work Studio",
                            onClick = {
                                destination = "Work Studio • Baner High St"
                                selectedEtaMinutes = 30
                                isCustomEtaSelected = false
                                routeScore = 92
                                routeDistanceLabel = "2.1 km • 5 verified CCTV booths • 3 Safe Havens"
                            },
                        )
                        BookmarkChip(
                            icon = Icons.Filled.LocalCafe,
                            iconTint = MaterialTheme.colorScheme.tertiary,
                            label = "Blue Tokai",
                            onClick = {
                                destination = "Blue Tokai Coffee Roasters"
                                selectedEtaMinutes = 15
                                isCustomEtaSelected = false
                                routeScore = 95
                                routeDistanceLabel = "0.8 km • 4 verified CCTV booths • 2 Safe Havens"
                            },
                        )
                    }
                }

                // Live Telemetry Status Pill
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.94f),
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 16.dp, top = 114.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.tertiary),
                        )
                        Text(
                            text = if (highContrastNightLayer) {
                                "Night Lighting Radar • 100%"
                            } else {
                                "Streetlights Active (100%)"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                // Re-center and Layer Buttons Floating Right
                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 16.dp, top = 114.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.95f),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onRecenterGpsClick)
                            .testTag("map_recenter_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Navigation,
                                contentDescription = stringResource(R.string.cd_recenter_map),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (highContrastNightLayer) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.95f)
                        },
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable {
                                highContrastNightLayer = !highContrastNightLayer
                                onToastMessage(
                                    if (highContrastNightLayer) {
                                        "Night-vision safety corridor layer enabled"
                                    } else {
                                        "Daylight safety map restored"
                                    }
                                )
                            }
                            .testTag("map_layers_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Layers,
                                contentDescription = stringResource(R.string.cd_map_layers),
                                tint = if (highContrastNightLayer) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                // Marker 1: Police Post
                SafeZoneMarker(
                    icon = Icons.Filled.LocalPolice,
                    accentColor = MaterialTheme.colorScheme.primary,
                    title = "Police Post",
                    subtitle = "450m • Sadar Chowki",
                    xOffset = mapWidth * 0.43f,
                    yOffset = mapHeight * 0.31f,
                    onClick = { onToastMessage("Sadar Chowki Police Post — 450m away • 24/7 Duty") },
                )

                // Marker 2: 24/7 Apollo Pharmacy
                SafeZoneMarker(
                    icon = Icons.Filled.LocalPharmacy,
                    accentColor = MaterialTheme.colorScheme.tertiary,
                    title = "24/7 Apollo",
                    subtitle = "300m • Well-lit",
                    xOffset = mapWidth * 0.06f,
                    yOffset = mapHeight * 0.48f,
                    onClick = { onToastMessage("24/7 Apollo Pharmacy — 300m away • Verified Safe Haven") },
                )

                // Marker 3: Metro Safe Hub
                SafeZoneMarker(
                    icon = Icons.Filled.DirectionsSubway,
                    accentColor = MaterialTheme.colorScheme.primary,
                    title = "Metro Safe Hub",
                    subtitle = "650m • CCTV 24h",
                    xOffset = mapWidth * 0.56f,
                    yOffset = mapHeight * 0.44f,
                    onClick = { onToastMessage("Metro Safe Hub — 650m away • 24h CCTV & Security Staff") },
                )

                // Marker 4: HP Plaza
                SafeZoneMarker(
                    icon = Icons.Filled.LocalGasStation,
                    accentColor = MaterialTheme.colorScheme.primaryContainer,
                    title = "HP Plaza • Staffed",
                    subtitle = null,
                    xOffset = mapWidth * 0.48f,
                    yOffset = mapHeight * 0.69f,
                    onClick = { onToastMessage("HP Fuel Plaza — Well-lit 24h staffed safe stop") },
                )

                // Current User Location Pulse Pin
                UserLocationPulsePin(
                    modifier = Modifier.offset(
                        x = mapWidth * 0.16f,
                        y = mapHeight * 0.57f,
                    ),
                )

                // Walking Destination Flag Pin
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.offset(
                        x = mapWidth * 0.69f,
                        y = mapHeight * 0.34f,
                    ),
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .shadow(4.dp, CircleShape)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Flag,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondary),
                    )
                }
            }

            // Bottom Sheet: Start Safe Walk Session (overlapping rounded top)
            Surface(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 10.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = (-24).dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    // Sheet Drag Handle
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(48.dp)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                    )

                    // Header & Route Safety Score
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "LIVE ACCOMPANIMENT",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = if (activeWalk != null) "Safe Walk Active" else "Start Safe Walk",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = extended.tertiaryFixed.copy(alpha = 0.45f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.VerifiedUser,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "$routeScore% Safe",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.tertiary,
                                    )
                                    Text(
                                        text = "AUDITED",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.85f),
                                    )
                                }
                            }
                        }
                    }

                    // Active Walk Live Countdown Card (if walk active)
                    if (activeWalk != null) {
                        ActiveWalkLiveBanner(
                            walk = activeWalk,
                            onMarkArrivedSafe = onMarkArrivedSafe,
                            onEscalateToSos = onEscalateToSos,
                        )
                    }

                    // Route Contextual Intelligence Banner
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                shadowElevation = 1.dp,
                                modifier = Modifier.size(40.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.LightMode,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Optimal Route: High Foot-Traffic",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = routeDistanceLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    // ETA Selection Chips
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Target Arrival Time",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = arrivalClockText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(15, 30, 45).forEach { mins ->
                                val selected = !isCustomEtaSelected && selectedEtaMinutes == mins
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainer
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            selectedEtaMinutes = mins
                                            isCustomEtaSelected = false
                                        }
                                        .testTag("eta_chip_$mins"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "$mins min",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isCustomEtaSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { showCustomEtaDialog = true }
                                    .testTag("eta_chip_custom"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = null,
                                        tint = if (isCustomEtaSelected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isCustomEtaSelected) "${selectedEtaMinutes}m" else "Set",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isCustomEtaSelected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                }
                            }
                        }
                    }

                    // Safety Dead-man Switch Toggle Card
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.errorContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Timer,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp),
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Auto-trigger SOS if check-in missed",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Switch(
                                        checked = preferences.safeWalkAutoSos,
                                        onCheckedChange = onAutoSosToggle,
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                                        ),
                                        modifier = Modifier.testTag("safe_walk_auto_sos_switch"),
                                    )
                                }
                                Text(
                                    text = "We prompt for your discrete PIN. If unverified within 60s, dispatch is alerted and your live voice stream opens.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    // Live Circle Sharing Status Pill
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(modifier = Modifier.width(60.dp).height(26.dp)) {
                                MiniAvatarChip("RK", MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.primary, 0.dp)
                                MiniAvatarChip("MA", MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.tertiary, 16.dp)
                                MiniAvatarChip("+${(contacts.size - 2).coerceAtLeast(2)}", MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary, 32.dp)
                            }
                            Text(
                                text = "${contacts.size.coerceAtLeast(4)} Guardians on standby",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Sensors,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Low Latency",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.tertiary,
                            )
                        }
                    }

                    // Primary Action CTA Button
                    Button(
                        onClick = {
                            if (activeWalk != null) {
                                onMarkArrivedSafe()
                            } else {
                                onStartSafeWalk(
                                    destination.ifBlank { "Green Park Metro Gate 2" },
                                    selectedEtaMinutes,
                                    preferences.safeWalkAutoSos,
                                )
                            }
                        },
                        enabled = !isSubmitting,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (activeWalk != null) {
                                MaterialTheme.colorScheme.tertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            contentColor = if (activeWalk != null) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimary
                            },
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("start_safe_walk_button"),
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp,
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Transmitting Coordinates...", style = MaterialTheme.typography.labelLarge)
                        } else if (activeWalk != null) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Mark Arrived Safe",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.SatelliteAlt,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Share Live Trip with Circle",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCustomEtaDialog) {
        var sliderVal by remember { mutableIntStateOf(selectedEtaMinutes.coerceIn(5, 120)) }
        AlertDialog(
            onDismissRequest = { showCustomEtaDialog = false },
            title = { Text("Set Custom Arrival ETA") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "$sliderVal minutes",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Slider(
                        value = sliderVal.toFloat(),
                        onValueChange = { sliderVal = it.toInt() },
                        valueRange = 5f..120f,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedEtaMinutes = sliderVal
                        isCustomEtaSelected = true
                        showCustomEtaDialog = false
                    },
                ) {
                    Text("Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomEtaDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun ActiveWalkLiveBanner(
    walk: SafeWalkSession,
    onMarkArrivedSafe: () -> Unit,
    onEscalateToSos: () -> Unit,
) {
    val extended = KavachThemeTokens.extended
    var remainingSeconds by remember(walk.id) {
        val elapsedSec = ((System.currentTimeMillis() - walk.createdAtMillis) / 1000L).coerceAtLeast(0L)
        mutableIntStateOf(((walk.etaMinutes * 60L) - elapsedSec).coerceAtLeast(60L).toInt())
    }

    LaunchedEffect(walk.id) {
        while (remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds--
        }
    }

    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = extended.primaryFixed.copy(alpha = 0.4f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "WALK SESSION ACTIVE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = walk.destination,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = String.format("%02d:%02d", mins, secs),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onEscalateToSos,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("walk_escalate_sos_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Alert SOS", color = MaterialTheme.colorScheme.secondary)
                }
                Button(
                    onClick = onMarkArrivedSafe,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiary,
                        contentColor = MaterialTheme.colorScheme.onTertiary,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("walk_arrived_safe_button"),
                ) {
                    Text("I'm Safe")
                }
            }
        }
    }
}

@Composable
private fun SafeWalkMapCanvas(
    nightMode: Boolean,
    modifier: Modifier = Modifier,
) {
    val extended = KavachThemeTokens.extended
    val roadColor = if (nightMode) Color(0xFF33415A) else MaterialTheme.colorScheme.surfaceContainerHighest
    val dotColor = if (nightMode) Color(0xFF4C5E7A) else MaterialTheme.colorScheme.outlineVariant
    val parkColor = extended.tertiaryFixed.copy(alpha = if (nightMode) 0.14f else 0.24f)
    val glowColor = extended.primaryFixedDim.copy(alpha = 0.5f)
    val routeColor = if (nightMode) extended.primaryFixed else MaterialTheme.colorScheme.primaryContainer
    val trafficDotColor = if (nightMode) extended.tertiaryFixed else MaterialTheme.colorScheme.tertiary

    val pulse = rememberInfiniteTransition(label = "foot_traffic_pulse")
    val dot1Alpha by pulse.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400), RepeatMode.Reverse),
        label = "dot1",
    )
    val dot2Alpha by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(1400), RepeatMode.Reverse),
        label = "dot2",
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Ambient dot grid
        val step = 24.dp.toPx()
        var y = step / 2
        while (y < h) {
            var x = step / 2
            while (x < w) {
                drawCircle(
                    color = dotColor.copy(alpha = 0.35f),
                    radius = 1.4.dp.toPx(),
                    center = Offset(x, y),
                )
                x += step
            }
            y += step
        }

        // Safe green park clusters
        val park1 = Path().apply {
            moveTo(-w * 0.05f, h * 0.24f)
            quadraticTo(w * 0.15f, h * 0.22f, w * 0.28f, h * 0.32f)
            lineTo(w * 0.42f, h * 0.44f)
            lineTo(w * 0.22f, h * 0.58f)
            lineTo(-w * 0.05f, h * 0.44f)
            close()
        }
        drawPath(park1, color = parkColor)

        val park2 = Path().apply {
            moveTo(w * 0.7f, h * 0.06f)
            quadraticTo(w * 0.85f, h * 0.02f, w * 1.05f, h * 0.18f)
            lineTo(w * 0.92f, h * 0.32f)
            lineTo(w * 0.65f, h * 0.16f)
            close()
        }
        drawPath(park2, color = parkColor)

        // Major roads network
        val roadStroke = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
        drawPath(
            Path().apply {
                moveTo(-w * 0.05f, h * 0.20f)
                cubicTo(w * 0.3f, h * 0.21f, w * 0.6f, h * 0.18f, w * 1.05f, h * 0.25f)
            },
            color = roadColor,
            style = roadStroke,
        )
        drawPath(
            Path().apply {
                moveTo(w * 0.20f, -h * 0.04f)
                cubicTo(w * 0.21f, h * 0.32f, w * 0.22f, h * 0.62f, w * 0.18f, h * 1.04f)
            },
            color = roadColor,
            style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round),
        )
        drawPath(
            Path().apply {
                moveTo(w * 0.72f, -h * 0.04f)
                cubicTo(w * 0.68f, h * 0.30f, w * 0.70f, h * 0.65f, w * 0.78f, h * 1.04f)
            },
            color = roadColor,
            style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round),
        )
        drawPath(
            Path().apply {
                moveTo(-w * 0.06f, h * 0.70f)
                cubicTo(w * 0.35f, h * 0.64f, w * 0.68f, h * 0.72f, w * 1.06f, h * 0.66f)
            },
            color = roadColor,
            style = Stroke(width = 15.dp.toPx(), cap = StrokeCap.Round),
        )

        // Lit Walkable Safe Route Path
        val safeRoute = Path().apply {
            moveTo(w * 0.19f, h * 0.59f)
            cubicTo(w * 0.32f, h * 0.58f, w * 0.45f, h * 0.54f, w * 0.53f, h * 0.46f)
            cubicTo(w * 0.60f, h * 0.40f, w * 0.66f, h * 0.39f, w * 0.71f, h * 0.38f)
        }
        drawPath(
            path = safeRoute,
            color = glowColor,
            style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round),
        )
        drawPath(
            path = safeRoute,
            color = routeColor,
            style = Stroke(
                width = 4.5.dp.toPx(),
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f),
            ),
        )

        // Foot-traffic pulsing dots
        drawCircle(
            color = trafficDotColor.copy(alpha = dot1Alpha),
            radius = 5.dp.toPx(),
            center = Offset(w * 0.40f, h * 0.54f),
        )
        drawCircle(
            color = trafficDotColor.copy(alpha = dot2Alpha),
            radius = 5.dp.toPx(),
            center = Offset(w * 0.58f, h * 0.43f),
        )
    }
}

@Composable
private fun BookmarkChip(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.94f),
        shadowElevation = 2.dp,
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun SafeZoneMarker(
    icon: ImageVector,
    accentColor: Color,
    title: String,
    subtitle: String?,
    xOffset: Dp,
    yOffset: Dp,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .offset(x = xOffset, y = yOffset)
            .clickable(onClick = onClick),
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.96f),
            shadowElevation = 4.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(15.dp),
                )
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (subtitle != null) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .offset(y = (-5).dp)
                .size(10.dp)
                .rotate(45f)
                .background(accentColor, RoundedCornerShape(2.dp)),
        )
    }
}

@Composable
private fun UserLocationPulsePin(modifier: Modifier = Modifier) {
    val pulse = rememberInfiniteTransition(label = "user_pin_pulse")
    val scale by pulse.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.45f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "scale",
    )
    val alpha by pulse.animateFloat(
        initialValue = 0.45f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "alpha",
    )

    Box(modifier = modifier.size(44.dp), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .scale(scale)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = alpha)),
        )
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        )
        Box(
            modifier = Modifier
                .size(18.dp)
                .shadow(4.dp, CircleShape)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
                .border(2.dp, MaterialTheme.colorScheme.surfaceContainerLowest, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onPrimary),
            )
        }
    }
}

@Composable
private fun MiniAvatarChip(
    text: String,
    bg: Color,
    fg: Color,
    xOffset: Dp,
) {
    Box(
        modifier = Modifier
            .offset(x = xOffset)
            .size(24.dp)
            .clip(CircleShape)
            .background(bg)
            .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            fontWeight = FontWeight.Bold,
            color = fg,
        )
    }
}
