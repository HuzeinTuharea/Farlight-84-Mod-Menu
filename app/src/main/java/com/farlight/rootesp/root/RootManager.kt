package com.farlight.rootesp.root

import android.content.Context
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader

object RootManager {

    private const val DAEMON_TMP_CONFIG = "/data/local/tmp/farlight_offsets.json"
    private const val DAEMON_BIN_NAME = "libfarlight_esp_daemon.so"

    data class RootStatus(
        val isRooted: Boolean,
        val suVersion: String,
        val isKernelSu: Boolean
    )

    fun checkRoot(): RootStatus {
        return try {
            val idOut = execSu("id")
            val rooted = idOut.contains("uid=0")
            val verOut = execSu("su -v").trim().ifEmpty {
                execShell("su -v").trim()
            }
            val isKsu = verOut.contains("KernelSU", ignoreCase = true) ||
                File("/data/adb/ksu").exists() ||
                execSu("test -d /data/adb/ksu && echo KSU").contains("KSU")
            RootStatus(rooted, verOut.ifEmpty { if (rooted) "Root Granted" else "Denied" }, isKsu)
        } catch (e: Exception) {
            RootStatus(false, e.message ?: "Error", false)
        }
    }

    fun writeOffsetsConfig(json: String): Boolean {
        val escaped = json.replace("'", "'\"'\"'")
        val cmd = "printf '%s' '$escaped' > $DAEMON_TMP_CONFIG && chmod 644 $DAEMON_TMP_CONFIG"
        execSu(cmd)
        return true
    }

    fun startDaemon(context: Context): Boolean {
        stopDaemon()
        val nativeDir = context.applicationInfo.nativeLibraryDir
        val daemonFile = File(nativeDir, DAEMON_BIN_NAME)
        if (!daemonFile.exists()) {
            return false
        }
        val binPath = daemonFile.absolutePath
        val cmd = "chmod 755 '$binPath' 2>/dev/null; nohup '$binPath' --config '$DAEMON_TMP_CONFIG' >/dev/null 2>&1 &"
        execSu(cmd)
        return true
    }

    fun stopDaemon() {
        execSu("pkill -f $DAEMON_BIN_NAME 2>/dev/null || killall $DAEMON_BIN_NAME 2>/dev/null || true")
    }

    fun execSu(command: String): String {
        return try {
            val proc = ProcessBuilder("su", "-c", command)
                .redirectErrorStream(true)
                .start()
            val reader = BufferedReader(InputStreamReader(proc.inputStream))
            val sb = StringBuilder()
            var line: String?
            while (reader.readLine().also { line = it } != null) {
                sb.append(line).append('\n')
            }
            proc.waitFor()
            sb.toString()
        } catch (e: Exception) {
            ""
        }
    }

    private fun execShell(command: String): String {
        return try {
            val proc = ProcessBuilder("sh", "-c", command)
                .redirectErrorStream(true)
                .start()
            val out = proc.inputStream.bufferedReader().readText()
            proc.waitFor()
            out
        } catch (e: Exception) {
            ""
        }
    }
}
