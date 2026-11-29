package com.kyle.catandice.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.kyle.catandice.GameState
import com.kyle.catandice.MAX_SEATS
import com.kyle.catandice.Seat

@Composable
fun PlayersSheet(
    state: GameState,
    onDismiss: () -> Unit,
    onSave: (List<Seat>, Long) -> Unit,
) {
    var draft by remember { mutableStateOf(state.seats) }
    var nextId by remember { mutableLongStateOf(state.nextSeatId) }
    val scrim = remember { MutableInteractionSource() }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.38f))
            .clickable(interactionSource = scrim, indication = null, onClick = onDismiss),
    ) {
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .imePadding()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .background(
                    MaterialTheme.colorScheme.surface,
                    RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                )
                .padding(horizontal = 24.dp, vertical = 20.dp),
        ) {
            Text("Table order", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(6.dp))
            Text(
                "The top name rolls first. Change this whenever you know the order, including after the opening rolls.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (draft.isEmpty()) {
                    Text(
                        "No one is seated yet. Rolls still count toward the game.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                draft.forEachIndexed { index, seat ->
                    SeatEditor(
                        index = index,
                        name = seat.name,
                        canUp = index > 0,
                        canDown = index < draft.lastIndex,
                        onName = { value ->
                            draft = draft.mapIndexed { i, item ->
                                if (i == index) item.copy(name = value.take(24)) else item
                            }
                        },
                        onUp = {
                            draft = draft.toMutableList().also { it.add(index - 1, it.removeAt(index)) }
                        },
                        onDown = {
                            draft = draft.toMutableList().also { it.add(index + 1, it.removeAt(index)) }
                        },
                        onRemove = { draft = draft.filterIndexed { i, _ -> i != index } },
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = {
                        if (draft.size >= MAX_SEATS) return@TextButton
                        draft = draft + Seat(nextId, "Player ${draft.size + 1}")
                        nextId += 1
                    },
                    enabled = draft.size < MAX_SEATS,
                    modifier = Modifier.testTag("add_player"),
                ) {
                    Text("Add player")
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Button(
                    onClick = { onSave(draft, nextId) },
                    modifier = Modifier.testTag("save_players"),
                ) {
                    Text("Done")
                }
            }
        }
    }
}

@Composable
private fun SeatEditor(
    index: Int,
    name: String,
    canUp: Boolean,
    canDown: Boolean,
    onName: (String) -> Unit,
    onUp: () -> Unit,
    onDown: () -> Unit,
    onRemove: () -> Unit,
) {
    Column {
        OutlinedTextField(
            value = name,
            onValueChange = onName,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("player_name_$index"),
            singleLine = true,
            label = { Text("Seat ${index + 1}") },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        )
        Row {
            TextButton(onClick = onUp, enabled = canUp) { Text("Up") }
            TextButton(onClick = onDown, enabled = canDown) { Text("Down") }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onRemove) { Text("Remove") }
        }
    }
}
