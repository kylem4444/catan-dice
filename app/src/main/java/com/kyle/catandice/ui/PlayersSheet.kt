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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.kyle.catandice.GameState
import com.kyle.catandice.MAX_SEATS
import com.kyle.catandice.Seat
import com.kyle.catandice.capitalizeName

private data class DraftSeat(
    val id: Long,
    val value: TextFieldValue,
    val focus: FocusRequester,
)

@Composable
fun PlayersSheet(
    state: GameState,
    onDismiss: () -> Unit,
    onSave: (List<Seat>, Long) -> Unit,
) {
    var draft by remember {
        mutableStateOf(
            state.seats.map { seat ->
                DraftSeat(seat.id, TextFieldValue(seat.name), FocusRequester())
            },
        )
    }
    var nextId by remember { mutableLongStateOf(state.nextSeatId) }
    var pendingFocus by remember { mutableStateOf<Long?>(null) }
    val keyboard = LocalSoftwareKeyboardController.current
    val ink = MaterialTheme.colorScheme.onSurface

    fun save() {
        onSave(draft.map { Seat(it.id, it.value.text) }, nextId)
    }

    fun focusSeat(id: Long) {
        pendingFocus = id
    }

    fun addPlayer() {
        if (draft.size >= MAX_SEATS) return
        val label = "Player ${draft.size + 1}"
        val seat = DraftSeat(
            id = nextId,
            value = TextFieldValue(label, TextRange(0, label.length)),
            focus = FocusRequester(),
        )
        nextId += 1
        draft = draft + seat
        pendingFocus = seat.id
    }

    LaunchedEffect(pendingFocus, draft.size) {
        val id = pendingFocus ?: return@LaunchedEffect
        val seat = draft.firstOrNull { it.id == id } ?: return@LaunchedEffect
        seat.focus.requestFocus()
        keyboard?.show()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.38f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
    ) {
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .imePadding()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = MaterialTheme.colorScheme.surface,
            contentColor = ink,
        ) {
            Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 20.dp)) {
                Text(
                    "Table order",
                    style = MaterialTheme.typography.headlineMedium,
                    color = ink,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "The top name rolls first. Type a name, then Next player, until the table is set.",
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
                            value = seat.value,
                            focus = seat.focus,
                            canUp = index > 0,
                            canDown = index < draft.lastIndex,
                            isLast = index == draft.lastIndex,
                            atCapacity = draft.size >= MAX_SEATS,
                            onValue = { updated ->
                                val named = capitalizeName(updated.text.take(24))
                                val shift = named.length - updated.text.take(24).length
                                draft = draft.map { item ->
                                    if (item.id == seat.id) {
                                        item.copy(
                                            value = updated.copy(
                                                text = named,
                                                selection = TextRange(
                                                    (updated.selection.start + shift).coerceIn(0, named.length),
                                                    (updated.selection.end + shift).coerceIn(0, named.length),
                                                ),
                                            ),
                                        )
                                    } else {
                                        item
                                    }
                                }
                            },
                            onSelectAll = {
                                draft = draft.map { item ->
                                    if (item.id == seat.id) {
                                        item.copy(value = item.value.copy(selection = TextRange(0, item.value.text.length)))
                                    } else {
                                        item
                                    }
                                }
                            },
                            onNext = {
                                if (index < draft.lastIndex) {
                                    focusSeat(draft[index + 1].id)
                                } else {
                                    addPlayer()
                                }
                            },
                            onDone = ::save,
                            onUp = {
                                draft = draft.toMutableList().also { it.add(index - 1, it.removeAt(index)) }
                            },
                            onDown = {
                                draft = draft.toMutableList().also { it.add(index + 1, it.removeAt(index)) }
                            },
                            onRemove = { draft = draft.filter { it.id != seat.id } },
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = ::addPlayer,
                        enabled = draft.size < MAX_SEATS,
                        modifier = Modifier.testTag("add_player"),
                    ) {
                        Text("Next player")
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Button(
                        onClick = ::save,
                        modifier = Modifier.testTag("save_players"),
                    ) {
                        Text("Done")
                    }
                }
            }
        }
    }
}

@Composable
private fun SeatEditor(
    index: Int,
    value: TextFieldValue,
    focus: FocusRequester,
    canUp: Boolean,
    canDown: Boolean,
    isLast: Boolean,
    atCapacity: Boolean,
    onValue: (TextFieldValue) -> Unit,
    onSelectAll: () -> Unit,
    onNext: () -> Unit,
    onDone: () -> Unit,
    onUp: () -> Unit,
    onDown: () -> Unit,
    onRemove: () -> Unit,
) {
    var selectGeneration by remember { mutableIntStateOf(0) }
    val finishOnKeyboard = isLast && atCapacity
    LaunchedEffect(selectGeneration) {
        if (selectGeneration == 0) return@LaunchedEffect
        delay(80)
        onSelectAll()
    }
    Column {
        OutlinedTextField(
            value = value,
            onValueChange = onValue,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focus)
                .onFocusChanged { state ->
                    if (state.isFocused) selectGeneration += 1
                }
                .testTag("player_name_$index"),
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
            label = { Text("Seat ${index + 1}", color = MaterialTheme.colorScheme.onSurfaceVariant) },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = if (finishOnKeyboard) ImeAction.Done else ImeAction.Next,
            ),
            keyboardActions = KeyboardActions(
                onNext = { onNext() },
                onDone = { onDone() },
            ),
        )
        Row {
            TextButton(onClick = onUp, enabled = canUp) { Text("Up") }
            TextButton(onClick = onDown, enabled = canDown) { Text("Down") }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onRemove) { Text("Remove") }
        }
    }
}
