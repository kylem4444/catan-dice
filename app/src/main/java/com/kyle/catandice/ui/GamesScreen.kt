package com.kyle.catandice.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyle.catandice.LeaderboardRow
import com.kyle.catandice.SavedGame
import java.io.File
import com.kyle.catandice.formatDuration
import com.kyle.catandice.formatWinRate
import com.kyle.catandice.leaderboard
import com.kyle.catandice.rollDistribution
import java.text.DateFormat
import java.util.Date

private const val SECTION_HISTORY = 0
private const val SECTION_BOARD = 1

@Composable
fun GamesScreen(
    games: List<SavedGame>,
    openGameId: Long,
    onOpen: (Long) -> Unit,
    onClose: () -> Unit,
    onDelete: (Long) -> Unit,
    resolvePhoto: (String) -> File,
    modifier: Modifier = Modifier,
) {
    val open = games.firstOrNull { it.id == openGameId }
    if (open != null) {
        SavedGameDetail(
            game = open,
            onClose = onClose,
            onDelete = { onDelete(open.id) },
            resolvePhoto = resolvePhoto,
            modifier = modifier,
        )
        return
    }
    var section by rememberSaveable { mutableIntStateOf(SECTION_HISTORY) }
    Column(modifier.fillMaxSize()) {
        SectionSwitch(section = section, onSelect = { section = it })
        Spacer(Modifier.height(16.dp))
        when (section) {
            SECTION_BOARD -> LeaderboardPage(games, Modifier.weight(1f).fillMaxWidth())
            else -> HistoryPage(games, onOpen, Modifier.weight(1f).fillMaxWidth())
        }
    }
}

@Composable
private fun SectionSwitch(section: Int, onSelect: (Int) -> Unit) {
    val labels = listOf("History" to "tab_history", "Leaderboard" to "tab_leaderboard")
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f))
            .padding(4.dp),
    ) {
        val pill = maxWidth / labels.size
        val offset by animateDpAsState(
            targetValue = pill * section.coerceIn(0, labels.lastIndex),
            animationSpec = tween(220),
            label = "games-section",
        )
        Box(
            Modifier
                .offset(x = offset)
                .width(pill)
                .fillMaxHeight()
                .shadow(2.dp, RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp)),
        )
        Row(Modifier.fillMaxSize()) {
            labels.forEachIndexed { index, (label, tag) ->
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelect(index) }
                        .testTag(tag)
                        .semantics { selected = section == index },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (section == index) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryPage(
    games: List<SavedGame>,
    onOpen: (Long) -> Unit,
    modifier: Modifier,
) {
    if (games.isEmpty()) {
        EmptyCopy(
            title = "No games yet",
            body = "End a game and it is kept here. Open it any time to see the rolls, the chart, the time, the notes, and the winner.",
            modifier = modifier,
        )
        return
    }
    Column(
        modifier
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp),
    ) {
        Text(
            if (games.size == 1) "1 saved game" else "${games.size} saved games",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        games.forEach { game ->
            GameCard(game = game, onClick = { onOpen(game.id) })
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun LeaderboardPage(games: List<SavedGame>, modifier: Modifier) {
    val board = leaderboard(games)
    if (board.isEmpty()) {
        EmptyCopy(
            title = "No wins yet",
            body = "Save a game and choose a winner. Wins and games played collect here.",
            modifier = modifier,
        )
        return
    }
    Column(
        modifier
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 6.dp),
        ) {
            Spacer(Modifier.weight(1f))
            BoardHeading("Wins")
            BoardHeading("Games")
            BoardHeading("Rate")
        }
        board.forEach { row ->
            LeaderRow(row)
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun BoardHeading(label: String) {
    Text(
        label,
        modifier = Modifier.width(56.dp),
        textAlign = TextAlign.End,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun EmptyCopy(title: String, body: String, modifier: Modifier) {
    Column(modifier.padding(top = 36.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            body,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun BoardValue(value: String, emphasize: Boolean = false) {
    Text(
        value,
        modifier = Modifier.width(56.dp),
        textAlign = TextAlign.End,
        fontFamily = if (emphasize) FrauncesFamily else JakartaFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = if (emphasize) 18.sp else 16.sp,
        color = if (emphasize) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
    )
}

@Composable
private fun LeaderRow(row: LeaderboardRow) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            row.name,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        BoardValue(row.wins.toString())
        BoardValue(row.games.toString())
        BoardValue(formatWinRate(row.wins, row.games), emphasize = true)
    }
}

@Composable
private fun GameCard(game: SavedGame, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .testTag("game_${game.id}")
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                formatWhen(game.endedAtMillis),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text(
                "Stats",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            game.winnerName?.let { "Winner · $it" } ?: "No winner",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            "${formatDuration(game.durationMillis)} · ${rollCount(game.rolls.size)}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (game.notes.isNotBlank()) {
            Text(
                game.notes,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

@Composable
private fun SavedGameDetail(
    game: SavedGame,
    onClose: () -> Unit,
    onDelete: () -> Unit,
    resolvePhoto: (String) -> File,
    modifier: Modifier,
) {
    var confirmDelete by remember { mutableStateOf(false) }
    var zoomPath by remember { mutableStateOf<String?>(null) }
    val ink = MaterialTheme.colorScheme.onSurface
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        TextButton(onClick = onClose, modifier = Modifier.testTag("close_game")) {
            Text("History")
        }
        Text(
            formatWhen(game.endedAtMillis),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            game.winnerName ?: "No winner",
            fontFamily = FrauncesFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 36.sp,
            color = ink,
        )
        Text(
            "${formatDuration(game.durationMillis)} · ${rollCount(game.rolls.size)}",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            "First roll to the last roll.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (game.playerNames.isNotEmpty()) {
            Text(
                game.playerNames.joinToString("  ·  "),
                style = MaterialTheme.typography.bodyMedium,
                color = ink,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        if (game.photoPaths.isNotEmpty()) {
            Text(
                "Pictures",
                style = MaterialTheme.typography.titleMedium,
                color = ink,
                modifier = Modifier.padding(top = 16.dp),
            )
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                game.photoPaths.forEach { path ->
                    PhotoThumb(
                        source = resolvePhoto(path),
                        contentDescription = "Picture from this game",
                        modifier = Modifier
                            .size(140.dp)
                            .clickable { zoomPath = path },
                    )
                }
            }
        }
        if (game.notes.isNotBlank()) {
            Text(
                "Notes",
                style = MaterialTheme.typography.titleMedium,
                color = ink,
                modifier = Modifier.padding(top = 16.dp),
            )
            Text(game.notes, style = MaterialTheme.typography.bodyLarge, color = ink)
        }
        Spacer(Modifier.height(22.dp))
        Text("Distribution", style = MaterialTheme.typography.titleMedium, color = ink)
        Spacer(Modifier.height(6.dp))
        if (game.rolls.isEmpty()) {
            Text(
                "No rolls were saved with this game.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Text(
                "Filled bars are this game. Pale bars are fair dice: rolls × that total’s share of 36.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            DistributionChart(rollDistribution(game.rolls))
            Spacer(Modifier.height(28.dp))
            Text("Every roll", style = MaterialTheme.typography.titleMedium, color = ink)
            Spacer(Modifier.height(4.dp))
            game.rolls.forEachIndexed { index, roll ->
                SavedRollRow(
                    number = index + 1,
                    player = game.nameFor(roll.playerId),
                    first = roll.first,
                    second = roll.second,
                    total = roll.total,
                )
                if (index < game.rolls.lastIndex) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    )
                }
            }
        }
        Spacer(Modifier.height(28.dp))
        TextButton(
            onClick = { confirmDelete = true },
            modifier = Modifier.testTag("delete_game"),
        ) {
            Text("Delete game", color = MaterialTheme.colorScheme.tertiary)
        }
        Spacer(Modifier.height(24.dp))
    }
    zoomPath?.let { path ->
        Dialog(
            onDismissRequest = { zoomPath = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            PhotoViewer(source = resolvePhoto(path), onClose = { zoomPath = null })
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Delete this game?", color = ink) },
            text = {
                Text(
                    "This removes it from history and from the leaderboard.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("confirm_delete"),
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.tertiary)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun SavedRollRow(
    number: Int,
    player: String?,
    first: Int,
    second: Int,
    total: Int,
) {
    val robber = total == 7
    Row(
        Modifier
            .fillMaxWidth()
            .height(46.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            number.toString(),
            modifier = Modifier.width(32.dp),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (player != null) {
            Text(
                player,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 110.dp),
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            "$first  +  $second",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (robber) {
            Text(
                "Robber",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.padding(end = 8.dp),
            )
        }
        Text(
            total.toString(),
            fontFamily = FrauncesFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 22.sp,
            color = if (robber) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface,
        )
    }
}

private fun rollCount(count: Int): String = if (count == 1) "1 roll" else "$count rolls"

private fun formatWhen(millis: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(millis))
