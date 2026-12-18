package com.sysref.commands.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sysref.commands.DecisionTreeState
import com.sysref.commands.DiagnosticOsFilter
import com.sysref.commands.DiagnosticScenario
import com.sysref.commands.DiagnosticStep
import com.sysref.commands.ScenarioMatch
import com.sysref.commands.resources.Res
import com.sysref.commands.resources.diag_back
import com.sysref.commands.resources.diag_copy
import com.sysref.commands.resources.diag_done
import com.sysref.commands.resources.diag_find_cmd
import com.sysref.commands.resources.diag_mode_flat
import com.sysref.commands.resources.diag_mode_tree
import com.sysref.commands.resources.diag_more_scenarios
import com.sysref.commands.resources.diag_no_for_os
import com.sysref.commands.resources.diag_os_all
import com.sysref.commands.resources.diag_os_android
import com.sysref.commands.resources.diag_os_linux
import com.sysref.commands.resources.diag_os_windows
import com.sysref.commands.resources.diag_reset
import com.sysref.commands.resources.diag_section_title
import com.sysref.commands.resources.diag_step_counter
import org.jetbrains.compose.resources.stringResource

/**
 * Interactive diagnostic scenario section shown above regular command results (Layers 1 + 4).
 */
@Composable
internal fun DiagnosticSection(
    matches: List<ScenarioMatch>,
    osFilter: DiagnosticOsFilter,
    onOsFilter: (DiagnosticOsFilter) -> Unit,
    onCopyCommand: (String, Boolean) -> Unit,
    onSearchCommand: (String) -> Unit,
) {
    val english = LocalEnglishDescriptions.current
    val visible = remember(matches, osFilter) {
        matches.filter { it.scenario.matchesOs(osFilter) }.take(5)
    }
    var selectedId by remember(visible) { mutableStateOf(visible.firstOrNull()?.scenario?.id) }
    val activeScenario = visible.firstOrNull { it.scenario.id == selectedId }?.scenario
        ?: visible.firstOrNull()?.scenario

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(Res.string.diag_section_title),
                color = Amber,
                fontFamily = Mono,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
            )
            DiagnosticOsChips(selected = osFilter, onSelect = onOsFilter)
        }

        Spacer(Modifier.height(6.dp))

        if (activeScenario == null) {
            Text(
                text = stringResource(Res.string.diag_no_for_os),
                color = PhosphorMuted,
                fontFamily = Mono,
                fontSize = 12.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TermPanel)
                    .border(1.dp, Line)
                    .padding(10.dp),
            )
        } else {
            DiagnosticScenarioCard(
                scenario = activeScenario,
                english = english,
                onCopyCommand = onCopyCommand,
                onSearchCommand = onSearchCommand,
            )

            if (visible.size > 1) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(Res.string.diag_more_scenarios),
                    color = PhosphorDim,
                    fontFamily = Mono,
                    fontSize = 11.sp,
                )
                Spacer(Modifier.height(4.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    visible.filter { it.scenario.id != activeScenario.id }.forEach { match ->
                        val sc = match.scenario
                        val osTag = sc.os.joinToString("/") { it.uppercase() }
                        Text(
                            text = "▸ [" + osTag + "] " + sc.title.get(english),
                            color = PhosphorMuted,
                            fontFamily = Mono,
                            fontSize = 12.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(TermPanel)
                                .border(1.dp, Line)
                                .clickable { selectedId = sc.id }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagnosticOsChips(
    selected: DiagnosticOsFilter,
    onSelect: (DiagnosticOsFilter) -> Unit,
) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        DiagnosticOsFilter.entries.forEach { chip ->
            val on = chip == selected
            val label = when (chip) {
                DiagnosticOsFilter.ALL -> stringResource(Res.string.diag_os_all)
                DiagnosticOsFilter.LINUX -> stringResource(Res.string.diag_os_linux)
                DiagnosticOsFilter.WINDOWS -> stringResource(Res.string.diag_os_windows)
                DiagnosticOsFilter.ANDROID -> stringResource(Res.string.diag_os_android)
            }
            Text(
                text = label,
                color = if (on) OnAmber else PhosphorMuted,
                fontFamily = Mono,
                fontSize = 11.sp,
                modifier = Modifier
                    .background(if (on) Amber else Color.Transparent)
                    .border(1.dp, if (on) Amber else PhosphorDim)
                    .clickable { onSelect(chip) }
                    .padding(horizontal = 6.dp, vertical = 3.dp),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DiagnosticScenarioCard(
    scenario: DiagnosticScenario,
    english: Boolean,
    onCopyCommand: (String, Boolean) -> Unit,
    onSearchCommand: (String) -> Unit,
) {
    var tree by remember(scenario.id) { mutableStateOf(DecisionTreeState(scenario.startStepId)) }
    val currentStep = scenario.stepOrNull(tree.currentStepId) ?: scenario.startStep()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(TermPanel)
            .border(1.dp, Amber)
            .padding(12.dp),
    ) {
        val osBadge = scenario.os.joinToString(" · ") { it.uppercase() }
        Text(
            text = "[" + osBadge + "]",
            color = Amber,
            fontFamily = Mono,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = scenario.title.get(english),
            color = Phosphor,
            fontFamily = Mono,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            lineHeight = 19.sp,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = scenario.summary.get(english),
            color = PhosphorMuted,
            fontFamily = Mono,
            fontSize = 12.sp,
            lineHeight = 17.sp,
        )

        Spacer(Modifier.height(8.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (!tree.flatMode && tree.canGoBack) {
                ActionChip(
                    label = stringResource(Res.string.diag_back),
                    accent = true,
                    onClick = { tree = tree.back() },
                )
                ActionChip(
                    label = stringResource(Res.string.diag_reset),
                    accent = false,
                    onClick = { tree = tree.reset() },
                )
            }
            ActionChip(
                label = stringResource(if (tree.flatMode) Res.string.diag_mode_tree else Res.string.diag_mode_flat),
                accent = false,
                onClick = { tree = tree.toggleFlatMode() },
            )
        }

        Spacer(Modifier.height(10.dp))
        Rule()
        Spacer(Modifier.height(10.dp))

        if (tree.flatMode) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                scenario.steps.forEachIndexed { idx, step ->
                    StepBody(
                        step = step,
                        stepLabel = (idx + 1).toString() + ". " + step.title.get(english),
                        english = english,
                        onCopyCommand = onCopyCommand,
                        onSearchCommand = onSearchCommand,
                    )
                    if (idx < scenario.steps.lastIndex) Rule()
                }
            }
        } else {
            val counter = stringResource(Res.string.diag_step_counter, tree.stepNumber)
            StepBody(
                step = currentStep,
                stepLabel = counter + " · " + currentStep.title.get(english),
                english = english,
                onCopyCommand = onCopyCommand,
                onSearchCommand = onSearchCommand,
            )

            val question = currentStep.question
            if (question != null && currentStep.options.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "? " + question.get(english),
                    color = Amber,
                    fontFamily = Mono,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    currentStep.options.forEach { option ->
                        Text(
                            text = "▸ " + option.label.get(english),
                            color = Phosphor,
                            fontFamily = Mono,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier
                                .background(TermBg)
                                .border(1.dp, Phosphor)
                                .clickable { tree = tree.choose(option.nextStepId, scenario) }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                        )
                    }
                }
            } else {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(Res.string.diag_done),
                    color = PhosphorDim,
                    fontFamily = Mono,
                    fontSize = 11.sp,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepBody(
    step: DiagnosticStep,
    stepLabel: String,
    english: Boolean,
    onCopyCommand: (String, Boolean) -> Unit,
    onSearchCommand: (String) -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Text(
            text = stepLabel,
            color = Phosphor,
            fontFamily = Mono,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            lineHeight = 18.sp,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = step.instruction.get(english),
            color = PhosphorSoft,
            fontFamily = Mono,
            fontSize = 12.sp,
            lineHeight = 17.sp,
        )
        if (step.command.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TermBg)
                    .border(1.dp, Line)
                    .padding(8.dp),
            ) {
                Text(
                    text = "$ " + step.command,
                    color = Phosphor,
                    fontFamily = Mono,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                )
                if (step.danger) {
                    DangerMark()
                }
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.diag_copy),
                        color = OnAmber,
                        fontFamily = Mono,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        modifier = Modifier
                            .background(Amber)
                            .clickable { onCopyCommand(step.command, step.danger) }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                    val searchQ = step.resolvedSearchQuery()
                    if (searchQ.isNotEmpty()) {
                        Text(
                            text = stringResource(Res.string.diag_find_cmd),
                            color = Amber,
                            fontFamily = Mono,
                            fontSize = 11.sp,
                            modifier = Modifier
                                .border(1.dp, Amber)
                                .clickable { onSearchCommand(searchQ) }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionChip(
    label: String,
    accent: Boolean,
    onClick: () -> Unit,
) {
    Text(
        text = label,
        color = if (accent) Amber else PhosphorMuted,
        fontFamily = Mono,
        fontSize = 11.sp,
        modifier = Modifier
            .border(1.dp, if (accent) Amber else PhosphorDim)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    )
}
