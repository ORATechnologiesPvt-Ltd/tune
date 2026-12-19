package com.tune.app.actions

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraManager
import android.net.wifi.WifiManager
import android.os.Build
import android.provider.Settings
import com.tune.app.data.ActionResult
import com.tune.app.data.ActionStatus

class SettingsAction(private val context: Context) {
    private var torchOn = false

    fun wifi(state: String): ActionResult {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val panel = Intent(Settings.Panel.ACTION_WIFI).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(panel)
                ActionResult("WiFi settings khol raha hoon.", "Android 10+ me WiFi directly toggle nahi hota. WiFi panel khol diya.", ActionStatus.INFO)
            } else {
                @Suppress("DEPRECATION")
                val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
                @Suppress("DEPRECATION")
                val enable = when (state) { "on" -> true; "off" -> false; else -> !wm.isWifiEnabled }
                @Suppress("DEPRECATION")
                wm.isWifiEnabled = enable
                val msg = if (enable) "WiFi on kar diya." else "WiFi off kar diya."
                ActionResult(msg, msg, ActionStatus.SUCCESS)
            }
        } catch (e: Exception) {
            ActionResult("WiFi toggle nahi ho paya.", e.message ?: "Failed", ActionStatus.FAILED)
        }
    }

    fun bluetooth(state: String): ActionResult {
        return try {
            val mgr = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            val adapter = mgr?.adapter ?: @Suppress("DEPRECATION") BluetoothAdapter.getDefaultAdapter()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                ActionResult("Bluetooth settings khol raha hoon.", "Android 12+ me Bluetooth directly toggle nahi hota. Settings khol diya.", ActionStatus.INFO)
            } else {
                @Suppress("DEPRECATION")
                val enable = when (state) { "on" -> true; "off" -> false; else -> !(adapter?.isEnabled == true) }
                @Suppress("DEPRECATION")
                val ok = if (enable) adapter?.enable() == true else adapter?.disable() == true
                val msg = if (ok) (if (enable) "Bluetooth on kar diya." else "Bluetooth off kar diya.") else "Bluetooth toggle nahi ho paya."
                ActionResult(msg, msg, if (ok) ActionStatus.SUCCESS else ActionStatus.FAILED)
            }
        } catch (e: Exception) {
            try {
                context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                ActionResult("Bluetooth settings khol raha hoon.", "Bluetooth panel khol diya.", ActionStatus.INFO)
            } catch (e2: Exception) {
                ActionResult("Bluetooth toggle nahi ho paya.", e2.message ?: "Failed", ActionStatus.FAILED)
            }
        }
    }

    fun flashlight(state: String): ActionResult {
        return try {
            val cam = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val id = cam.cameraIdList.firstOrNull() ?: return ActionResult("Flashlight nahi mila.", "No camera found.", ActionStatus.FAILED)
            val wantOn = when (state) { "on" -> true; "off" -> false; else -> !torchOn }
            cam.setTorchMode(id, wantOn)
            torchOn = wantOn
            val msg = if (wantOn) "Flashlight on kar diya." else "Flashlight off kar diya."
            ActionResult(msg, msg, ActionStatus.SUCCESS)
        } catch (e: Exception) {
            ActionResult("Flashlight toggle nahi ho paya.", e.message ?: "Failed", ActionStatus.FAILED)
        }
    }
}
