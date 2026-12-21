package com.kyle.catandice.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyle.catandice.DieRoll
import com.kyle.catandice.GameState
import com.kyle.catandice.Seat
import com.kyle.catandice.currentSeat
import com.kyle.catandice.seatsInTurnOrder
import kotlin.random.Random
import kotlinx.coroutines.delay

@Composable
fun RollScreen(
    state: GameState,
    nonce: Int,
    onRoll: () -> Unit,
    onUndo: () -> Unit,
    onEditPlayers: () -> Unit,
    speed: SpeedClock,
    speedEnabled: Boolean,
    turnSeconds: Int,
    buildSeconds: Int,
    autoRoll: Boolean,
    elevatorMusic: Boolean,
    onToggleSpeed: () -> Unit,
    onChangeSeconds: (Int) -> Unit,
    onChangeBuildSeconds: (Int) -> Unit,
    onToggleAutoRoll: () -> Unit,
    onToggleElevatorMusic: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var display by remember { mutableStateOf(state.last) }
    var animating by remember { mutableStateOf(false) }
    var seenNonce by rememberSaveable { mutableIntStateOf(0) }
    var speedDrawerOpen by rememberSaveable { mutableStateOf(false) }
    val scale = remember { Animatable(1f) }
    val view = LocalView.current

    LaunchedEffect(speedEnabled) {
        if (!speedEnabled) speedDrawerOpen = false
    }

    LaunchedEffect(nonce, state.rolls) {
        val target = state.rolls.lastOrNull()
        if (nonce != 0 && nonce != seenNonce && target != null) {
            seenNonce = nonce
            animating = true
            try {
                scale.snapTo(0.94f)
                val flicker = Random(nonce * 9973)
                repeat(7) {
                    display = DieRoll(flicker.nextInt(6) + 1, flicker.nextInt(6) + 1)
                    delay(42)
                }
                display = target
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                scale.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 380f))
            } finally {
                animating = false
            }
        } else {
            display = target
            if (scale.value != 1f) scale.snapTo(1f)
        }
    }

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.975f else 1f,
        animationSpec = spring(stiffness = 700f),
        label = "press",
    )
    val drawnScale = scale.value * pressScale
    val robber = !animating && display?.total == 7
    val inBuildPhase = speedEnabled && speed.phase == SpeedPhase.Build

    Column(modifier.fillMaxSize()) {
        TurnBanner(state = state, onEditPlayers = onEditPlayers)
        Spacer(Modifier.height(8.dp))
        SpeedBar(
            clock = speed,
            enabled = speedEnabled,
            expanded = speedDrawerOpen,
            seconds = turnSeconds,
            buildSeconds = buildSeconds,
            autoRoll = autoRoll,
            elevatorMusic = elevatorMusic,
            onToggle = onToggleSpeed,
            onToggleDrawer = { speedDrawerOpen = !speedDrawerOpen },
            onChangeSeconds = onChangeSeconds,
            onChangeBuildSeconds = onChangeBuildSeconds,
            onToggleAutoRoll = onToggleAutoRoll,
            onToggleElevatorMusic = onToggleElevatorMusic,
        )
        Spacer(Modifier.height(6.dp))
        BoxWithConstraints(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    onClick = onRoll,
                )
                .semantics {
                    contentDescription = when {
                        inBuildPhase -> "Finish build phase and roll"
                        speedEnabled && speed.buildQueued -> "Start queued build phase"
                        else -> "Roll the dice"
                    }
                }
                .testTag("dice_area"),
        ) {
            val diceSize = minOf(136.dp, maxWidth * 0.40f, maxHeight * 0.44f).coerceAtLeast(84.dp)
            Column(
                Modifier
                    .align(Alignment.Center)
                    .padding(bottom = if (speedEnabled) 32.dp else 0.dp)
                    .graphicsLayer {
                        scaleX = drawnScale
                        scaleY = drawnScale
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    DiceFace(
                        value = display?.first,
                        tilt = restingTilt(display?.first, display?.second, 0),
                        highlight = robber,
                        size = diceSize,
                    )
                    DiceFace(
                        value = display?.second,
                        tilt = restingTilt(display?.first, display?.second, 1),
                        highlight = robber,
                        size = diceSize,
                    )
                }
                Spacer(Modifier.height(16.dp))
                TotalReadout(
                    display = display,
                    animating = animating,
                    robber = robber,
                    inBuildPhase = inBuildPhase,
                )
            }

            if (speedEnabled) {
                BuildBetweenButton(
                    phase = speed.phase,
                    queued = speed.buildQueued,
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        if (speed.phase == SpeedPhase.Build) {
                            speed.skipBuild()
                        } else {
                            speed.toggleBuildQueue()
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(bottom = 8.dp),
                )
            }
        }

        if (state.count > 0) {
            RecentStrip(state = state, onUndo = onUndo)
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun BuildBetweenButton(
    phase: SpeedPhase,
    queued: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val active = phase == SpeedPhase.Build
    val bg by animateColorAsState(
        targetValue = when {
            active -> MaterialTheme.colorScheme.primary
            queued -> MaterialTheme.colorScheme.secondary
            else -> MaterialTheme.colorScheme.surface
        },
        animationSpec = tween(180),
        label = "build_bg",
    )
    val fg by animateColorAsState(
        targetValue = when {
            active -> MaterialTheme.colorScheme.onPrimary
            queued -> MaterialTheme.colorScheme.onSecondary
            else -> MaterialTheme.colorScheme.onSurface
        },
        animationSpec = tween(180),
        label = "build_fg",
    )
    val border = if (!active && !queued) {
        BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f))
    } else {
        null
    }
    val label = when {
        active -> "Done building"
        queued -> "Build queued ✓"
        else -> "Build next"
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = bg,
        contentColor = fg,
        border = border,
        shadowElevation = if (active || queued) 4.dp else 2.dp,
        modifier = modifier
            .height(48.dp)
            .testTag("build_between")
            .semantics {
                contentDescription = when {
                    active -> "Done building, roll next turn"
                    queued -> "Build between turns queued, tap to cancel"
                    else -> "Call for build between turns"
                }
            },
    ) {
        Row(
            Modifier.padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            active -> MaterialTheme.colorScheme.onPrimary
                            queued -> MaterialTheme.colorScheme.onSecondary
                            else -> MaterialTheme.colorScheme.secondary
                        },
                    ),
            )
            Text(
                text = label,
                fontFamily = JakartaFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun TotalReadout(
    display: DieRoll?,
    animating: Boolean,
    robber: Boolean,
    inBuildPhase: Boolean,
) {
    if (display == null) {
        Text(
            if (inBuildPhase) "Build phase · Tap to roll" else "Tap to roll",
            style = MaterialTheme.typography.titleMedium,
            color = if (inBuildPhase) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
        return
    }
    val numberColor = if (robber) {
        MaterialTheme.colorScheme.tertiary
    } else {
        MaterialTheme.colorScheme.onBackground
    }
    val spoken = when {
        animating -> "Rolling"
        robber -> "Total 7, robber"
        else -> "Total ${display.total}"
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = display.total.toString(),
            style = MaterialTheme.typography.displayLarge,
            color = numberColor,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .testTag("total")
                .semantics { contentDescription = spoken },
        )
        val capsuleColor = when {
            inBuildPhase -> MaterialTheme.colorScheme.onSecondaryContainer
            robber -> MaterialTheme.colorScheme.tertiary
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        }
        val capsuleBg = when {
            inBuildPhase -> MaterialTheme.colorScheme.secondaryContainer
            robber -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f)
            else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
        }
        Text(
            text = when {
                inBuildPhase -> "Build phase · Tap dice to roll"
                robber -> "Robber"
                else -> "${display.first}  +  ${display.second}"
            },
            color = capsuleColor,
            fontFamily = JakartaFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            letterSpacing = if (robber) 0.8.sp else 0.3.sp,
            modifier = Modifier
                .padding(top = 2.dp)
                .background(capsuleBg, RoundedCornerShape(50))
                .padding(horizontal = 12.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun RecentStrip(state: GameState, onUndo: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "Recent",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.weight(1f))
        TextButton(
            onClick = onUndo,
            modifier = Modifier.testTag("undo"),
        ) {
            Text("Undo")
        }
    }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(state.rolls.takeLast(14).asReversed()) { roll ->
            TotalChip(roll.total)
        }
    }
}

@Composable
private fun TurnBanner(state: GameState, onEditPlayers: () -> Unit) {
    val seat = state.currentSeat()
    if (seat == null) {
        TextButton(
            onClick = onEditPlayers,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("edit_players"),
        ) {
            Text("Set player order")
        }
        return
    }
    val order = state.seatsInTurnOrder()
    val rowState = rememberLazyListState()
    LaunchedEffect(seat.id) { rowState.scrollToItem(0) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        LazyRow(
            state = rowState,
            modifier = Modifier
                .weight(1f)
                .fadeIntoEdit(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(end = 8.dp),
        ) {
            items(order, key = { it.id }) { person ->
                val selected = person.id == seat.id
                SeatChip(
                    seat = person,
                    selected = selected,
                    modifier = if (selected) {
                        Modifier
                            .testTag("turn_label")
                            .semantics {
                                contentDescription = "${person.name}'s turn"
                            }
                    } else {
                        Modifier
                    },
                )
            }
        }
        TextButton(
            onClick = onEditPlayers,
            modifier = Modifier.testTag("edit_players"),
        ) {
            Text("Edit")
        }
    }
}

@Composable
private fun SpeedBar(
    clock: SpeedClock,
    enabled: Boolean,
    expanded: Boolean,
    seconds: Int,
    buildSeconds: Int,
    autoRoll: Boolean,
    elevatorMusic: Boolean,
    onToggle: () -> Unit,
    onToggleDrawer: () -> Unit,
    onChangeSeconds: (Int) -> Unit,
    onChangeBuildSeconds: (Int) -> Unit,
    onToggleAutoRoll: () -> Unit,
    onToggleElevatorMusic: () -> Unit,
) {
    if (!enabled) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                onClick = onToggle,
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .height(36.dp)
                    .testTag("speed_toggle"),
            ) {
                Row(
                    Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        "Speed timer",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        "Off",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
        return
    }

    val isBuild = clock.phase == SpeedPhase.Build
    val urgent = !clock.paused && clock.remainingMs <= 5_000L
    val fraction by animateFloatAsState(
        targetValue = (clock.remainingMs.toFloat() / clock.totalMs.toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(120),
        label = "speed_progress",
    )
    val barBg by animateColorAsState(
        targetValue = if (isBuild) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = tween(220),
        label = "speed_bar_bg",
    )
    val progressColor by animateColorAsState(
        targetValue = when {
            clock.paused -> MaterialTheme.colorScheme.outline
            urgent -> MaterialTheme.colorScheme.tertiary
            isBuild -> MaterialTheme.colorScheme.secondary
            else -> MaterialTheme.colorScheme.primary
        },
        animationSpec = tween(180),
        label = "speed_progress_color",
    )

    Column(Modifier.fillMaxWidth()) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = barBg,
            shadowElevation = 2.dp,
            border = BorderStroke(
                1.dp,
                if (isBuild) MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.outlineVariant,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.fillMaxWidth()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .padding(start = 14.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Left phase / status badge
                    val badgeBg = when {
                        isBuild -> MaterialTheme.colorScheme.secondary
                        clock.buildQueued -> MaterialTheme.colorScheme.secondaryContainer
                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                    }
                    val badgeFg = when {
                        isBuild -> MaterialTheme.colorScheme.onSecondary
                        clock.buildQueued -> MaterialTheme.colorScheme.onSecondaryContainer
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    val badgeText = when {
                        isBuild -> if (elevatorMusic && !clock.paused) "Build ♪" else "Build"
                        clock.buildQueued -> "Build next"
                        else -> "Speed"
                    }
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(badgeBg)
                            .clickable(onClick = onToggleDrawer)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelMedium,
                            color = badgeFg,
                            maxLines = 1,
                        )
                    }

                    // Center glanceable countdown
                    Text(
                        text = formatSpeedClock(clock.remainingMs),
                        fontFamily = FrauncesFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 30.sp,
                        color = when {
                            clock.paused -> MaterialTheme.colorScheme.onSurfaceVariant
                            urgent -> MaterialTheme.colorScheme.tertiary
                            isBuild -> MaterialTheme.colorScheme.onSecondaryContainer
                            else -> MaterialTheme.colorScheme.onBackground
                        },
                        modifier = Modifier
                            .weight(1f)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onToggleDrawer,
                            )
                            .testTag("speed_clock"),
                        textAlign = TextAlign.Center,
                    )

                    // Right controls: Pause + inline settings chevron
                    Surface(
                        onClick = clock.togglePause,
                        shape = RoundedCornerShape(50),
                        color = if (clock.paused) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        },
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("speed_pause"),
                    ) {
                        Box(
                            Modifier.padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (clock.paused) "Resume" else "Pause",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (clock.paused) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        }
                    }

                    Spacer(Modifier.width(6.dp))

                    SettingsDrawerButton(
                        expanded = expanded,
                        onClick = onToggleDrawer,
                        modifier = Modifier.testTag("speed_settings"),
                    )
                }

                // Bottom progress bar
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(3.5.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(fraction)
                            .fillMaxHeight()
                            .background(progressColor),
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(200)) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(180)) + fadeOut(tween(140)),
        ) {
            SpeedSettingsDrawer(
                seconds = seconds,
                buildSeconds = buildSeconds,
                autoRoll = autoRoll,
                elevatorMusic = elevatorMusic,
                onChangeSeconds = onChangeSeconds,
                onChangeBuildSeconds = onChangeBuildSeconds,
                onToggleAutoRoll = onToggleAutoRoll,
                onToggleElevatorMusic = onToggleElevatorMusic,
                onTurnOff = onToggle,
            )
        }
    }
}

@Composable
private fun SettingsDrawerButton(
    expanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(200),
        label = "chevron_rot",
    )
    val strokeColor = if (expanded) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Box(
        modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(
                if (expanded) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                else Color.Transparent,
            )
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = if (expanded) "Hide speed settings" else "Show speed settings"
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            Modifier
                .size(14.dp)
                .graphicsLayer { rotationZ = rotation },
        ) {
            val w = size.width
            val h = size.height
            val stroke = 2.dp.toPx()
            drawLine(
                color = strokeColor,
                start = Offset(w * 0.15f, h * 0.35f),
                end = Offset(w * 0.5f, h * 0.70f),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = strokeColor,
                start = Offset(w * 0.5f, h * 0.70f),
                end = Offset(w * 0.85f, h * 0.35f),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
private fun SpeedSettingsDrawer(
    seconds: Int,
    buildSeconds: Int,
    autoRoll: Boolean,
    elevatorMusic: Boolean,
    onChangeSeconds: (Int) -> Unit,
    onChangeBuildSeconds: (Int) -> Unit,
    onToggleAutoRoll: () -> Unit,
    onToggleElevatorMusic: () -> Unit,
    onTurnOff: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            DurationStepperRow(
                label = "Turn length",
                valueText = "${seconds}s",
                canDecrease = seconds > 10,
                canIncrease = seconds < 120,
                onDecrease = { onChangeSeconds(seconds - 5) },
                onIncrease = { onChangeSeconds(seconds + 5) },
            )
            DurationStepperRow(
                label = "Build between",
                valueText = "${buildSeconds}s",
                canDecrease = buildSeconds > 5,
                canIncrease = buildSeconds < 60,
                onDecrease = { onChangeBuildSeconds(buildSeconds - 5) },
                onIncrease = { onChangeBuildSeconds(buildSeconds + 5) },
            )
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ToggleChip(
                    label = if (autoRoll) "Auto-roll ✓" else "Auto-roll",
                    selected = autoRoll,
                    onClick = onToggleAutoRoll,
                    modifier = Modifier.testTag("speed_auto"),
                )
                ToggleChip(
                    label = if (elevatorMusic) "Music ♪" else "Music off",
                    selected = elevatorMusic,
                    onClick = onToggleElevatorMusic,
                    modifier = Modifier.testTag("speed_music"),
                )
                Spacer(Modifier.weight(1f))
                TextButton(
                    onClick = onTurnOff,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("speed_toggle"),
                ) {
                    Text(
                        "Turn off",
                        color = MaterialTheme.colorScheme.tertiary,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun DurationStepperRow(
    label: String,
    valueText: String,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        StepperChip(text = "−5s", enabled = canDecrease, onClick = onDecrease)
        Text(
            text = valueText,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(54.dp),
        )
        StepperChip(text = "+5s", enabled = canIncrease, onClick = onIncrease)
    }
}

@Composable
private fun StepperChip(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (enabled) 0.8f else 0.35f),
        modifier = Modifier.height(34.dp),
    ) {
        Box(
            Modifier.padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                },
            )
        }
    }
}

@Composable
private fun ToggleChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        Color.Transparent
    }
    val fg = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = bg,
        contentColor = fg,
        border = border,
        modifier = modifier.height(34.dp),
    ) {
        Box(
            Modifier.padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
            )
        }
    }
}

private fun formatSpeedClock(ms: Long): String {
    val total = ((ms + 999) / 1000).coerceAtLeast(0)
    return "%d:%02d".format(total / 60, total % 60)
}

private fun Modifier.fadeIntoEdit(): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val fade = 36.dp.toPx()
            if (size.width <= fade) return@drawWithContent
            drawRect(
                brush = Brush.horizontalGradient(
                    colorStops = arrayOf(
                        0f to Color.Black,
                        ((size.width - fade) / size.width).coerceIn(0f, 1f) to Color.Black,
                        1f to Color.Transparent,
                    ),
                ),
                blendMode = BlendMode.DstIn,
            )
        }

@Composable
private fun SeatChip(seat: Seat, selected: Boolean, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(50)
    val bg = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val fg = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    Box(
        modifier
            .height(52.dp)
            .shadow(if (selected) 0.dp else 1.dp, shape)
            .background(bg, shape)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            seat.name,
            color = fg,
            fontFamily = JakartaFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 18.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun TotalChip(total: Int) {
    val robber = total == 7
    val shape = RoundedCornerShape(12.dp)
    val bg = if (robber) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surface
    val fg = if (robber) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSurface
    Box(
        Modifier
            .size(width = 44.dp, height = 36.dp)
            .shadow(1.dp, shape)
            .background(bg, shape)
            .semantics {
                contentDescription = if (robber) "Recent total 7, robber" else "Recent total $total"
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = total.toString(),
            color = fg,
            style = MaterialTheme.typography.titleMedium,
        )
    }
}
