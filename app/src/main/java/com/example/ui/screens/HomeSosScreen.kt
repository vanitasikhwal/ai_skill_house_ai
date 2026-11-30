package com.example.ui.screens

import android.content.Intent
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.ShareLocation
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AlertMode
import com.example.data.KavachAssets
import com.example.data.SafetyPreferences
import com.example.data.SosIncident
import com.example.data.TrustedContact
import com.example.ui.theme.KavachThemeTokens
import kotlinx.coroutines.delay

@Composable
fun HomeSosScreen(
    preferences: SafetyPreferences,
    contacts: List<TrustedContact>,
    activeSos: SosIncident?,
    gpsAccuracyMeters: Int,
    liveLocationLabel: String,
    sosGraceSeconds: Int?,
    fakeCallCountdownSeconds: Int?,
    onAlertModeChange: (AlertMode) -> Unit,
    onSosHoldComplete: () -> Unit,
    onCancelSosGrace: () -> Unit,
    onOpenActiveEmergency: () -> Unit,
    onNavigateToSafeWalk: () -> Unit,
    onNavigateToCircle: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onTriggerFakeCall: () -> Unit,
    onCancelFakeCallCountdown: () -> Unit,
    onLocationSharedToast: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val extended = KavachThemeTokens.extended
    val guardianCount = contacts.size.coerceAtLeast(4)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 1. Telemetry & Shield Status Pill Bar
            item(key = "telemetry_bar") {
                TelemetryStatusBar(gpsAccuracyMeters = gpsAccuracyMeters)
            }

            // Active Grace Period / Scheduled Fake Call Alert Banners
            if (sosGraceSeconds != null) {
                item(key = "sos_grace_banner") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary,
                        shadowElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Dispatching SOS in ${sosGraceSeconds}s...",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondary,
                                )
                                Text(
                                    text = "Tap Cancel if triggered accidentally",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.9f),
                                )
                            }
                            Button(
                                onClick = onCancelSosGrace,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.onSecondary,
                                    contentColor = MaterialTheme.colorScheme.secondary,
                                ),
                                shape = CircleShape,
                                modifier = Modifier.testTag("cancel_sos_grace_button"),
                            ) {
                                Text("Cancel", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (fakeCallCountdownSeconds != null) {
                item(key = "fake_call_countdown_banner") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.inverseSurface,
                        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PhoneInTalk,
                                    contentDescription = null,
                                    tint = extended.primaryFixed,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Fake call from ${preferences.fakeCallerName} in ${fakeCallCountdownSeconds}s",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.inverseOnSurface,
                                )
                            }
                            TextButton(
                                onClick = onCancelFakeCallCountdown,
                                modifier = Modifier.testTag("cancel_fake_call_timer_button"),
                            ) {
                                Text("Cancel", color = extended.primaryFixed)
                            }
                        }
                    }
                }
            }

            // 2. Reassurance / Active Net Banner
            item(key = "reassurance_banner") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shadowElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onNavigateToCircle)
                        .testTag("safety_net_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VerifiedUser,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.safety_net_active),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Text(
                                text = "$guardianCount Guardians on standby • Live sync ready",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        StackedGuardianInitials(contacts = contacts)
                    }
                }
            }

            // 3. Centerpiece Emergency Action Zone (2s Hold Button + Mode Switcher)
            item(key = "sos_centerpiece") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    SosHoldButton(
                        onHoldCompleted = {
                            triggerHapticVibration(context)
                            onSosHoldComplete()
                        },
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.TouchApp,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(R.string.release_cancel_window),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    AlertModeSegmentedControl(
                        selectedMode = preferences.resolvedAlertMode(),
                        onModeSelected = onAlertModeChange,
                    )
                }
            }

            // 4. Safety Dispatch Verification Card
            item(key = "dispatch_verification_card") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shadowElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenActiveEmergency)
                        .testTag("emergency_protocol_status_card"),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerLow),
                                contentAlignment = Alignment.Center,
                            ) {
                                AsyncImage(
                                    model = KavachAssets.KAVACH_LOGO_URL,
                                    contentDescription = stringResource(R.string.cd_kavach_logo),
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(30.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (activeSos != null) {
                                        "SOS Broadcast Live (${activeSos.caseCode})"
                                    } else {
                                        stringResource(R.string.emergency_protocol_active)
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (activeSos != null) {
                                        MaterialTheme.colorScheme.secondary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = stringResource(R.string.direct_dispatch_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    if (activeSos != null) {
                                        extended.secondaryFixed
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainer
                                    }
                                )
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = if (activeSos != null) "LIVE" else "Active",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (activeSos != null) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }

            // 5. Bottom Quick-Action Feature Deck
            item(key = "quick_actions_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.quick_protective_actions),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.customize),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onNavigateToSettings)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .testTag("customize_quick_actions_button"),
                    )
                }
            }

            item(key = "quick_action_share_location") {
                QuickProtectiveActionCard(
                    icon = Icons.Filled.ShareLocation,
                    iconContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    iconTint = MaterialTheme.colorScheme.primary,
                    title = stringResource(R.string.share_live_location),
                    badgeText = "2h link",
                    badgeContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    badgeTextColor = MaterialTheme.colorScheme.primary,
                    subtitle = stringResource(R.string.share_live_location_desc),
                    testTag = "quick_action_share_location",
                    onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "Kavach Live Safety Link (2h): https://kavach.safety/track/live-kv8921 — Current area: $liveLocationLabel (GPS ±${gpsAccuracyMeters}m)",
                            )
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share Live Location"))
                        onLocationSharedToast("Live 2h location tracking link ready to dispatch")
                    },
                )
            }

            item(key = "quick_action_safe_walk") {
                QuickProtectiveActionCard(
                    icon = Icons.Filled.Timer,
                    iconContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    iconTint = MaterialTheme.colorScheme.primary,
                    title = stringResource(R.string.safe_walk_timer),
                    badgeText = "15 min ETA",
                    badgeContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    badgeTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    subtitle = stringResource(R.string.safe_walk_timer_desc),
                    testTag = "quick_action_safe_walk",
                    onClick = onNavigateToSafeWalk,
                )
            }

            item(key = "quick_action_fake_call") {
                val delayBadge = if (fakeCallCountdownSeconds != null) {
                    "${fakeCallCountdownSeconds}s left"
                } else if (preferences.fakeCallDelaySeconds > 0) {
                    "In ${preferences.fakeCallDelaySeconds}s"
                } else {
                    "Instant"
                }
                QuickProtectiveActionCard(
                    icon = Icons.Filled.PhoneInTalk,
                    iconContainerColor = MaterialTheme.colorScheme.errorContainer,
                    iconTint = MaterialTheme.colorScheme.error,
                    title = stringResource(R.string.discreet_fake_call),
                    badgeText = delayBadge,
                    badgeContainerColor = MaterialTheme.colorScheme.errorContainer,
                    badgeTextColor = MaterialTheme.colorScheme.onErrorContainer,
                    subtitle = stringResource(R.string.discreet_fake_call_desc),
                    testTag = "quick_action_fake_call",
                    onClick = onTriggerFakeCall,
                )
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun TelemetryStatusBar(gpsAccuracyMeters: Int) {
    val infiniteTransition = rememberInfiniteTransition(label = "gps_dot_pulse")
    val dotAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "dot_alpha",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.tertiary.copy(alpha = dotAlpha)),
            )
            Text(
                text = "GPS High Accuracy ±${gpsAccuracyMeters}m",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.tertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = "88%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Icon(
                    imageVector = Icons.Filled.BatteryChargingFull,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(16.dp),
                )
            }
            Box(
                modifier = Modifier
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.outlineVariant),
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.SignalCellularAlt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "4G LTE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun StackedGuardianInitials(contacts: List<TrustedContact>) {
    val extended = KavachThemeTokens.extended
    val first = contacts.getOrNull(0)?.initials()?.take(1) ?: "A"
    val second = contacts.getOrNull(1)?.initials()?.take(1) ?: "R"
    val extra = (contacts.size - 2).coerceAtLeast(2)

    Box(modifier = Modifier.width(68.dp).height(30.dp)) {
        InitialBubble(
            text = first,
            bg = MaterialTheme.colorScheme.surfaceContainerHigh,
            fg = MaterialTheme.colorScheme.primary,
            modifier = Modifier.offset(x = 0.dp),
        )
        InitialBubble(
            text = second,
            bg = MaterialTheme.colorScheme.surfaceContainerHighest,
            fg = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.offset(x = 18.dp),
        )
        InitialBubble(
            text = "+$extra",
            bg = extended.primaryFixedDim,
            fg = extended.onPrimaryFixed,
            modifier = Modifier.offset(x = 36.dp),
        )
    }
}

@Composable
private fun InitialBubble(
    text: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(bg)
            .border(2.dp, MaterialTheme.colorScheme.surfaceContainerLowest, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
        )
    }
}

@Composable
private fun SosHoldButton(
    onHoldCompleted: () -> Unit,
) {
    val extended = KavachThemeTokens.extended
    val sosDesc = stringResource(R.string.cd_sos_button)
    var isHolding by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isHolding) {
        if (isHolding) {
            val startMs = System.currentTimeMillis()
            val durationMs = 2000L
            while (isHolding) {
                val elapsed = System.currentTimeMillis() - startMs
                progress = (elapsed.toFloat() / durationMs).coerceIn(0f, 1f)
                if (elapsed >= durationMs) {
                    isHolding = false
                    progress = 0f
                    onHoldCompleted()
                    break
                }
                delay(16L)
            }
        } else {
            progress = 0f
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "sos_pulse")
    val outerPulseScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "outer_pulse_scale",
    )
    val outerPulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "outer_pulse_alpha",
    )

    val middleRingScale by animateFloatAsState(
        targetValue = if (isHolding) 1.2f else 1.0f,
        animationSpec = tween(220),
        label = "middle_ring_scale",
    )
    val coreScale by animateFloatAsState(
        targetValue = if (isHolding) 0.95f else 1.0f,
        animationSpec = tween(160),
        label = "core_scale",
    )

    Box(
        modifier = Modifier.size(252.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Outer pulsing crimson wave
        Box(
            modifier = Modifier
                .size(240.dp)
                .scale(outerPulseScale)
                .clip(CircleShape)
                .background(extended.secondaryFixed.copy(alpha = outerPulseAlpha)),
        )

        // Middle pulse ring
        Box(
            modifier = Modifier
                .size(218.dp)
                .scale(middleRingScale)
                .clip(CircleShape)
                .background(extended.secondaryFixedDim.copy(alpha = if (isHolding) 0.85f else 0.5f)),
        )

        // Interactive Hold Button Target
        Box(
            modifier = Modifier
                .size(192.dp)
                .scale(coreScale)
                .shadow(elevation = 14.dp, shape = CircleShape)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondary)
                .semantics { contentDescription = sosDesc }
                .testTag("sos_hold_button")
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        isHolding = true
                        waitForUpOrCancellation()
                        isHolding = false
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            // Radial Progress Ring
            Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                drawArc(
                    color = Color.White.copy(alpha = 0.22f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round),
                )
                if (progress > 0f) {
                    drawArc(
                        color = Color.White,
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(14.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Emergency,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier.size(34.dp),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isHolding) {
                        val remaining = (((1f - progress) * 2f).coerceAtLeast(0.1f))
                        String.format("HOLD %.1fs\nFOR SOS", remaining)
                    } else {
                        stringResource(R.string.hold_2s_for_sos)
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondary,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.alerts_circle_and_112),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.92f),
                )
            }
        }
    }
}

@Composable
private fun AlertModeSegmentedControl(
    selectedMode: AlertMode,
    onModeSelected: (AlertMode) -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 320.dp),
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            val isLoud = selectedMode == AlertMode.LOUD_SIREN
            val isDiscreet = selectedMode == AlertMode.DISCREET

            Surface(
                shape = CircleShape,
                color = if (isLoud) {
                    MaterialTheme.colorScheme.surfaceContainerLowest
                } else {
                    Color.Transparent
                },
                shadowElevation = if (isLoud) 2.dp else 0.dp,
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(CircleShape)
                    .clickable { onModeSelected(AlertMode.LOUD_SIREN) }
                    .testTag("mode_loud_siren_button"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Campaign,
                        contentDescription = null,
                        tint = if (isLoud) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.mode_loud_siren),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isLoud) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = if (isDiscreet) {
                    MaterialTheme.colorScheme.surfaceContainerLowest
                } else {
                    Color.Transparent
                },
                shadowElevation = if (isDiscreet) 2.dp else 0.dp,
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(CircleShape)
                    .clickable { onModeSelected(AlertMode.DISCREET) }
                    .testTag("mode_discreet_button"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = null,
                        tint = if (isDiscreet) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.mode_discreet),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isDiscreet) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickProtectiveActionCard(
    icon: ImageVector,
    iconContainerColor: Color,
    iconTint: Color,
    title: String,
    badgeText: String,
    badgeContainerColor: Color,
    badgeTextColor: Color,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(iconContainerColor),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(26.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(badgeContainerColor)
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeTextColor,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

private fun triggerHapticVibration(context: android.content.Context) {
    try {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(VibratorManager::class.java)
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(android.content.Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (vibrator != null && vibrator.hasVibrator()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(
                    VibrationEffect.createWaveform(longArrayOf(0, 180, 90, 220), -1)
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(250L)
            }
        }
    } catch (_: Exception) {
        // Ignore on devices without vibrator hardware
    }
}
