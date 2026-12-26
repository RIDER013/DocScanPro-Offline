package com.rider.smartphoneaudit.feature.screens

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import android.util.DisplayMetrics
import android.view.WindowManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.rider.smartphoneaudit.R

@Composable
fun DeviceIntelligencePanel(context: Context) {
    val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val memory = remember { ActivityManager.MemoryInfo().also { activityManager.getMemoryInfo(it) } }
    val storage = remember { StatFs(Environment.getDataDirectory().path) }
    val metrics = remember {
        DisplayMetrics().also {
            (context.getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay.getRealMetrics(it)
        }
    }
    val refreshRate = remember { (context.getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay.refreshRate }
    val battery = remember { context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) }
    val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
    val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
    val charge = if (level >= 0 && scale > 0) String.format("%d%%", (level * 100f / scale).toInt()) else stringResource(R.string.value_unavailable)
    val batteryStatus = when (battery?.getIntExtra(BatteryManager.EXTRA_STATUS, -1)) {
        BatteryManager.BATTERY_STATUS_CHARGING -> stringResource(R.string.battery_charging)
        BatteryManager.BATTERY_STATUS_FULL -> stringResource(R.string.battery_full)
        BatteryManager.BATTERY_STATUS_DISCHARGING -> stringResource(R.string.battery_discharging)
        BatteryManager.BATTERY_STATUS_NOT_CHARGING -> stringResource(R.string.battery_not_charging)
        else -> stringResource(R.string.value_unavailable)
    }
    val batteryHealth = when (battery?.getIntExtra(BatteryManager.EXTRA_HEALTH, -1)) {
        BatteryManager.BATTERY_HEALTH_GOOD -> stringResource(R.string.battery_health_good)
        BatteryManager.BATTERY_HEALTH_OVERHEAT -> stringResource(R.string.battery_health_overheat)
        BatteryManager.BATTERY_HEALTH_DEAD -> stringResource(R.string.battery_health_dead)
        BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> stringResource(R.string.battery_health_over_voltage)
        BatteryManager.BATTERY_HEALTH_COLD -> stringResource(R.string.battery_health_cold)
        else -> stringResource(R.string.value_unavailable)
    }
    val temperatureValue = battery?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
    val temperature = if (temperatureValue >= 0) String.format("%.1f °C", temperatureValue / 10f) else stringResource(R.string.value_unavailable)
    val voltageValue = battery?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1) ?: -1
    val voltage = if (voltageValue >= 0) voltageValue.toString() + " mV" else stringResource(R.string.value_unavailable)
    val cycles = if (Build.VERSION.SDK_INT >= 34) {
        val count = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CYCLE_COUNT)
        if (count >= 0) count.toString() else stringResource(R.string.value_unavailable)
    } else stringResource(R.string.value_unavailable)
    val chargingSource = when (battery?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)) {
        BatteryManager.BATTERY_PLUGGED_AC -> stringResource(R.string.charge_source_ac)
        BatteryManager.BATTERY_PLUGGED_USB -> stringResource(R.string.charge_source_usb)
        BatteryManager.BATTERY_PLUGGED_WIRELESS -> stringResource(R.string.charge_source_wireless)
        else -> stringResource(R.string.charge_source_battery)
    }
    val thermal = if (Build.VERSION.SDK_INT >= 29) {
        val power = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        when (power.currentThermalStatus) {
            PowerManager.THERMAL_STATUS_NONE -> stringResource(R.string.thermal_none)
            PowerManager.THERMAL_STATUS_LIGHT -> stringResource(R.string.thermal_light)
            PowerManager.THERMAL_STATUS_MODERATE -> stringResource(R.string.thermal_moderate)
            PowerManager.THERMAL_STATUS_SEVERE -> stringResource(R.string.thermal_severe)
            PowerManager.THERMAL_STATUS_CRITICAL -> stringResource(R.string.thermal_critical)
            PowerManager.THERMAL_STATUS_EMERGENCY -> stringResource(R.string.thermal_emergency)
            else -> stringResource(R.string.value_unavailable)
        }
    } else stringResource(R.string.value_unavailable)
    val sensorNames = remember {
        (context.getSystemService(Context.SENSOR_SERVICE) as SensorManager).getSensorList(Sensor.TYPE_ALL).map { it.name }.distinct()
    }
    val cameraNames = remember {
        try {
            val manager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            manager.cameraIdList.map { id ->
                when (manager.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING)) {
                    CameraCharacteristics.LENS_FACING_FRONT -> context.getString(R.string.camera_front)
                    CameraCharacteristics.LENS_FACING_BACK -> context.getString(R.string.camera_rear)
                    CameraCharacteristics.LENS_FACING_EXTERNAL -> context.getString(R.string.camera_external)
                    else -> context.getString(R.string.camera_other)
                }
            }
        } catch (_: Exception) { emptyList() }
    }
    val connectivity = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val capabilities = connectivity.activeNetwork?.let { connectivity.getNetworkCapabilities(it) }
    val network = when {
        capabilities == null -> stringResource(R.string.network_none)
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> stringResource(R.string.network_wifi)
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> stringResource(R.string.network_cellular)
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> stringResource(R.string.network_ethernet)
        else -> stringResource(R.string.network_other)
    }
    val packageManager = context.packageManager
    val cameraPermission = ContextCompat.checkSelfPermission(context, android.Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    val microphonePermission = ContextCompat.checkSelfPermission(context, android.Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.device_intelligence), style = MaterialTheme.typography.titleLarge)
        IntelligenceCard(stringResource(R.string.device_identity), Build.MANUFACTURER + " " + Build.BRAND + " " + Build.MODEL)
        IntelligenceCard(stringResource(R.string.os_build), stringResource(R.string.os_build_body, Build.DISPLAY, Build.VERSION.RELEASE, Build.VERSION.SDK_INT, Build.VERSION.SECURITY_PATCH))
        IntelligenceCard(stringResource(R.string.cpu_memory), stringResource(R.string.cpu_memory_body, Build.SUPPORTED_ABIS.joinToString(), Runtime.getRuntime().availableProcessors(), formatStorage(memory.totalMem), formatStorage(memory.availMem)))
        IntelligenceCard(stringResource(R.string.storage), stringResource(R.string.storage_body, formatStorage(storage.totalBytes), formatStorage(storage.availableBytes)))
        IntelligenceCard(stringResource(R.string.display), stringResource(R.string.display_body, metrics.widthPixels, metrics.heightPixels, metrics.density, refreshRate))
        IntelligenceCard(stringResource(R.string.battery), stringResource(R.string.battery_body, charge, batteryStatus, batteryHealth, temperature, voltage, cycles))
        IntelligenceCard(stringResource(R.string.thermal_status), stringResource(R.string.thermal_body, thermal))
        IntelligenceCard(stringResource(R.string.charging_source), chargingSource)
        IntelligenceCard(stringResource(R.string.connectivity), stringResource(R.string.connectivity_body,
            if (packageManager.hasSystemFeature(PackageManager.FEATURE_WIFI)) stringResource(R.string.feature_available) else stringResource(R.string.feature_unavailable),
            if (packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH)) stringResource(R.string.feature_available) else stringResource(R.string.feature_unavailable),
            network))
        IntelligenceCard(stringResource(R.string.sensor_inventory), stringResource(R.string.sensor_inventory_body, sensorNames.size, sensorNames.take(12).joinToString().ifBlank { stringResource(R.string.value_unavailable) }))
        IntelligenceCard(stringResource(R.string.camera_inventory), stringResource(R.string.camera_inventory_body, cameraNames.size, cameraNames.joinToString().ifBlank { stringResource(R.string.value_unavailable) }))
        IntelligenceCard(stringResource(R.string.permission_status), stringResource(R.string.permission_status_body,
            if (cameraPermission) stringResource(R.string.permission_granted) else stringResource(R.string.permission_not_granted),
            if (microphonePermission) stringResource(R.string.permission_granted) else stringResource(R.string.permission_not_granted)))
        Text(stringResource(R.string.device_intelligence_limitations), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun IntelligenceCard(title: String, body: String) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(body, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

private fun formatStorage(bytes: Long): String =
    String.format("%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
