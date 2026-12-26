package com.rider.smartphoneaudit.feature.screens

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun BatteryChargingDiagnostics(context: Context) {
    var refresh by remember { mutableIntStateOf(0) }
    val battery = remember(refresh) {
        context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    }
    val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
    val percent = if (level >= 0 && scale > 0) "${(level * 100 / scale)}%" else "Unavailable"
    val status = when (battery?.getIntExtra(BatteryManager.EXTRA_STATUS, -1)) {
        BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
        BatteryManager.BATTERY_STATUS_FULL -> "Full"
        BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
        BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not charging"
        else -> "Unknown"
    }
    val health = when (battery?.getIntExtra(BatteryManager.EXTRA_HEALTH, -1)) {
        BatteryManager.BATTERY_HEALTH_GOOD -> "Reported good"
        BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat reported"
        BatteryManager.BATTERY_HEALTH_DEAD -> "Dead reported"
        BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over-voltage reported"
        BatteryManager.BATTERY_HEALTH_COLD -> "Cold reported"
        else -> "Unavailable"
    }
    val temp = battery?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
    val temperature = if (temp >= 0) String.format("%.1f °C", temp / 10f) else "Unavailable"
    val voltage = battery?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1)?.takeIf { it > 0 }?.let { "$it mV" } ?: "Unavailable"
    val source = when (battery?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)) {
        BatteryManager.BATTERY_PLUGGED_AC -> "AC"
        BatteryManager.BATTERY_PLUGGED_USB -> "USB"
        BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
        else -> "Battery / unplugged"
    }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Battery & charging test", style = MaterialTheme.typography.titleMedium)
            RiderAiTestGuide(
                "Battery ani charging",
                listOf(
                    "Battery level, status, health, temperature ani voltage readings paha.",
                    "Charger phone la connect kara; kahi seconds thamba ani Refresh readings dab.",
                    "Charging status ani source AC/USB/Wireless madhye badalto ka paha.",
                    "Charger disconnect kara, punha Refresh dab ani status discharge/unplugged hotoy ka paha."
                ),
                "Level badalto ka, charging status/source yogya update hotat ka, temperature warning tar nahi na.",
                "Android je values deto tech dakhavle jatat. Battery capacity, cycle count kiwa exact lifespan fabricate kele jat nahi."
            )
            Text("Charge: $percent · Status: $status")
            Text("Health: $health · Temperature: $temperature · Voltage: $voltage")
            Text("Power source: $source")
            Button(onClick = { refresh++ }, modifier = Modifier.fillMaxWidth()) { Text("Refresh readings") }
        }
    }
}
