package com.sysref.commands

import com.sysref.commands.resources.Res
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import org.jetbrains.compose.resources.ExperimentalResourceApi

private val diagnosticJson = Json { ignoreUnknownKeys = true }

fun parseDiagnosticScenarios(text: String): List<DiagnosticScenario> =
    diagnosticJson.decodeFromString<DiagnosticDb>(text).scenarios

@OptIn(ExperimentalResourceApi::class)
suspend fun loadDiagnosticScenarios(): List<DiagnosticScenario> {
    val bytes = Res.readBytes("files/diagnostics.json")
    return withContext(Dispatchers.Default) { parseDiagnosticScenarios(bytes.decodeToString()) }
}
