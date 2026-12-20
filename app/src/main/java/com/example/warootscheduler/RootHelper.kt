package com.example.warootscheduler

import java.io.DataOutputStream

object RootHelper {

    fun isRootAvailable(): Boolean {
        return try {
            val process = Runtime.getRuntime().exec(arrayOf("su", "-c", "id"))
            val output = process.inputStream.bufferedReader().readText()
            process.waitFor()
            output.contains("uid=0")
        } catch (_: Exception) {
            false
        }
    }

    fun runSuCommand(command: String): Boolean {
        return try {
            val process = Runtime.getRuntime().exec("su")
            DataOutputStream(process.outputStream).use { os ->
                os.writeBytes("$command\n")
                os.writeBytes("exit\n")
                os.flush()
            }
            process.waitFor() == 0
        } catch (_: Exception) {
            false
        }
    }

    fun wakeDevice(pin: String? = null) {
        runSuCommand("input keyevent KEYCODE_WAKEUP")
        Thread.sleep(500)
        runSuCommand("wm dismiss-keyguard")
        if (!pin.isNullOrBlank()) {
            // Swipe up to open PIN pad on locked screens
            runSuCommand("input swipe 540 1800 540 600 300")
            Thread.sleep(600)
            // Keep only digits for safety against shell injection
            val safePin = pin.filter { it.isDigit() }
            if (safePin.isNotEmpty()) {
                runSuCommand("input text $safePin")
                Thread.sleep(250)
                runSuCommand("input keyevent 66")
                Thread.sleep(900)
            }
        }
    }
}
