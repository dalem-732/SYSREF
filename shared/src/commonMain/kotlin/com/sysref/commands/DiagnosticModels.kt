package com.sysref.commands

import kotlinx.serialization.Serializable

@Serializable
data class DiagnosticDb(
    val version: Int = 1,
    val scenarios: List<DiagnosticScenario> = emptyList(),
)

@Serializable
data class LocalizedText(
    val ru: String,
    val en: String,
) {
    fun get(english: Boolean): String = if (english && en.isNotBlank()) en else ru
}

@Serializable
data class StepOption(
    val label: LocalizedText,
    val nextStepId: String,
)

@Serializable
data class DiagnosticStep(
    val id: String,
    val title: LocalizedText,
    val instruction: LocalizedText,
    val command: String = "",
    val commandSearchQuery: String = "",
    val danger: Boolean = false,
    val question: LocalizedText? = null,
    val options: List<StepOption> = emptyList(),
) {
    /** Query used when the user taps "find in reference" for this step's command. */
    fun resolvedSearchQuery(): String {
        if (commandSearchQuery.isNotBlank()) return commandSearchQuery.trim()
        val trimmed = command.trim()
        if (trimmed.isEmpty()) return ""
        val firstLine = trimmed.lineSequence().first().trim()
        val firstSegment = firstLine.split("&&", "||", "|", ";").first().trim()
        val tokens = firstSegment.split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return ""
        val start = if (tokens.first() == "sudo" && tokens.size > 1) 1 else 0
        return tokens[start]
    }
}

@Serializable
data class DiagnosticScenario(
    val id: String,
    val os: List<String>,
    val title: LocalizedText,
    val summary: LocalizedText,
    val tags: List<String> = emptyList(),
    val triggers: List<String> = emptyList(),
    val startStepId: String,
    val steps: List<DiagnosticStep>,
) {
    private val stepsById: Map<String, DiagnosticStep> by lazy { steps.associateBy { it.id } }

    fun stepOrNull(stepId: String): DiagnosticStep? = stepsById[stepId]

    fun startStep(): DiagnosticStep =
        stepsById[startStepId] ?: steps.first()

    fun matchesOs(filter: DiagnosticOsFilter): Boolean = when (filter) {
        DiagnosticOsFilter.ALL -> true
        DiagnosticOsFilter.LINUX -> "linux" in os
        DiagnosticOsFilter.WINDOWS -> "windows" in os
        DiagnosticOsFilter.ANDROID -> "android" in os
    }

    /** Validates referential integrity and bilingual completeness; returns a list of error messages (empty if valid). */
    fun validate(): List<String> = buildList {
        if (id.isBlank()) add("scenario has blank id")
        if (os.isEmpty()) add("$id: empty os list")
        val validOs = setOf("linux", "windows", "android")
        os.filterNot { it in validOs }.forEach { add("$id: invalid os '$it'") }
        if (title.ru.isBlank() || title.en.isBlank()) add("$id: missing localized title")
        if (summary.ru.isBlank() || summary.en.isBlank()) add("$id: missing localized summary")
        if (tags.isEmpty()) add("$id: empty tags")
        if (triggers.isEmpty()) add("$id: empty triggers")
        if (steps.isEmpty()) add("$id: no steps")
        val ids = steps.map { it.id }
        if (ids.size != ids.toSet().size) add("$id: duplicate step ids")
        val idSet = ids.toSet()
        if (startStepId !in idSet) add("$id: startStepId '$startStepId' not found")
        for (step in steps) {
            val sid = step.id
            if (step.title.ru.isBlank() || step.title.en.isBlank()) add("$id/$sid: missing step title")
            if (step.instruction.ru.isBlank() || step.instruction.en.isBlank()) add("$id/$sid: missing step instruction")
            if (step.options.isNotEmpty() && (step.question == null || step.question.ru.isBlank() || step.question.en.isBlank())) {
                add("$id/$sid: options present without bilingual question")
            }
            for (opt in step.options) {
                val nextId = opt.nextStepId
                if (opt.label.ru.isBlank() || opt.label.en.isBlank()) add("$id/$sid: option missing localized label")
                if (nextId !in idSet) add("$id/$sid: broken nextStepId '$nextId'")
            }
        }
    }
}

enum class DiagnosticOsFilter(val id: String) {
    ALL("all"),
    LINUX("linux"),
    WINDOWS("windows"),
    ANDROID("android"),
    ;

    companion object {
        fun fromSearchFilter(filter: SearchFilter): DiagnosticOsFilter = when (filter) {
            SearchFilter.ALL -> ALL
            SearchFilter.LINUX_ALL, SearchFilter.DEBIAN, SearchFilter.RHEL, SearchFilter.SUSE, SearchFilter.ARCH -> LINUX
            SearchFilter.CMD, SearchFilter.PS -> WINDOWS
            SearchFilter.TERMUX -> ANDROID
        }
    }
}

data class ScenarioMatch(
    val scenario: DiagnosticScenario,
    val score: Double,
)

/**
 * Pure immutable state for navigating an interactive diagnostic decision tree (Layer 4).
 */
data class DecisionTreeState(
    val startStepId: String,
    val currentStepId: String = startStepId,
    val history: List<String> = emptyList(),
    val flatMode: Boolean = false,
) {
    val canGoBack: Boolean get() = history.isNotEmpty()
    val stepNumber: Int get() = history.size + 1

    fun choose(nextStepId: String, scenario: DiagnosticScenario): DecisionTreeState {
        if (scenario.stepOrNull(nextStepId) == null) return this
        return copy(
            currentStepId = nextStepId,
            history = history + currentStepId,
        )
    }

    fun back(): DecisionTreeState {
        if (history.isEmpty()) return this
        return copy(
            currentStepId = history.last(),
            history = history.dropLast(1),
        )
    }

    fun reset(): DecisionTreeState = copy(
        currentStepId = startStepId,
        history = emptyList(),
    )

    fun toggleFlatMode(): DecisionTreeState = copy(flatMode = !flatMode)
}
