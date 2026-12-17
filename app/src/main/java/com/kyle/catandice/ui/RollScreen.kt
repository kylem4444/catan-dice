package com.kyle.catandice.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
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
    autoRoll: Boolean,
    onToggleSpeed: () -> Unit,
    onChangeSeconds: (Int) -> Unit,
    onToggleAutoRoll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var display by remember { mutableStateOf(state.last) }
    var animating by remember { mutableStateOf(false) }
    var seenNonce by rememberSaveable { mutableIntStateOf(0) }
    val scale = remember { Animatable(1f) }
    val view = LocalView.current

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

    Column(modifier.fillMaxSize()) {
        TurnBanner(state = state, onEditPlayers = onEditPlayers)
        Spacer(Modifier.height(8.dp))
        SpeedBar(
            clock = speed,
            enabled = speedEnabled,
            seconds = turnSeconds,
            autoRoll = autoRoll,
            onToggle = onToggleSpeed,
            onChangeSeconds = onChangeSeconds,
            onToggleAutoRoll = onToggleAutoRoll,
        )
        Spacer(Modifier.height(8.dp))
        BoxWithConstraints(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    onClick = onRoll,
                )
                .semantics { contentDescription = "Roll the dice" }
                .testTag("dice_area"),
        ) {
            val diceSize = minOf(136.dp, maxWidth * 0.40f, maxHeight * 0.46f).coerceAtLeast(88.dp)
            Column(
                Modifier
                    .align(Alignment.Center)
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
                Spacer(Modifier.height(18.dp))
                TotalReadout(display = display, animating = animating, robber = robber)
            }
        }

        if (state.count > 0) {
            RecentStrip(state = state, onUndo = onUndo)
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun TotalReadout(display: DieRoll?, animating: Boolean, robber: Boolean) {
    if (display == null) {
        Text(
            "Tap to roll",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
        val capsuleColor = if (robber) {
            MaterialTheme.colorScheme.tertiary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
        val capsuleBg = if (robber) {
            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f)
        } else {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
        }
        Text(
            text = if (robber) "Robber" else "${display.first}  +  ${display.second}",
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
    seconds: Int,
    autoRoll: Boolean,
    onToggle: () -> Unit,
    onChangeSeconds: (Int) -> Unit,
    onToggleAutoRoll: () -> Unit,
) {
    val urgent = enabled && !clock.paused && clock.remainingMs <= 5_000L
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onToggle, modifier = Modifier.testTag("speed_toggle")) {
                Text(if (enabled) "Speed on" else "Speed")
            }
            if (enabled) {
                Text(
                    text = formatSpeedClock(clock.remainingMs),
                    fontFamily = FrauncesFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 36.sp,
                    color = when {
                        clock.paused -> MaterialTheme.colorScheme.onSurfaceVariant
                        urgent -> MaterialTheme.colorScheme.tertiary
                        else -> MaterialTheme.colorScheme.onBackground
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("speed_clock"),
                    textAlign = TextAlign.Center,
                )
                TextButton(onClick = clock.togglePause, modifier = Modifier.testTag("speed_pause")) {
                    Text(if (clock.paused) "Resume" else "Pause")
                }
            }
        }
        if (enabled) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { onChangeSeconds(seconds - 5) }) { Text("−5s") }
                Text(
                    "${seconds}s each turn",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                )
                TextButton(onClick = { onChangeSeconds(seconds + 5) }) { Text("+5s") }
                TextButton(onClick = onToggleAutoRoll, modifier = Modifier.testTag("speed_auto")) {
                    Text(if (autoRoll) "Auto-roll" else "No auto")
                }
            }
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
