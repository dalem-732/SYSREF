package com.sysref.commands.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.sysref.commands.fillParts
import com.sysref.commands.fillPlaceholders
import com.sysref.commands.placeholderNames
import com.sysref.commands.resources.Res
import com.sysref.commands.resources.params_cancel
import com.sysref.commands.resources.params_copy
import com.sysref.commands.resources.params_copy_raw
import com.sysref.commands.resources.params_field_description
import com.sysref.commands.resources.params_hint
import com.sysref.commands.resources.params_preview
import com.sysref.commands.resources.params_title
import org.jetbrains.compose.resources.stringResource

/** A command (or example) waiting for its `<name>` parameters before it goes to the clipboard. */
internal data class CopyRequest(val template: String, val danger: Boolean)

/**
 * One field per distinct placeholder, prefilled with the last value used for that name,
 * and a live preview of the resulting line. "copy" copies the filled line; empty fields keep
 * their `<name>`. "as is" copies the template untouched.
 */
@Composable
internal fun ParamsDialog(
    request: CopyRequest,
    remembered: Map<String, String>,
    onDismiss: () -> Unit,
    onCopy: (text: String, values: Map<String, String>) -> Unit,
) {
    val names = remember(request) { placeholderNames(request.template) }
    val fields = remember(request) { names.associateWith { TextFieldState(remembered[it].orEmpty()) } }
    val first = remember { FocusRequester() }
    val values = fields.mapValues { it.value.text.toString() }

    fun submit() = onCopy(fillPlaceholders(request.template, values), values)

    LaunchedEffect(request) { runCatching { first.requestFocus() } }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier
                .padding(16.dp)
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .background(TermPanel)
                .border(1.dp, Amber)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(Res.string.params_title), color = Amber, fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(
                text = highlight(request.template, "", PhosphorMuted, Amber, Param),
                fontFamily = Mono,
                fontSize = 13.sp,
            )
            names.forEachIndexed { index, name ->
                ParamField(
                    name = name,
                    state = fields.getValue(name),
                    last = index == names.lastIndex,
                    modifier = if (index == 0) Modifier.focusRequester(first) else Modifier,
                    onDone = ::submit,
                )
            }
            Text(stringResource(Res.string.params_preview), color = PhosphorDim, fontFamily = Mono, fontSize = 12.sp)
            Text(
                text = filledPreview(fillParts(request.template, values), Phosphor, Amber, Param),
                fontFamily = Mono,
                fontSize = 15.sp,
                lineHeight = 20.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TermBg)
                    .border(1.dp, Line)
                    .padding(10.dp),
            )
            if (request.danger) DangerMark()
            Text(stringResource(Res.string.params_hint), color = PhosphorDim, fontFamily = Mono, fontSize = 11.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DialogKey(stringResource(Res.string.params_copy), primary = true, onClick = ::submit)
                DialogKey(stringResource(Res.string.params_copy_raw), primary = false) { onCopy(request.template, emptyMap()) }
                DialogKey(stringResource(Res.string.params_cancel), primary = false, onClick = onDismiss)
            }
        }
    }
}

@Composable
private fun ParamField(
    name: String,
    state: TextFieldState,
    last: Boolean,
    modifier: Modifier,
    onDone: () -> Unit,
) {
    val description = stringResource(Res.string.params_field_description, name)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("<$name>", color = Param, fontFamily = Mono, fontSize = 13.sp, modifier = Modifier.widthIn(min = 96.dp, max = 180.dp).padding(end = 8.dp))
        BasicTextField(
            state = state,
            modifier = modifier
                .weight(1f)
                .heightIn(min = 40.dp)
                .border(1.dp, PhosphorDim)
                .padding(horizontal = 8.dp, vertical = 10.dp)
                .semantics { contentDescription = description },
            textStyle = TextStyle(color = Phosphor, fontFamily = Mono, fontSize = 15.sp),
            cursorBrush = SolidColor(Amber),
            lineLimits = TextFieldLineLimits.SingleLine,
            keyboardOptions = KeyboardOptions(
                imeAction = if (last) ImeAction.Done else ImeAction.Next,
                autoCorrectEnabled = false,
            ),
            onKeyboardAction = { performDefault -> if (last) onDone() else performDefault() },
        )
    }
}

@Composable
private fun DialogKey(label: String, primary: Boolean, onClick: () -> Unit) {
    Text(
        text = label,
        color = if (primary) Color.Black else Phosphor,
        fontFamily = Mono,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        modifier = Modifier
            .background(if (primary) Amber else Color.Transparent)
            .border(1.dp, if (primary) Amber else PhosphorDim)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
    )
}
