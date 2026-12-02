package com.farlight.rootesp

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.farlight.rootesp.root.RootManager
import com.farlight.rootesp.service.EspOverlayService
import java.io.File
import kotlin.concurrent.thread

class MainActivity : AppCompatActivity() {

    private lateinit var rootStatusText: TextView
    private lateinit var overlayStatusText: TextView
    private lateinit var daemonStatusText: TextView
    private lateinit var demoCheckbox: CheckBox

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#0E1015"))
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(28), dp(20), dp(28))
        }

        val title = TextView(this).apply {
            text = "FARLIGHT 84 ROOT ESP"
            textSize = 22f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
        }
        val subtitle = TextView(this).apply {
            text = "KernelSU External Read-Only Overlay • Visual ESP Only"
            textSize = 13f
            setTextColor(Color.parseColor("#EF5350"))
            setPadding(0, dp(4), 0, dp(18))
        }

        val statusCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = cardBg()
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }

        rootStatusText = TextView(this).apply {
            text = "Root (KernelSU): Memeriksa..."
            textSize = 14f
            setTextColor(Color.WHITE)
            setPadding(0, 0, 0, dp(6))
        }
        overlayStatusText = TextView(this).apply {
            text = "Izin Overlay: Memeriksa..."
            textSize = 14f
            setTextColor(Color.WHITE)
            setPadding(0, 0, 0, dp(6))
        }
        daemonStatusText = TextView(this).apply {
            text = "Native ARM64 Daemon: Memeriksa..."
            textSize = 14f
            setTextColor(Color.WHITE)
        }

        statusCard.addView(rootStatusText)
        statusCard.addView(overlayStatusText)
        statusCard.addView(daemonStatusText)

        demoCheckbox = CheckBox(this).apply {
            text = "Aktifkan Demo Preview Mode (uji visual ESP tanpa masuk match)"
            setTextColor(Color.parseColor("#CFD8DC"))
            textSize = 13f
            isChecked = false
            setPadding(0, dp(14), 0, dp(14))
        }

        val btnStart = makeButton("START ESP OVERLAY", "#C62828") {
            if (!Settings.canDrawOverlays(this)) {
                requestOverlayPermission()
                return@makeButton
            }
            val intent = Intent(this, EspOverlayService::class.java).apply {
                action = EspOverlayService.ACTION_START
                putExtra(EspOverlayService.EXTRA_DEMO_MODE, demoCheckbox.isChecked)
            }
            ContextCompat.startForegroundService(this, intent)
            Toast.makeText(this, "ESP Overlay dijalankan", Toast.LENGTH_SHORT).show()
        }

        val btnStop = makeButton("STOP ESP OVERLAY", "#263238") {
            stopService(Intent(this, EspOverlayService::class.java))
            RootManager.stopDaemon()
            Toast.makeText(this, "ESP Overlay dihentikan", Toast.LENGTH_SHORT).show()
        }

        val btnPerm = makeButton("GRANT OVERLAY PERMISSION", "#37474F") {
            requestOverlayPermission()
        }

        val btnCheck = makeButton("REFRESH ROOT / KSU STATUS", "#1E2433") {
            refreshStatus()
        }

        val infoCard = TextView(this).apply {
            background = cardBg()
            setPadding(dp(16), dp(14), dp(16), dp(14))
            setTextColor(Color.parseColor("#B0BEC5"))
            textSize = 12.5f
            text = """
                CATATAN PENTING (REALISTIS):
                1. Aplikasi ini hanya membawa fitur ESP (tanpa Aimbot / patch memori).
                2. Daemon membaca memori secara eksternal via process_vm_readv (read-only) dengan izin root KernelSU.
                3. Offset GWorld & GNames libUE4.so berubah setiap update patch Farlight 84. Setelah dump offset terbaru (via UE4Dumper / GameGuardian), masukkan langsung di tab OFFSETS pada floating menu tanpa perlu rebuild APK.
                4. Gunakan 'Demo Preview Mode' terlebih dahulu untuk memastikan overlay dan HUD berjalan lancar di HP kamu.
            """.trimIndent()
        }

        container.addView(title)
        container.addView(subtitle)
        container.addView(statusCard)
        container.addView(demoCheckbox)
        container.addView(btnStart)
        container.addView(btnStop)
        container.addView(btnPerm)
        container.addView(btnCheck)
        container.addView(infoCard)

        scroll.addView(container)
        setContentView(scroll)

        refreshStatus()
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    private fun refreshStatus() {
        val canOverlay = Settings.canDrawOverlays(this)
        overlayStatusText.text = if (canOverlay) {
            "Izin Overlay: AKTIF ✓"
        } else {
            "Izin Overlay: BELUM AKTIF ✗"
        }
        overlayStatusText.setTextColor(if (canOverlay) Color.parseColor("#00E676") else Color.parseColor("#FF5252"))

        val daemonBin = File(applicationInfo.nativeLibraryDir, "libfarlight_esp_daemon.so")
        daemonStatusText.text = if (daemonBin.exists()) {
            "Native ARM64 Daemon: SIAP (${daemonBin.length() / 1024} KB) ✓"
        } else {
            "Native ARM64 Daemon: TIDAK DITEMUKAN ✗"
        }
        daemonStatusText.setTextColor(if (daemonBin.exists()) Color.parseColor("#00E676") else Color.parseColor("#FF5252"))

        thread {
            val status = RootManager.checkRoot()
            runOnUiThread {
                val tag = if (status.isKernelSu) "KernelSU" else "Root"
                rootStatusText.text = if (status.isRooted) {
                    "$tag: TERDETEKSI (${status.suVersion}) ✓"
                } else {
                    "Root (KernelSU): BELUM DIIZINKAN — berikan akses di Manager KernelSU ✗"
                }
                rootStatusText.setTextColor(
                    if (status.isRooted) Color.parseColor("#00E676") else Color.parseColor("#FF5252")
                )
            }
        }
    }

    private fun requestOverlayPermission() {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName")
        )
        startActivity(intent)
    }

    private fun makeButton(label: String, colorHex: String, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            setTextColor(Color.WHITE)
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(Color.parseColor(colorHex))
                cornerRadius = dp(10).toFloat()
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(48)
            ).apply { bottomMargin = dp(10) }
            setOnClickListener { onClick() }
        }
    }

    private fun cardBg(): GradientDrawable {
        return GradientDrawable().apply {
            setColor(Color.parseColor("#161A24"))
            cornerRadius = dp(12).toFloat()
            setStroke(2, Color.parseColor("#262D3D"))
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
