package dev.shared.design

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp

@Composable private fun Popup(title: String, onDismiss: () -> Unit, confirm: @Composable () -> Unit, dismiss: String, content: @Composable ColumnScope.() -> Unit) = AlertDialog(
    onDismissRequest = onDismiss, shape = Theme.look.card, containerColor = Color(Theme.tokens.card), textContentColor = Color(Theme.tokens.text),
    title = { Words(title, size = 22, display = true, color = Color(Theme.tokens.text)) },
    text = { Column(verticalArrangement = Arrangement.spacedBy(6.dp), content = content) },
    confirmButton = confirm, dismissButton = { TextAction(dismiss, onDismiss) })

/** Picks one of several values. */
@Composable fun PickerDialog(title: String, options: List<String>, selected: Int, close: String, onPick: (Int) -> Unit, onClose: () -> Unit) =
    Popup(title, onClose, {}, close) {
        LazyColumn(state = rememberLazyListState((selected - 2).coerceAtLeast(0))) {
            itemsIndexed(options) { i, label ->
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(i == selected, role = Role.RadioButton) { onPick(i); onClose() },
                    Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                    RadioButton(i == selected, onClick = null)
                    Words(label, size = 17)
                }
            }
        }
    }

/** A question before something that can't be undone. */
@Composable fun AskDialog(title: String, text: String, yes: String, no: String, onYes: () -> Unit, onClose: () -> Unit) =
    Popup(title, onClose, { TextAction(yes, { onYes(); onClose() }, color = Color(Theme.tokens.danger)) }, no) { Words(text) }

/** Asks for a name. [onYes] gets it without spaces around it, and never an empty one. */
@Composable fun NameDialog(title: String, label: String, max: Int, yes: String, no: String, onYes: (String) -> Unit, onClose: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    Popup(title, onClose, { if (name.isNotBlank()) TextAction(yes, { onYes(name.trim()); onClose() }) }, no) { NameField(label, name, max, Modifier.focusRequester(focus)) { name = it } }
    LaunchedEffect(Unit) { focus.requestFocus() }
}

/** A list of things to do. */
@Composable fun MenuDialog(title: String, actions: List<Pair<String, () -> Unit>>, close: String, onClose: () -> Unit) =
    Popup(title, onClose, {}, close) { actions.forEach { (label, action) -> TextAction(label, { onClose(); action() }) } }

/** One line of text, at most [max] characters. A full field takes no more; it doesn't lose its end instead. */
/** [clear]: the label of a button that empties the field. */
@Composable fun NameField(label: String, value: String, max: Int, modifier: Modifier = Modifier, error: String? = null, clear: String? = null, onChange: (String) -> Unit) =
    OutlinedTextField(value, { new -> new.replace("\n", "").let { if (it.length <= max || value.isEmpty()) onChange(it.take(max)) } }, modifier.fillMaxWidth(), label = { Text(label) }, singleLine = true,
        trailingIcon = clear?.takeIf { value.isNotEmpty() }?.let { { IconAction(Icons.Close, it, { onChange("") }) } }, isError = error != null, supportingText = error?.let { { Text(it) } }, keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences))
