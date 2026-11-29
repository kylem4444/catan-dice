package com.kyle.catandice.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kyle.catandice.GameViewModel

private enum class Screen { Roll, Distribution }

@Composable
fun CatanApp(viewModel: GameViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val nonce by viewModel.rollNonce.collectAsStateWithLifecycle()
    var showDistribution by rememberSaveable { mutableStateOf(false) }
    var confirmNewGame by rememberSaveable { mutableStateOf(false) }
    val screen = if (showDistribution) Screen.Distribution else Screen.Roll

    BackHandler(enabled = showDistribution) {
        showDistribution = false
    }

    Box(
        Modifier
            .fillMaxSize()
            .semantics { testTagsAsResourceId = true },
    ) {
        CatanBackdrop()
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                Column(
                    Modifier
                        .align(Alignment.TopCenter)
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .fillMaxHeight()
                        .padding(horizontal = 24.dp),
                ) {
                    Spacer(Modifier.height(8.dp))
                    Header(
                        count = state.count,
                        onNewGame = { confirmNewGame = true },
                    )
                    Spacer(Modifier.height(16.dp))
                    ModeSwitch(
                        screen = screen,
                        onSelect = { showDistribution = it == Screen.Distribution },
                    )
                    Spacer(Modifier.height(8.dp))
                    Crossfade(
                        targetState = screen,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        animationSpec = tween(220),
                        label = "mode",
                    ) { target ->
                        when (target) {
                            Screen.Roll -> RollScreen(
                                state = state,
                                nonce = nonce,
                                onRoll = viewModel::roll,
                                onUndo = viewModel::undo,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Screen.Distribution -> DistributionScreen(
                                state = state,
                                onUndo = viewModel::undo,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }
            }
        }
    }

    if (confirmNewGame) {
        AlertDialog(
            onDismissRequest = { confirmNewGame = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text("Start a new game?", style = MaterialTheme.typography.headlineMedium)
            },
            text = {
                Text(
                    "This clears every roll from the current game. The count starts over at zero.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.newGame()
                        confirmNewGame = false
                        showDistribution = false
                    },
                    modifier = Modifier.testTag("confirm_new_game"),
                ) {
                    Text("New game", color = MaterialTheme.colorScheme.tertiary)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmNewGame = false },
                    modifier = Modifier.testTag("cancel_new_game"),
                ) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun Header(count: Int, onNewGame: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                "Catan Dice",
                fontFamily = FrauncesFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 30.sp,
                letterSpacing = (-0.4).sp,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = when (count) {
                    0 -> "No rolls yet"
                    1 -> "1 roll"
                    else -> "$count rolls"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .testTag("roll_count"),
            )
        }
        TextButton(
            onClick = onNewGame,
            enabled = count > 0,
            modifier = Modifier.testTag("new_game"),
        ) {
            Text("New game")
        }
    }
}

@Composable
private fun ModeSwitch(screen: Screen, onSelect: (Screen) -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f))
            .padding(4.dp),
    ) {
        val pillWidth = maxWidth / 2
        val offset by animateDpAsState(
            targetValue = if (screen == Screen.Roll) 0.dp else pillWidth,
            animationSpec = tween(220),
            label = "pill",
        )
        Box(
            Modifier
                .offset(x = offset)
                .width(pillWidth)
                .fillMaxHeight()
                .shadow(2.dp, RoundedCornerShape(13.dp))
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(13.dp)),
        )
        Row(Modifier.fillMaxSize()) {
            ModeLabel(
                text = "Roll",
                selected = screen == Screen.Roll,
                tag = "tab_roll",
                modifier = Modifier.weight(1f),
                onClick = { onSelect(Screen.Roll) },
            )
            ModeLabel(
                text = "Distribution",
                selected = screen == Screen.Distribution,
                tag = "tab_distribution",
                modifier = Modifier.weight(1f),
                onClick = { onSelect(Screen.Distribution) },
            )
        }
    }
}

@Composable
private fun ModeLabel(
    text: String,
    selected: Boolean,
    tag: String,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(13.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
            .semantics { this.selected = selected },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.titleMedium,
            color = if (selected) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

@Composable
private fun CatanBackdrop() {
    val scheme = MaterialTheme.colorScheme
    val dark = isSystemInDarkTheme()
    Canvas(Modifier.fillMaxSize()) {
        drawRect(scheme.background)
        drawCircle(
            color = scheme.primary.copy(alpha = if (dark) 0.18f else 0.10f),
            radius = size.width * 0.85f,
            center = Offset(size.width * 1.05f, size.height * -0.02f),
        )
        drawCircle(
            color = scheme.secondary.copy(alpha = if (dark) 0.12f else 0.18f),
            radius = size.width * 0.9f,
            center = Offset(size.width * -0.15f, size.height * 1.04f),
        )
    }
}
