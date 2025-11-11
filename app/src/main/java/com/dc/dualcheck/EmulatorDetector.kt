package com.dc.dualcheck

import android.os.Build
import android.util.Log
import java.io.BufferedReader
import java.io.InputStreamReader

/**
 * 模拟器检测工具类
 * 通过多种方式检测当前运行环境是否为模拟器
 */
internal object EmulatorDetector {
    private const val TAG = "EmulatorDetector"
    
    private val EMULATOR_FINGERPRINT_KEYWORDS = setOf(
        "generic", "unknown", "emulator", "sdk", "genymotion",
        "x86", "goldfish", "ranchu", "vbox"
    )
    
    private val EMULATOR_HARDWARE_KEYWORDS = setOf(
        "goldfish", "ranchu", "vbox86"
    )
    
    private val EMULATOR_MODEL_KEYWORDS = setOf(
        "sdk", "emulator", "google_sdk", "droid4x",
        "genymotion", "vbox86", "virtualbox"
    )
    
    private val EMULATOR_PRODUCT_KEYWORDS = setOf(
        "sdk", "emulator", "google_sdk", "vbox86p",
        "genymotion", "sdk_google", "sdk_x86"
    )
    
    private val EMULATOR_HARDWARE_PROP_KEYWORDS = setOf(
        "goldfish", "ranchu", "vbox"
    )
    
    /**
     * 检测是否为模拟器
     * 
     * @return true 如果是模拟器，false 如果是真机
     */
    fun detect(): Boolean {
        return checkFingerprint() ||
                checkHardware() ||
                checkModel() ||
                checkProduct() ||
                checkQemuProperty() ||
                checkHardwareProperty() ||
                checkBrandAndManufacturer()
    }
    
    private fun checkFingerprint(): Boolean {
        val fingerprint = Build.FINGERPRINT.lowercase()
        val isEmulator = EMULATOR_FINGERPRINT_KEYWORDS.any { fingerprint.contains(it) }
        if (isEmulator) {
            Log.d(TAG, "Emulator detected via FINGERPRINT: $fingerprint")
        }
        return isEmulator
    }
    
    private fun checkHardware(): Boolean {
        val hardware = Build.HARDWARE.lowercase()
        val isEmulator = EMULATOR_HARDWARE_KEYWORDS.any { hardware.contains(it) }
        if (isEmulator) {
            Log.d(TAG, "Emulator detected via HARDWARE: $hardware")
        }
        return isEmulator
    }
    
    private fun checkModel(): Boolean {
        val model = Build.MODEL.lowercase()
        val isEmulator = EMULATOR_MODEL_KEYWORDS.any { model.contains(it) }
        if (isEmulator) {
            Log.d(TAG, "Emulator detected via MODEL: $model")
        }
        return isEmulator
    }
    
    private fun checkProduct(): Boolean {
        val product = Build.PRODUCT.lowercase()
        val isEmulator = EMULATOR_PRODUCT_KEYWORDS.any { product.contains(it) }
        if (isEmulator) {
            Log.d(TAG, "Emulator detected via PRODUCT: $product")
        }
        return isEmulator
    }
    
    private fun checkQemuProperty(): Boolean {
        return try {
            val qemuProperty = getSystemProperty("ro.kernel.qemu")
            val isEmulator = qemuProperty == "1"
            if (isEmulator) {
                Log.d(TAG, "Emulator detected via ro.kernel.qemu: $qemuProperty")
            }
            isEmulator
        } catch (e: Exception) {
            Log.d(TAG, "Failed to read ro.kernel.qemu: ${e.message}")
            false
        }
    }
    
    private fun checkHardwareProperty(): Boolean {
        return try {
            val hardwareProperty = getSystemProperty("ro.hardware")
            val isEmulator = EMULATOR_HARDWARE_PROP_KEYWORDS.any { 
                hardwareProperty.contains(it) 
            }
            if (isEmulator) {
                Log.d(TAG, "Emulator detected via ro.hardware: $hardwareProperty")
            }
            isEmulator
        } catch (e: Exception) {
            Log.d(TAG, "Failed to read ro.hardware: ${e.message}")
            false
        }
    }
    
    private fun checkBrandAndManufacturer(): Boolean {
        val brand = Build.BRAND.lowercase()
        val manufacturer = Build.MANUFACTURER.lowercase()
        val isEmulator = (brand == "generic" && manufacturer == "unknown") ||
                (brand.contains("generic") && manufacturer.contains("unknown"))
        if (isEmulator) {
            Log.d(TAG, "Emulator detected via BRAND/MANUFACTURER: $brand/$manufacturer")
        }
        return isEmulator
    }
    
    /**
     * 获取系统属性值
     */
    private fun getSystemProperty(key: String): String {
        return try {
            val process = Runtime.getRuntime().exec("getprop $key")
            try {
                process.inputStream.bufferedReader().use { reader ->
                    reader.readLine() ?: ""
                }
            } finally {
                process.destroy()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get system property: $key", e)
            ""
        }
    }
}

