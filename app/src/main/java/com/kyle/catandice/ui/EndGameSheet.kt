package com.kyle.catandice.ui

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.core.content.FileProvider
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import java.io.File
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kyle.catandice.GameState
import com.kyle.catandice.elapsedSinceFirstRoll
import com.kyle.catandice.formatDuration
import com.kyle.catandice.recordedDuration

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EndGameSheet(
    state: GameState,
    now: Long,
    onDismiss: () -> Unit,
    onSave: (winner: String?, notes: String, photos: List<Uri>) -> Unit,
    onDiscard: () -> Unit,
) {
    var notes by remember { mutableStateOf("") }
    var winnerId by remember { mutableStateOf<Long?>(null) }
    var noWinner by remember { mutableStateOf(false) }
    var typedWinner by remember { mutableStateOf("") }
    var confirmDiscard by remember { mutableStateOf(false) }
    var photos by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var cameraNote by remember { mutableStateOf<String?>(null) }
    var zoomUri by remember { mutableStateOf<Uri?>(null) }
    val context = LocalContext.current
    var cameraUri by remember { mutableStateOf<Uri?>(null) }
    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        val shot = cameraUri
        if (saved && shot != null) photos = (photos + shot).distinct().take(8)
    }
    val pickPhotos = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 8),
    ) { picked ->
        photos = (photos + picked).distinct().take(8)
    }
    val diceTime = recordedDuration(state.rolls)
    val tableTime = elapsedSinceFirstRoll(state.rolls, now)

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
                .fillMaxHeight(0.92f)
                .imePadding()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
        Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 20.dp)) {
            Text(
                "Finish this game",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(12.dp))
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    formatDuration(diceTime),
                    fontFamily = FrauncesFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 56.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    "First roll to the last roll. This is the time that gets saved.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (tableTime > diceTime) {
                    Text(
                        "The table has been open for ${formatDuration(tableTime)}.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                Text(
                    if (state.count == 1) "1 roll" else "${state.count} rolls",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 12.dp),
                )
                Spacer(Modifier.height(18.dp))
                Text(
                    "Winner",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(8.dp))
                if (state.seats.isEmpty()) {
                    OutlinedTextField(
                        value = typedWinner,
                        onValueChange = { typedWinner = it.take(24) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("winner_name"),
                        singleLine = true,
                        label = { Text("Name") },
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        state.seats.forEach { seat ->
                            ChoiceChip(
                                label = seat.name,
                                selected = winnerId == seat.id && !noWinner,
                                tag = "winner_${seat.id}",
                                onClick = {
                                    winnerId = seat.id
                                    noWinner = false
                                },
                            )
                        }
                        ChoiceChip(
                            label = "No winner",
                            selected = noWinner,
                            tag = "winner_none",
                            onClick = {
                                noWinner = true
                                winnerId = null
                            },
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(400) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("game_notes"),
                    label = { Text("Notes", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                    minLines = 3,
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    "Pictures",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(8.dp))
                if (photos.isNotEmpty()) {
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        photos.forEach { uri ->
                            Box {
                                PhotoThumb(
                                    source = uri,
                                    contentDescription = "Picture to save with this game",
                                    modifier = Modifier
                                        .size(88.dp)
                                        .clickable { zoomUri = uri },
                                )
                                TextButton(
                                    onClick = { photos = photos.filterNot { it == uri } },
                                    modifier = Modifier.align(Alignment.TopEnd),
                                ) {
                                    Text("Remove", color = MaterialTheme.colorScheme.onPrimary)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = {
                            val dir = File(context.cacheDir, "camera").apply { mkdirs() }
                            val file = File(dir, "shot-${System.currentTimeMillis()}.jpg")
                            file.createNewFile()
                            val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
                            cameraUri = uri
                            try {
                                takePicture.launch(uri)
                                cameraNote = null
                            } catch (_: ActivityNotFoundException) {
                                cameraNote = "This phone has no camera app. Choose photo instead."
                            }
                        },
                        enabled = photos.size < 8,
                        modifier = Modifier.testTag("take_picture"),
                    ) {
                        Text(if (photos.isEmpty()) "Take picture" else "Take another")
                    }
                    TextButton(
                        onClick = {
                            pickPhotos.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        enabled = photos.size < 8,
                        modifier = Modifier.testTag("add_pictures"),
                    ) {
                        Text("Choose photo")
                    }
                }
                cameraNote?.let { note ->
                    Text(
                        note,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
                Spacer(Modifier.height(8.dp))
            }
            Button(
                onClick = {
                    val winner = when {
                        state.seats.isEmpty() -> typedWinner
                        noWinner -> null
                        else -> state.seats.firstOrNull { it.id == winnerId }?.name
                    }
                    onSave(winner, notes, photos)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("save_game"),
                shape = RoundedCornerShape(18.dp),
            ) {
                Text("Save game", style = MaterialTheme.typography.titleMedium)
            }
            TextButton(
                onClick = { confirmDiscard = true },
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .testTag("discard_game"),
            ) {
                Text("Discard without saving", color = MaterialTheme.colorScheme.tertiary)
            }
        }
        }
    }

    if (confirmDiscard) {
        AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Discard this game?") },
            text = {
                Text(
                    "The rolls, the clock, and any notes in this sheet are dropped. The player order stays.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = onDiscard,
                    modifier = Modifier.testTag("confirm_discard"),
                ) {
                    Text("Discard", color = MaterialTheme.colorScheme.tertiary)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDiscard = false }) { Text("Cancel") }
            },
        )
    }
    zoomUri?.let { uri ->
        Dialog(
            onDismissRequest = { zoomUri = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            PhotoViewer(source = uri, onClose = { zoomUri = null })
        }
    }
}

@Composable
private fun ChoiceChip(
    label: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    val bg = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
    val fg = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    Box(
        Modifier
            .background(bg, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .testTag(tag)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Text(label, color = fg, style = MaterialTheme.typography.labelLarge)
    }
}
