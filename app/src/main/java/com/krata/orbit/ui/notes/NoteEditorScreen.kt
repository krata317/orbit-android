package com.krata.orbit.ui.notes

import android.content.Context
import android.view.inputmethod.InputMethodManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.krata.orbit.AppContainer
import com.krata.orbit.ui.components.ConfirmDialog
import com.krata.orbit.ui.components.OrbitIconButton
import com.krata.orbit.ui.components.OrbitScaffold
import kotlinx.coroutines.launch

/**
 * Full-screen note editor. The title is optional and prominent; the body is a rich-text
 * [NoteEditText] with live formatting state, typing styles, list continuation, heading handling and
 * undo/redo. Edits auto-save when leaving the screen (and when the app goes to the background);
 * notes with an empty body are discarded.
 */
@Composable
fun NoteEditorScreen(
    container: AppContainer,
    noteId: Long,
    onBack: () -> Unit
) {
    val viewModel: NoteEditorViewModel = viewModel(key = "note-editor-$noteId") {
        NoteEditorViewModel(container, noteId)
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current

    var editorVersion by remember { mutableIntStateOf(0) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var exiting by remember { mutableStateOf(false) }

    val editText = remember { NoteEditText(context) }

    val showKeyboard: () -> Unit = {
        editText.requestFocus()
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.showSoftInput(editText, InputMethodManager.SHOW_IMPLICIT)
    }

    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val primary = MaterialTheme.colorScheme.primary

    LaunchedEffect(onSurface, onSurfaceVariant, primary) {
        editText.setTextColor(onSurface.toArgb())
        editText.setHintTextColor(onSurfaceVariant.copy(alpha = 0.55f).toArgb())
        editText.hint = "Start writing…"
        runCatching { editText.textCursorDrawable?.setTint(primary.toArgb()) }
    }

    DisposableEffect(editText) {
        editText.onStateChanged = { editorVersion++ }
        editText.onBodyChanged = { viewModel.onBodyChanged(it) }
        onDispose {
            editText.onStateChanged = null
            editText.onBodyChanged = null
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) viewModel.saveDraftInBackground()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        viewModel.load()
        val body = viewModel.draftBody
        editText.setBody(body)
        editorVersion++
        if (noteId <= NEW_NOTE_ID && body.isEmpty()) {
            editText.post { showKeyboard() }
        }
    }

    val saveAndExit: () -> Unit = {
        if (!exiting) {
            exiting = true
            scope.launch {
                runCatching { viewModel.save() }
                onBack()
            }
        }
    }

    BackHandler(enabled = !exiting) { saveAndExit() }

    val canUndo = remember(editorVersion) { editText.canUndo() }
    val canRedo = remember(editorVersion) { editText.canRedo() }

    OrbitScaffold(snackbarHostState = snackbarHostState) { _ ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OrbitIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    onClick = { saveAndExit() },
                    filled = false
                )
                Spacer(Modifier.weight(1f))
                OrbitIconButton(
                    icon = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = "Undo",
                    onClick = { if (canUndo) editText.undo() },
                    filled = false,
                    modifier = Modifier.alpha(if (canUndo) 1f else 0.35f)
                )
                OrbitIconButton(
                    icon = Icons.AutoMirrored.Rounded.Redo,
                    contentDescription = "Redo",
                    onClick = { if (canRedo) editText.redo() },
                    filled = false,
                    modifier = Modifier.alpha(if (canRedo) 1f else 0.35f)
                )
                if (viewModel.noteId != null) {
                    OrbitIconButton(
                        icon = Icons.Outlined.Delete,
                        contentDescription = "Move to recycle bin",
                        onClick = { showDeleteConfirm = true },
                        filled = false
                    )
                }
            }

            BasicTextField(
                value = viewModel.title,
                onValueChange = { value ->
                    viewModel.onTitleChanged(value.replace('\n', ' ').take(150))
                },
                textStyle = MaterialTheme.typography.headlineMedium.copy(color = onSurface),
                cursorBrush = SolidColor(primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { showKeyboard() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 8.dp),
                decorationBox = { innerTextField ->
                    Box {
                        if (viewModel.title.isEmpty()) {
                            Text(
                                text = "Title",
                                style = MaterialTheme.typography.headlineMedium,
                                color = onSurfaceVariant.copy(alpha = 0.55f)
                            )
                        }
                        innerTextField()
                    }
                }
            )

            Spacer(Modifier.height(6.dp))
            NoteFormattingToolbar(
                editText = editText,
                refreshKey = editorVersion,
                onAction = { showKeyboard() }
            )
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            AndroidView(
                factory = { editText },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 22.dp, vertical = 12.dp)
            )
        }
    }

    if (showDeleteConfirm) {
        ConfirmDialog(
            title = "Move note to recycle bin?",
            message = "It will be permanently deleted after 7 days. You can restore it from the recycle bin before then.",
            confirmLabel = "Move to bin",
            onConfirm = {
                showDeleteConfirm = false
                exiting = true
                scope.launch {
                    viewModel.delete()
                    onBack()
                }
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}
