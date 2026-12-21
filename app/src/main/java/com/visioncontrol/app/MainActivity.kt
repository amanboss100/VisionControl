package com.visioncontrol.app

import android.Manifest
import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.visioncontrol.app.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var fogPulseAnimator: ObjectAnimator? = null
    private var promptedOnce = false

    private val cameraLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { refreshUI() }

    private val notifLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupFogAnimation()

        binding.btnGrantCamera.setOnClickListener {
            cameraLauncher.launch(Manifest.permission.CAMERA)
        }

        binding.btnGrantOverlay.setOnClickListener {
            if (!Settings.canDrawOverlays(this)) {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
                startActivity(intent)
            } else {
                Toast.makeText(this, "Cursor overlay already allowed", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnOpenAccessibility.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        binding.btnCoreOrb.setOnClickListener {
            if (VisionForegroundService.isRunning) {
                stopService(Intent(this, VisionForegroundService::class.java))
                refreshUI(forceOff = true)
            } else {
                startCoreEngine()
            }
        }

        binding.btnIconCore.setOnClickListener { switchIcon(IconManager.AppIcon.CORE) }
        binding.btnIconNeon.setOnClickListener { switchIcon(IconManager.AppIcon.NEON) }
        binding.btnIconMinimal.setOnClickListener { switchIcon(IconManager.AppIcon.MINIMAL) }

        VisionAccessibilityService.onActionListener = { label ->
            runOnUiThread {
                binding.tvLastAction.text = "Action: $label"
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (!promptedOnce) {
            promptedOnce = true
            if (!hasCameraPermission()) {
                cameraLauncher.launch(Manifest.permission.CAMERA)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        refreshUI()
    }

    private fun startCoreEngine() {
        if (!hasCameraPermission()) {
            cameraLauncher.launch(Manifest.permission.CAMERA)
            return
        }
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Allow Cursor Overlay first", Toast.LENGTH_SHORT).show()
            startActivity(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
            )
            return
        }
        if (!VisionAccessibilityService.isConnected()) {
            Toast.makeText(this, "Enable VisionControl in Accessibility Settings", Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            return
        }

        ContextCompat.startForegroundService(this, Intent(this, VisionForegroundService::class.java))
        binding.root.postDelayed({ refreshUI() }, 250L)
    }

    private fun switchIcon(icon: IconManager.AppIcon) {
        IconManager.setIcon(this, icon)
        Toast.makeText(
            this,
            "App icon changed to ${icon.label}. Launcher updates in a few seconds.",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun hasCameraPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun setupFogAnimation() {
        val scaleX = PropertyValuesHolder.ofFloat("scaleX", 0.92f, 1.08f)
        val scaleY = PropertyValuesHolder.ofFloat("scaleY", 0.92f, 1.08f)
        val alpha = PropertyValuesHolder.ofFloat("alpha", 0.70f, 1.0f)
        fogPulseAnimator = ObjectAnimator.ofPropertyValuesHolder(binding.viewFogGlow, scaleX, scaleY, alpha).apply {
            duration = 1600L
            repeatMode = ObjectAnimator.REVERSE
            repeatCount = ObjectAnimator.INFINITE
            interpolator = AccelerateDecelerateInterpolator()
            start()
        }
    }

    private fun refreshUI(forceOff: Boolean = false) {
        val camOk = hasCameraPermission()
        val ovOk = Settings.canDrawOverlays(this)
        val accOk = VisionAccessibilityService.isConnected()
        val running = if (forceOff) false else VisionForegroundService.isRunning

        binding.tvPermSummary.text =
            "Camera: ${if (camOk) "OK" else "Needed"}  •  " +
                "Cursor: ${if (ovOk) "OK" else "Needed"}  •  " +
                "Access: ${if (accOk) "OK" else "Needed"}"

        if (running) {
            binding.viewFogGlow.setBackgroundResource(R.drawable.bg_fog_green)
            binding.btnCoreOrb.setBackgroundResource(R.drawable.bg_core_orb_on)
            binding.tvOrbLabel.text = "STOP"
            binding.tvOrbLabel.setTextColor(ContextCompat.getColor(this, R.color.neon_green))
            binding.tvEngineBadge.text = "LIVE"
            binding.tvEngineBadge.setTextColor(ContextCompat.getColor(this, R.color.neon_green))
            binding.tvEngineBadge.setBackgroundResource(R.drawable.bg_status_pill_on)
            binding.tvLastAction.text = "Action: ${VisionAccessibilityService.lastActionLabel}"
            fogPulseAnimator?.duration = 950L
        } else {
            binding.viewFogGlow.setBackgroundResource(R.drawable.bg_fog_red)
            binding.btnCoreOrb.setBackgroundResource(R.drawable.bg_core_orb_off)
            binding.tvOrbLabel.text = "START"
            binding.tvOrbLabel.setTextColor(ContextCompat.getColor(this, R.color.neon_red))
            binding.tvEngineBadge.text = "OFFLINE"
            binding.tvEngineBadge.setTextColor(ContextCompat.getColor(this, R.color.neon_red))
            binding.tvEngineBadge.setBackgroundResource(R.drawable.bg_status_pill_off)
            binding.tvLastAction.text = "Status: Idle"
            fogPulseAnimator?.duration = 1600L
        }
    }

    override fun onDestroy() {
        fogPulseAnimator?.cancel()
        super.onDestroy()
    }
}
