package com.kyle.catandice.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyle.catandice.LeaderboardRow
import com.kyle.catandice.SavedGame
import com.kyle.catandice.formatDuration
import com.kyle.catandice.leaderboard
import com.kyle.catandice.rollDistribution
import java.text.DateFormat
import java.util.Date

@Composable
fun GamesScreen(
    games: List<SavedGame>,
    openGameId: Long,
    onOpen: (Long) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val open = games.firstOrNull { it.id == openGameId }
    if (open != null) {
        SavedGameDetail(game = open, onClose = onClose, modifier = modifier)
        return
    }
    if (games.isEmpty()) {
        Column(
            modifier
                .fillMaxSize()
                .padding(top = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("No saved games", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(8.dp))
            Text(
                "End a game to keep its rolls, the time from the first roll to the last, notes, and the winner.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }
    val board = leaderboard(games)
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp),
    ) {
        Text("Leaderboard", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        board.forEach { row ->
            LeaderRow(row)
            Spacer(Modifier.height(8.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text("Past games", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        games.forEach { game ->
            GameCard(game = game, onClick = { onOpen(game.id) })
            Spacer(Modifier.height(10.dp))
        }
    }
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
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            if (row.wins == 1) "1 win" else "${row.wins} wins",
            fontFamily = FrauncesFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 18.sp,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            if (row.games == 1) "1 game" else "${row.games} games",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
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
        Text(
            formatWhen(game.endedAtMillis),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            game.winnerName?.let { "Winner · $it" } ?: "No winner",
            style = MaterialTheme.typography.titleMedium,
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
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

@Composable
private fun SavedGameDetail(game: SavedGame, onClose: () -> Unit, modifier: Modifier) {
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        TextButton(onClick = onClose, modifier = Modifier.testTag("close_game")) {
            Text("Back")
        }
        Text(formatWhen(game.endedAtMillis), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            game.winnerName ?: "No winner",
            fontFamily = FrauncesFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 36.sp,
        )
        Text(
            "${formatDuration(game.durationMillis)} · ${rollCount(game.rolls.size)}",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (game.playerNames.isNotEmpty()) {
            Text(
                game.playerNames.joinToString("  ·  "),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        if (game.notes.isNotBlank()) {
            Text(game.notes, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 12.dp))
        }
        Spacer(Modifier.height(20.dp))
        if (game.rolls.isEmpty()) {
            Text("No rolls were saved with this game.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Text(
                "Pale bars are the fair count for that game.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            DistributionChart(rollDistribution(game.rolls))
        }
        Spacer(Modifier.height(24.dp))
    }
}

private fun rollCount(count: Int): String = if (count == 1) "1 roll" else "$count rolls"

private fun formatWhen(millis: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(millis))
