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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kyle.catandice.GameViewModel
import com.kyle.catandice.elapsedSinceFirstRoll
import com.kyle.catandice.formatDuration
import com.kyle.catandice.isRecordedClock
import kotlinx.coroutines.delay

private const val PAGE_ROLL = 0
private const val PAGE_TOTALS = 1
private const val PAGE_GAMES = 2

@Composable
fun CatanApp(viewModel: GameViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val nonce by viewModel.rollNonce.collectAsStateWithLifecycle()
    val archive by viewModel.archive.collectAsStateWithLifecycle()
    val speedSettings by viewModel.speed.collectAsStateWithLifecycle()
    var page by rememberSaveable { mutableIntStateOf(PAGE_ROLL) }
    var editingPlayers by rememberSaveable { mutableStateOf(false) }
    var endingGame by rememberSaveable { mutableStateOf(false) }
    var confirmUndo by rememberSaveable { mutableStateOf(false) }
    var openGameId by rememberSaveable { mutableLongStateOf(-1L) }
    val clockRunning = state.rolls.any { it.atMillis.isRecordedClock() }
    val speedClock = rememberSpeedClock(
        enabled = speedSettings.enabled,
        seconds = speedSettings.seconds,
        buildSeconds = speedSettings.buildSeconds,
        autoRoll = speedSettings.autoRoll,
        elevatorMusic = speedSettings.elevatorMusic,
        hold = page != PAGE_ROLL || editingPlayers || endingGame || confirmUndo,
        rollNonce = nonce,
        onAutoRoll = viewModel::roll,
    )
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(clockRunning, state.rolls.size) {
        if (!clockRunning) return@LaunchedEffect
        while (true) {
            now = System.currentTimeMillis()
            delay(1_000)
        }
    }

    BackHandler(
        enabled = editingPlayers || endingGame || openGameId >= 0L || page != PAGE_ROLL,
    ) {
        when {
            editingPlayers -> editingPlayers = false
            endingGame -> endingGame = false
            openGameId >= 0L -> openGameId = -1L
            else -> page = PAGE_ROLL
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .semantics { testTagsAsResourceId = true },
    ) {
        CatanBackdrop()
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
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
                        elapsed = if (clockRunning) elapsedSinceFirstRoll(state.rolls, now) else null,
                        onEndGame = { endingGame = true },
                    )
                    Spacer(Modifier.height(16.dp))
                    ModeSwitch(page = page, onSelect = { page = it })
                    Spacer(Modifier.height(8.dp))
                    Crossfade(
                        targetState = page,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        animationSpec = tween(220),
                        label = "mode",
                    ) { target ->
                        when (target) {
                            PAGE_TOTALS -> DistributionScreen(
                                state = state,
                                onUndo = { confirmUndo = true },
                                modifier = Modifier.fillMaxSize(),
                            )
                            PAGE_GAMES -> GamesScreen(
                                games = archive,
                                openGameId = openGameId,
                                onOpen = { openGameId = it },
                                onClose = { openGameId = -1L },
                                onDelete = { id ->
                                    viewModel.deleteGame(id)
                                    openGameId = -1L
                                },
                                resolvePhoto = viewModel::photoFile,
                                modifier = Modifier.fillMaxSize(),
                            )
                            else -> RollScreen(
                                state = state,
                                nonce = nonce,
                                onRoll = {
                                    when {
                                        speedSettings.enabled &&
                                            speedClock.phase == SpeedPhase.Turn &&
                                            speedClock.buildQueued -> speedClock.enterBuildPhase()
                                        speedSettings.enabled &&
                                            speedClock.phase == SpeedPhase.Build -> speedClock.skipBuild()
                                        else -> viewModel.roll()
                                    }
                                },
                                onUndo = { confirmUndo = true },
                                onEditPlayers = { editingPlayers = true },
                                speed = speedClock,
                                speedEnabled = speedSettings.enabled,
                                turnSeconds = speedSettings.seconds,
                                buildSeconds = speedSettings.buildSeconds,
                                autoRoll = speedSettings.autoRoll,
                                elevatorMusic = speedSettings.elevatorMusic,
                                onToggleSpeed = {
                                    viewModel.updateSpeed(speedSettings.copy(enabled = !speedSettings.enabled))
                                },
                                onChangeSeconds = { viewModel.updateSpeed(speedSettings.copy(seconds = it)) },
                                onChangeBuildSeconds = {
                                    viewModel.updateSpeed(speedSettings.copy(buildSeconds = it))
                                },
                                onToggleAutoRoll = {
                                    viewModel.updateSpeed(speedSettings.copy(autoRoll = !speedSettings.autoRoll))
                                },
                                onToggleElevatorMusic = {
                                    viewModel.updateSpeed(
                                        speedSettings.copy(elevatorMusic = !speedSettings.elevatorMusic),
                                    )
                                },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }
            }
        }
        if (editingPlayers) {
            PlayersSheet(
                state = state,
                onDismiss = { editingPlayers = false },
                onSave = { seats, nextId ->
                    viewModel.replaceSeats(seats, nextId)
                    editingPlayers = false
                },
            )
        }
        if (endingGame) {
            EndGameSheet(
                state = state,
                now = now,
                onDismiss = { endingGame = false },
                onSave = { winner, notes, photos ->
                    viewModel.finishGame(winner, notes, photos)
                    endingGame = false
                    page = PAGE_GAMES
                    openGameId = -1L
                },
                onDiscard = {
                    viewModel.discardGame()
                    endingGame = false
                    page = PAGE_ROLL
                },
            )
        }
        if (confirmUndo) {
            AlertDialog(
                onDismissRequest = { confirmUndo = false },
                shape = RoundedCornerShape(28.dp),
                containerColor = MaterialTheme.colorScheme.surface,
                title = {
                    Text("Undo the last roll?", color = MaterialTheme.colorScheme.onSurface)
                },
                text = {
                    Text(
                        "This takes back the last roll and returns the turn.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.undo()
                            confirmUndo = false
                        },
                        modifier = Modifier.testTag("confirm_undo"),
                    ) {
                        Text("Undo")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmUndo = false }) { Text("Cancel") }
                },
            )
        }
    }
}

@Composable
private fun Header(count: Int, elapsed: Long?, onEndGame: () -> Unit) {
    val rolls = when (count) {
        0 -> "No rolls yet"
        1 -> "1 roll"
        else -> "$count rolls"
    }
    val subtitle = if (elapsed == null) rolls else "$rolls  ·  ${formatDuration(elapsed)}"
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
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .testTag("roll_count"),
            )
        }
        TextButton(
            onClick = onEndGame,
            enabled = count > 0,
            modifier = Modifier.testTag("end_game"),
        ) {
            Text("End game")
        }
    }
}

@Composable
private fun ModeSwitch(page: Int, onSelect: (Int) -> Unit) {
    val labels = listOf("Roll" to "tab_roll", "Totals" to "tab_distribution", "Games" to "tab_games")
    val shape = RoundedCornerShape(16.dp)
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f))
            .padding(4.dp),
    ) {
        val pillWidth = maxWidth / labels.size
        val offset by animateDpAsState(
            targetValue = pillWidth * page.coerceIn(0, labels.lastIndex),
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
            labels.forEachIndexed { index, (label, tag) ->
                ModeLabel(
                    text = label,
                    selected = page == index,
                    tag = tag,
                    modifier = Modifier.weight(1f),
                    onClick = { onSelect(index) },
                )
            }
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
            maxLines = 1,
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
