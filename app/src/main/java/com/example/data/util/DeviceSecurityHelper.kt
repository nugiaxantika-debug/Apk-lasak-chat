package com.example.data.util

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.provider.Settings
import java.net.Inet4Address
import java.net.NetworkInterface
import java.security.MessageDigest
import java.util.Locale

object DeviceSecurityHelper {

    const val ADMIN_EMAIL = "nugiaxantika@gmail.com"
    const val DEFAULT_MAX_ACCOUNTS_PER_DEVICE = 4

    @SuppressLint("HardwareIds")
    fun getDeviceFingerprint(context: Context): String {
        val androidId = try {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID) ?: "unknown"
        } catch (_: Exception) {
            "unknown"
        }
        val raw = listOf(
            androidId,
            Build.BRAND,
            Build.MODEL,
            Build.DEVICE,
            Build.HARDWARE,
            Build.BOARD
        ).joinToString("|")
        return sha256(raw).take(48)
    }

    fun getDeviceModelLabel(): String {
        val brand = Build.BRAND.replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
        }
        return "$brand ${Build.MODEL}".trim().take(80)
    }

    fun getOsVersionLabel(): String = "Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})"

    fun getLocalIpAddress(): String {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val intf = interfaces.nextElement()
                if (!intf.isUp || intf.isLoopback) continue
                val addrs = intf.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (!addr.isLoopbackAddress && addr is Inet4Address) {
                        return addr.hostAddress ?: "0.0.0.0"
                    }
                }
            }
            "127.0.0.1"
        } catch (_: Exception) {
            "0.0.0.0"
        }
    }

    fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun generateUniqueUserId(uid: String): String {
        val code = sha256(uid).take(8).uppercase(Locale.US)
        return "LSC-$code"
    }

    fun generateAppealTicketNumber(): String {
        val stamp = (System.currentTimeMillis() % 100000L).toString().padStart(5, '0')
        val rand = ((100..999).random()).toString()
        return "LSC-$stamp-$rand"
    }
}
