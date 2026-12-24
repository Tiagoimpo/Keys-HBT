package com.keyshbt.app.settings.audio_midi

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject

enum class AudioRouteCategory(val label: String) {
    SPEAKER("Alto-falante do celular"),
    WIRED_HEADPHONES("Fone com fio / P2"),
    BLUETOOTH("Áudio Bluetooth"),
    AUDIO_INTERFACE("Placa de áudio / USB")
}

data class AudioRouteDevice(
    val id: Int,
    val name: String,
    val category: AudioRouteCategory,
    val address: String,
    val type: Int
) {
    val stableKey: String get() = "${category.name}|$address|$name"
}

object AudioDeviceRouter {
    private const val PREFS = "keys_hbt_audio_route_prefs"
    private const val KEY_SELECTED = "selected_route_key"
    private const val KEY_KNOWN = "known_routes_json"
    private const val KEY_AUTO_LOCK = "auto_reapply_known"

    fun listOutputDevices(context: Context): List<AudioRouteDevice> {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val devices = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        return devices.mapNotNull { info ->
            val category = when (info.type) {
                AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> AudioRouteCategory.SPEAKER
                AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                AudioDeviceInfo.TYPE_WIRED_HEADSET -> AudioRouteCategory.WIRED_HEADPHONES
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
                AudioDeviceInfo.TYPE_BLE_HEADSET,
                AudioDeviceInfo.TYPE_BLE_SPEAKER -> AudioRouteCategory.BLUETOOTH
                AudioDeviceInfo.TYPE_USB_DEVICE,
                AudioDeviceInfo.TYPE_USB_HEADSET,
                AudioDeviceInfo.TYPE_LINE_ANALOG,
                AudioDeviceInfo.TYPE_LINE_DIGITAL -> AudioRouteCategory.AUDIO_INTERFACE
                else -> null
            } ?: return@mapNotNull null

            val addr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.address.orEmpty() else ""
            val product = info.productName?.toString()?.takeIf { it.isNotBlank() } ?: category.label
            AudioRouteDevice(
                id = info.id,
                name = if (addr.isNotBlank()) "$product ($addr)" else product,
                category = category,
                address = addr,
                type = info.type
            )
        }.distinctBy { it.stableKey }
    }

    fun loadSelectedKey(context: Context): String? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_SELECTED, null)

    fun saveSelectedKey(context: Context, key: String?) {
        val ed = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        if (key == null) ed.remove(KEY_SELECTED) else ed.putString(KEY_SELECTED, key)
        ed.apply()
    }

    fun isAutoLockEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_AUTO_LOCK, true)

    fun setAutoLockEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_AUTO_LOCK, enabled).apply()
    }

    fun rememberKnownDevices(context: Context, list: List<AudioRouteDevice>) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val existing = loadKnownKeys(context).toMutableSet()
        val arr = JSONArray()
        list.forEach { existing.add(it.stableKey) }
        existing.forEach { k -> arr.put(JSONObject().put("key", k)) }
        prefs.edit().putString(KEY_KNOWN, arr.toString()).apply()
    }

    fun loadKnownKeys(context: Context): Set<String> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_KNOWN, null)
            ?: return emptySet()
        return runCatching {
            val arr = JSONArray(raw)
            buildSet {
                for (i in 0 until arr.length()) {
                    val k = arr.optJSONObject(i)?.optString("key").orEmpty()
                    if (k.isNotBlank()) add(k)
                }
            }
        }.getOrElse { emptySet() }
    }

    fun resolvePreferredDevice(context: Context, devices: List<AudioRouteDevice>): AudioRouteDevice? {
        if (devices.isEmpty()) return null
        val selectedKey = loadSelectedKey(context)
        if (selectedKey != null) {
            devices.firstOrNull { it.stableKey == selectedKey }?.let { return it }
        }
        return resolveRememberedRoute(context, devices)
    }

    fun resolveAutoPreferredDevice(context: Context, devices: List<AudioRouteDevice>): AudioRouteDevice? {
        if (devices.isEmpty()) return null
        return if (isAutoLockEnabled(context)) resolveRememberedRoute(context, devices)
        else resolvePreferredDevice(context, devices)
    }

    private fun resolveRememberedRoute(context: Context, devices: List<AudioRouteDevice>): AudioRouteDevice? {
        if (isAutoLockEnabled(context)) {
            val known = loadKnownKeys(context)
            devices.firstOrNull { it.category == AudioRouteCategory.AUDIO_INTERFACE && it.stableKey in known }?.let { return it }
            devices.firstOrNull { it.category == AudioRouteCategory.WIRED_HEADPHONES && it.stableKey in known }?.let { return it }
            devices.firstOrNull { it.category == AudioRouteCategory.BLUETOOTH && it.stableKey in known }?.let { return it }
        }
        return devices.firstOrNull { it.category == AudioRouteCategory.AUDIO_INTERFACE }
            ?: devices.firstOrNull { it.category == AudioRouteCategory.WIRED_HEADPHONES }
            ?: devices.firstOrNull { it.category == AudioRouteCategory.SPEAKER }
            ?: devices.first()
    }
}
