package com.example

import com.example.brain.OfflineAction
import com.example.brain.OfflineCommandEngine
import com.example.core.AnisLanguage
import com.example.core.GeminiSpeedTier
import com.example.core.PluginRegistry
import com.example.core.PowerToolsEngine
import com.example.core.ScientificCalculator
import com.example.core.SensitiveDataGuard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `scientific calculator evaluates expressions and handles errors`() {
        assertEquals(20.0, ScientificCalculator.evaluate("sqrt(144) + 2^3").getOrThrow(), 1e-6)
        assertEquals(1.0, ScientificCalculator.evaluate("sin(90)").getOrThrow(), 1e-6)
        assertEquals(2.0, ScientificCalculator.evaluate("log(100)").getOrThrow(), 1e-6)
        assertEquals("20", ScientificCalculator.formatResult(20.0))
        assertTrue(ScientificCalculator.evaluate("10 / 0").isFailure)
        assertTrue(ScientificCalculator.evaluate("").isFailure)
    }

    @Test
    fun `offline command engine preserves jarvis commands and handles instant power tools`() {
        val launch = OfflineCommandEngine.parseCommand("Hey Jarvis, YouTube kholo", AnisLanguage.HINDI)
        assertTrue(launch is OfflineAction.LaunchApp)
        assertEquals("YouTube", (launch as OfflineAction.LaunchApp).appQuery)

        val anisCalc = OfflineCommandEngine.parseCommand("Hey Anis, calculate (15 + 5) * 3", AnisLanguage.ENGLISH)
        assertTrue(anisCalc is OfflineAction.ReplyOnly)
        assertTrue((anisCalc as OfflineAction.ReplyOnly).text.contains("60"))

        val torchOn = OfflineCommandEngine.parseCommand("torch chalao", AnisLanguage.HINDI)
        assertTrue(torchOn is OfflineAction.ToggleFlashlight)
        assertTrue((torchOn as OfflineAction.ToggleFlashlight).turnOn)

        val alarm = OfflineCommandEngine.parseCommand("set alarm for 06:45", AnisLanguage.ENGLISH)
        assertTrue(alarm is OfflineAction.SetAlarm)
        assertEquals(6, (alarm as OfflineAction.SetAlarm).hour)
        assertEquals(45, alarm.minute)

        val timer = OfflineCommandEngine.parseCommand("set timer for 5 minutes", AnisLanguage.ENGLISH)
        assertTrue(timer is OfflineAction.SetTimer)
        assertEquals(300, (timer as OfflineAction.SetTimer).seconds)

        val call = OfflineCommandEngine.parseCommand("call Mom", AnisLanguage.ENGLISH)
        assertTrue(call is OfflineAction.ConfirmCall)
        assertEquals("Mom", (call as OfflineAction.ConfirmCall).target)

        val memory = OfflineCommandEngine.parseCommand("remember that my exam is on Monday", AnisLanguage.ENGLISH)
        assertTrue(memory is OfflineAction.AddMemory)
        assertEquals("my exam is on Monday", (memory as OfflineAction.AddMemory).content)

        val assameseGreeting = OfflineCommandEngine.parseCommand("Hey Anis", AnisLanguage.ASSAMESE)
        assertNotNull(assameseGreeting)

        // New <1ms Power Tool commands
        val convert = OfflineCommandEngine.parseCommand("convert 10 km to m", AnisLanguage.ENGLISH)
        assertTrue(convert is OfflineAction.ReplyOnly)
        assertTrue((convert as OfflineAction.ReplyOnly).text.contains("10000"))

        val emi = OfflineCommandEngine.parseCommand("emi 100000 12 12", AnisLanguage.ENGLISH)
        assertTrue(emi is OfflineAction.ReplyOnly)
        assertTrue((emi as OfflineAction.ReplyOnly).text.contains("EMI"))

        val hex = OfflineCommandEngine.parseCommand("hex 255", AnisLanguage.ENGLISH)
        assertTrue(hex is OfflineAction.ReplyOnly)
        assertTrue((hex as OfflineAction.ReplyOnly).text.contains("0xFF"))

        val morse = OfflineCommandEngine.parseCommand("morse SOS", AnisLanguage.ENGLISH)
        assertTrue(morse is OfflineAction.ReplyOnly)
        assertTrue((morse as OfflineAction.ReplyOnly).text.contains("... --- ..."))

        val openTools = OfflineCommandEngine.parseCommand("open tools", AnisLanguage.ENGLISH)
        assertTrue(openTools is OfflineAction.NavigateScreen)
        assertEquals("tools", (openTools as OfflineAction.NavigateScreen).route)
    }

    @Test
    fun `sensitive data guard blocks credentials and allows normal facts`() {
        assertTrue(SensitiveDataGuard.containsSensitiveSecret("My bank password is 1234"))
        assertTrue(SensitiveDataGuard.containsSensitiveSecret("Remember OTP 482910"))
        assertTrue(SensitiveDataGuard.containsSensitiveSecret("Save my API key sk-123"))
        assertFalse(SensitiveDataGuard.containsSensitiveSecret("My exam schedule starts Monday at 9 AM"))
        assertFalse(SensitiveDataGuard.containsSensitiveSecret("Favorite programming language is Kotlin"))
    }

    @Test
    fun `plugin registry manages 14 built-in and custom skills`() {
        val registry = PluginRegistry()
        assertEquals(14, registry.listPlugins().size)
        assertTrue(registry.isPluginEnabled("core_voice"))
        assertTrue(registry.isPluginEnabled("core_gemini"))

        registry.togglePlugin("core_voice")
        assertFalse(registry.isPluginEnabled("core_voice"))

        val updated = registry.registerCustomSkill("Exam Prep Tutor", "Quizzes on OS and DBMS", "Learning")
        assertEquals(15, updated.size)
        assertTrue(updated.any { !it.isBuiltIn && it.name == "Exam Prep Tutor" })
    }

    @Test
    fun `power tools engine computes conversions, hashes, passwords, bases, and catalog`() {
        assertEquals(212.0, PowerToolsEngine.convertUnit(100.0, "c", "f").getOrThrow(), 1e-4)
        assertEquals(1024.0, PowerToolsEngine.convertUnit(1.0, "gb", "mb").getOrThrow(), 1e-4)

        val bmi = PowerToolsEngine.calculateBmi(70.0, 1.75)
        assertEquals("Normal", bmi.second)

        val sha = PowerToolsEngine.hashText("ANIS", "SHA-256")
        assertEquals(64, sha.length)

        val (pass, entropy) = PowerToolsEngine.generatePassword(20, true)
        assertEquals(20, pass.length)
        assertTrue(entropy > 80.0)

        val bases = PowerToolsEngine.convertBase("255", 10)
        assertEquals("0xFF", bases["HEX"])
        assertEquals("11111111", bases["BIN"])

        assertEquals("... --- ...", PowerToolsEngine.toMorse("SOS"))
        assertTrue(PowerToolsEngine.featureCatalog.size >= 55)
        assertEquals(0, GeminiSpeedTier.TURBO_INSTANT.thinkingBudget)
    }
}
