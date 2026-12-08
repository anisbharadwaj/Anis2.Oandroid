package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.PowerToolsEngine
import com.example.core.ScientificCalculator
import com.example.core.UnitCategory
import com.example.ui.components.AnisGlassCard
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.NeuralViolet
import com.example.ui.viewmodel.AnisViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PowerToolsMathDevTab(viewModel: AnisViewModel) {
    // 1. Unit Converter state
    var unitCategory by remember { mutableStateOf(UnitCategory.LENGTH) }
    var unitInput by remember { mutableStateOf("10") }
    var fromUnit by remember { mutableStateOf(UnitCategory.LENGTH.units.first()) }
    var toUnit by remember { mutableStateOf(UnitCategory.LENGTH.units[3]) }

    // 2. Programmer Base Converter state
    var decInput by remember { mutableStateOf("255") }

    // 3. Finance & Health state
    var loanAmount by remember { mutableStateOf("500000") }
    var loanRate by remember { mutableStateOf("8.5") }
    var loanMonths by remember { mutableStateOf("60") }
    var weightKg by remember { mutableStateOf("70") }
    var heightM by remember { mutableStateOf("1.75") }

    // 4. Dev & Crypto Toolkit state
    var devInput by remember { mutableStateOf("ANIS 2.0 Turbo Core") }
    var devOutput by remember { mutableStateOf("") }
    var regexPattern by remember { mutableStateOf("\\b\\w{4,}\\b") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 8-Category Unit Converter
        AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("8-CATEGORY UNIT CONVERTER", style = MaterialTheme.typography.labelMedium, color = CyberCyan)
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                UnitCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = unitCategory == cat,
                        onClick = {
                            unitCategory = cat
                            fromUnit = cat.units.first()
                            toUnit = cat.units.last()
                        },
                        label = { Text(cat.label) }
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = unitInput,
                onValueChange = { unitInput = it },
                label = { Text("Value") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            Text("From -> To", style = MaterialTheme.typography.labelSmall)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                unitCategory.units.forEach { u ->
                    FilterChip(selected = fromUnit == u, onClick = { fromUnit = u }, label = { Text("From: $u") })
                }
            }
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                unitCategory.units.forEach { u ->
                    FilterChip(selected = toUnit == u, onClick = { toUnit = u }, label = { Text("To: $u") })
                }
            }
            val converted = remember(unitInput, fromUnit, toUnit) {
                val num = unitInput.toDoubleOrNull()
                if (num == null) "Enter a valid number"
                else PowerToolsEngine.convertUnit(num, fromUnit, toUnit).fold(
                    onSuccess = { "$num $fromUnit = ${ScientificCalculator.formatResult(it)} $toUnit" },
                    onFailure = { it.message ?: "Error" }
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(converted, style = MaterialTheme.typography.titleMedium, color = EmeraldOnline)
        }

        // Programmer Base Converter
        AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("PROGRAMMER BASE CONVERTER (DEC / HEX / BIN / OCT)", style = MaterialTheme.typography.labelMedium, color = NeuralViolet)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = decInput,
                onValueChange = { decInput = it },
                label = { Text("Decimal Integer") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            val bases = remember(decInput) { PowerToolsEngine.convertBase(decInput, 10) }
            Spacer(Modifier.height(6.dp))
            if (bases.isEmpty()) {
                Text("Enter a valid decimal integer.", style = MaterialTheme.typography.bodyMedium)
            } else {
                bases.forEach { (k, v) ->
                    Text("$k: $v", style = MaterialTheme.typography.bodyMedium, color = CyberCyan)
                }
            }
        }

        // Finance & Health Calculators
        AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("EMI LOAN & BMI HEALTH CALCULATORS", style = MaterialTheme.typography.labelMedium, color = CyberCyan)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(value = loanAmount, onValueChange = { loanAmount = it }, label = { Text("Principal") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(value = loanRate, onValueChange = { loanRate = it }, label = { Text("Rate %") }, modifier = Modifier.weight(0.8f), singleLine = true)
                OutlinedTextField(value = loanMonths, onValueChange = { loanMonths = it }, label = { Text("Months") }, modifier = Modifier.weight(0.8f), singleLine = true)
            }
            val emi = remember(loanAmount, loanRate, loanMonths) {
                PowerToolsEngine.calculateEmi(
                    loanAmount.toDoubleOrNull() ?: 0.0,
                    loanRate.toDoubleOrNull() ?: 0.0,
                    loanMonths.toIntOrNull() ?: 12
                )
            }
            val compound = remember(loanAmount, loanRate, loanMonths) {
                PowerToolsEngine.calculateCompoundInterest(
                    loanAmount.toDoubleOrNull() ?: 0.0,
                    loanRate.toDoubleOrNull() ?: 0.0,
                    (loanMonths.toDoubleOrNull() ?: 12.0) / 12.0
                )
            }
            Spacer(Modifier.height(4.dp))
            Text("Monthly EMI: %.2f • Compound Value: %.2f".format(emi, compound), style = MaterialTheme.typography.bodyMedium, color = EmeraldOnline)

            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = weightKg, onValueChange = { weightKg = it }, label = { Text("Weight (kg)") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(value = heightM, onValueChange = { heightM = it }, label = { Text("Height (m)") }, modifier = Modifier.weight(1f), singleLine = true)
            }
            val (bmiVal, bmiLabel) = remember(weightKg, heightM) {
                PowerToolsEngine.calculateBmi(weightKg.toDoubleOrNull() ?: 0.0, heightM.toDoubleOrNull() ?: 0.0)
            }
            Text("BMI: %.2f (%s)".format(bmiVal, bmiLabel), style = MaterialTheme.typography.bodyMedium, color = CyberCyan)
        }

        // Dev, Crypto, Regex, Text & Password Toolkit
        AnisGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("DEV, CRYPTO, JSON, REGEX & TEXT STUDIO", style = MaterialTheme.typography.labelMedium, color = NeuralViolet)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = devInput,
                onValueChange = { devInput = it },
                label = { Text("Input Text / JSON / Base64") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth().testTag("dev_toolkit_input")
            )
            Spacer(Modifier.height(6.dp))
            val stats = remember(devInput) { PowerToolsEngine.analyzeText(devInput) }
            Text(
                "Stats: ${stats.words} words • ${stats.chars} chars • ${stats.sentences} sentences • ~${stats.readingSeconds}s read",
                style = MaterialTheme.typography.labelSmall,
                color = CyberCyan
            )
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = regexPattern,
                onValueChange = { regexPattern = it },
                label = { Text("Regex Pattern") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = { devOutput = PowerToolsEngine.base64Encode(devInput) }) { Text("B64 Enc") }
                OutlinedButton(onClick = { devOutput = PowerToolsEngine.base64Decode(devInput).getOrElse { "Invalid B64" } }) { Text("B64 Dec") }
                OutlinedButton(onClick = { devOutput = PowerToolsEngine.urlEncode(devInput) }) { Text("URL Enc") }
                OutlinedButton(onClick = { devOutput = PowerToolsEngine.urlDecode(devInput).getOrElse { "Invalid URL" } }) { Text("URL Dec") }
                OutlinedButton(onClick = { devOutput = PowerToolsEngine.hashText(devInput, "SHA-256") }) { Text("SHA-256") }
                OutlinedButton(onClick = { devOutput = PowerToolsEngine.hashText(devInput, "MD5") }) { Text("MD5") }
                OutlinedButton(onClick = { devOutput = PowerToolsEngine.prettyJson(devInput).getOrElse { "Invalid JSON: ${it.message}" } }) { Text("JSON Format") }
                OutlinedButton(onClick = {
                    devOutput = runCatching {
                        val matches = Regex(regexPattern).findAll(devInput).map { it.value }.toList()
                        "Matches (${matches.size}): ${matches.joinToString(", ")}"
                    }.getOrElse { "Regex error: ${it.message}" }
                }) { Text("Test Regex") }
                OutlinedButton(onClick = { devOutput = PowerToolsEngine.transformCase(devInput, "snake_case") }) { Text("snake_case") }
                OutlinedButton(onClick = { devOutput = PowerToolsEngine.transformCase(devInput, "camelCase") }) { Text("camelCase") }
                OutlinedButton(onClick = { devOutput = PowerToolsEngine.transformCase(devInput, "UPPER") }) { Text("UPPER") }
                OutlinedButton(onClick = { devOutput = PowerToolsEngine.transformCase(devInput, "Reverse") }) { Text("Reverse") }
                Button(onClick = {
                    val (pwd, bits) = PowerToolsEngine.generatePassword(18, true)
                    devOutput = "Password (${bits.toInt()} bits):\n$pwd"
                }) { Text("Gen Password") }
                Button(onClick = { devOutput = PowerToolsEngine.generateUuid() }) { Text("Gen UUID") }
            }
            if (devOutput.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(devOutput, style = MaterialTheme.typography.bodyMedium, color = EmeraldOnline)
                Spacer(Modifier.height(4.dp))
                OutlinedButton(onClick = { viewModel.copyText("Dev Output", devOutput) }) {
                    Text("Copy Output")
                }
            }
        }
    }
}
