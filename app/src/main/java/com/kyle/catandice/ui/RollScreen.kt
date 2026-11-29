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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.shadow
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
import com.kyle.catandice.nextSeat
import kotlin.random.Random
import kotlinx.coroutines.delay

@Composable
fun RollScreen(
    state: GameState,
    nonce: Int,
    onRoll: () -> Unit,
    onUndo: () -> Unit,
    onEditPlayers: () -> Unit,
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
            val diceSize = minOf(120.dp, maxWidth * 0.38f, maxHeight * 0.38f).coerceAtLeast(84.dp)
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
            Spacer(Modifier.height(14.dp))
        }
        Button(
            onClick = onRoll,
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .testTag("roll_button"),
            shape = RoundedCornerShape(22.dp),
            contentPadding = PaddingValues(horizontal = 24.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = 2.dp,
                pressedElevation = 0.dp,
            ),
        ) {
            Text("Roll", style = MaterialTheme.typography.titleLarge)
        }
        Spacer(Modifier.height(6.dp))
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
    val following = state.nextSeat()
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = if (state.turnClaimed) "This turn" else "Up next",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = seat.name,
            fontFamily = FrauncesFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 32.sp,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            modifier = Modifier
                .testTag("turn_label")
                .semantics {
                    contentDescription = if (state.turnClaimed) {
                        "${seat.name}'s turn"
                    } else {
                        "${seat.name} to roll"
                    }
                },
        )
        if (following != null) {
            Text(
                "Next · ${following.name}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(state.seats, key = { it.id }) { person ->
                    SeatChip(person, selected = person.id == seat.id)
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
}

@Composable
private fun SeatChip(seat: Seat, selected: Boolean) {
    val shape = RoundedCornerShape(50)
    val bg = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val fg = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    Box(
        Modifier
            .height(32.dp)
            .shadow(if (selected) 0.dp else 1.dp, shape)
            .background(bg, shape)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(seat.name, color = fg, style = MaterialTheme.typography.labelLarge, maxLines = 1)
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
