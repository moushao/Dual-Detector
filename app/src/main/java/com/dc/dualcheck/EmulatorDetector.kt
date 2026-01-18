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
        "x86", "goldfish", "ranchu", "vbox", "ldplayer", "leidian", "雷电"
    )
    
    private val EMULATOR_HARDWARE_KEYWORDS = setOf(
        "goldfish", "ranchu", "vbox86"
    )
    
    private val EMULATOR_MODEL_KEYWORDS = setOf(
        "sdk", "emulator", "google_sdk", "droid4x",
        "genymotion", "vbox86", "virtualbox", "ldplayer", "leidian", "雷电"
    )
    
    private val EMULATOR_PRODUCT_KEYWORDS = setOf(
        "sdk", "emulator", "google_sdk", "vbox86p",
        "genymotion", "sdk_google", "sdk_x86", "ldplayer", "leidian", "雷电"
    )
    
    private val EMULATOR_HARDWARE_PROP_KEYWORDS = setOf(
        "goldfish", "ranchu", "vbox"
    )
    
    // 模拟器品牌和制造商关键词
    private val EMULATOR_BRAND_KEYWORDS = setOf(
        "generic", "ldplayer", "leidian", "雷电", "nox", "bluestacks", "mumu", "夜神"
    )
    
    private val EMULATOR_MANUFACTURER_KEYWORDS = setOf(
        "unknown", "ldplayer", "leidian", "雷电", "nox", "bluestacks", "mumu", "夜神"
    )
    
    /**
     * 检测是否为模拟器
     * 
     * @return true 如果是模拟器，false 如果是真机
     */
    fun detect(): Boolean {
        // 记录所有检测值，便于调试
        logAllBuildInfo()
        
        return checkFingerprint() ||
                checkHardware() ||
                checkModel() ||
                checkProduct() ||
                checkQemuProperty() ||
                checkHardwareProperty() ||
                checkBrandAndManufacturer() ||
                checkArchitecture() ||
                checkProductModelProperty()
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
        val isEmulator = EMULATOR_BRAND_KEYWORDS.any { brand.contains(it) } ||
                EMULATOR_MANUFACTURER_KEYWORDS.any { manufacturer.contains(it) } ||
                (brand == "generic" && manufacturer == "unknown")
        if (isEmulator) {
            Log.d(TAG, "Emulator detected via BRAND/MANUFACTURER: $brand/$manufacturer")
        }
        return isEmulator
    }
    
    /**
     * 检测 CPU 架构
     * 大多数真机使用 ARM 架构，而模拟器通常使用 x86/x86_64
     */
    private fun checkArchitecture(): Boolean {
        val abis = Build.SUPPORTED_ABIS
        val isX86 = abis.any { it.contains("x86", ignoreCase = true) }
        // 如果只有 x86 架构，且没有 ARM 架构，很可能是模拟器
        // 但需要注意：某些真机也可能支持 x86（如 Intel Atom 芯片）
        val hasArm = abis.any { it.contains("arm", ignoreCase = true) }
        val isEmulator = isX86 && !hasArm
        if (isEmulator) {
            Log.d(TAG, "Emulator detected via ARCHITECTURE: ${abis.joinToString()}")
        }
        return isEmulator
    }
    
    /**
     * 根据当前应用实际使用的架构检测是否为模拟器
     * 
     * 如果当前架构是 x86/x86_64，且设备不支持 ARM 架构，则很可能是模拟器
     * 
     * @param currentArchitecture 当前应用实际使用的架构
     * @param supportedAbis 设备支持的所有架构列表
     * @return true 如果根据架构判断为模拟器
     */
    fun checkArchitectureByCurrent(currentArchitecture: String, supportedAbis: List<String>): Boolean {
        // 检查当前架构是否为 x86 系列
        val isCurrentX86 = currentArchitecture.contains("x86", ignoreCase = true)
        
        if (!isCurrentX86) {
            return false
        }
        
        // 检查设备是否支持 ARM 架构
        val hasArm = supportedAbis.any { it.contains("arm", ignoreCase = true) }
        
        // 如果当前使用 x86 架构，且设备不支持 ARM，很可能是模拟器
        val isEmulator = !hasArm
        
        if (isEmulator) {
            Log.d(TAG, "Emulator detected via CURRENT ARCHITECTURE: $currentArchitecture, Supported ABIs: ${supportedAbis.joinToString()}")
        }
        
        return isEmulator
    }
    
    /**
     * 检测 ro.product.model 系统属性
     * 某些模拟器会在这个属性中暴露身份
     */
    private fun checkProductModelProperty(): Boolean {
        return try {
            val productModel = getSystemProperty("ro.product.model").lowercase()
            val isEmulator = EMULATOR_MODEL_KEYWORDS.any { productModel.contains(it) }
            if (isEmulator) {
                Log.d(TAG, "Emulator detected via ro.product.model: $productModel")
            }
            isEmulator
        } catch (e: Exception) {
            Log.d(TAG, "Failed to read ro.product.model: ${e.message}")
            false
        }
    }
    
    /**
     * 记录所有 Build 信息，便于调试
     */
    private fun logAllBuildInfo() {
        Log.d(TAG, "=== Build Info Debug ===")
        Log.d(TAG, "FINGERPRINT: ${Build.FINGERPRINT}")
        Log.d(TAG, "HARDWARE: ${Build.HARDWARE}")
        Log.d(TAG, "MODEL: ${Build.MODEL}")
        Log.d(TAG, "PRODUCT: ${Build.PRODUCT}")
        Log.d(TAG, "BRAND: ${Build.BRAND}")
        Log.d(TAG, "MANUFACTURER: ${Build.MANUFACTURER}")
        Log.d(TAG, "DEVICE: ${Build.DEVICE}")
        Log.d(TAG, "BOARD: ${Build.BOARD}")
        Log.d(TAG, "SUPPORTED_ABIS: ${Build.SUPPORTED_ABIS.joinToString()}")
        try {
            Log.d(TAG, "ro.kernel.qemu: ${getSystemProperty("ro.kernel.qemu")}")
            Log.d(TAG, "ro.hardware: ${getSystemProperty("ro.hardware")}")
            Log.d(TAG, "ro.product.model: ${getSystemProperty("ro.product.model")}")
        } catch (e: Exception) {
            Log.d(TAG, "Failed to read some system properties: ${e.message}")
        }
        Log.d(TAG, "=======================")
    }
    
    /**
     * 获取所有检测项信息的拼接字符串
     * 用于在UI中显示，方便分析每个特征
     */
    fun getAllDetectionInfoString(): String {
        val builder = StringBuilder()
        builder.appendLine("=== 设备检测信息 ===")
        builder.appendLine("FINGERPRINT: ${Build.FINGERPRINT}")
        builder.appendLine("HARDWARE: ${Build.HARDWARE}")
        builder.appendLine("MODEL: ${Build.MODEL}")
        builder.appendLine("PRODUCT: ${Build.PRODUCT}")
        builder.appendLine("BRAND: ${Build.BRAND}")
        builder.appendLine("MANUFACTURER: ${Build.MANUFACTURER}")
        builder.appendLine("DEVICE: ${Build.DEVICE}")
        builder.appendLine("BOARD: ${Build.BOARD}")
        builder.appendLine("SUPPORTED_ABIS: ${Build.SUPPORTED_ABIS.joinToString(", ")}")
        
        // 系统属性
        try {
            builder.appendLine("ro.kernel.qemu: ${getSystemProperty("ro.kernel.qemu")}")
            builder.appendLine("ro.hardware: ${getSystemProperty("ro.hardware")}")
            builder.appendLine("ro.product.model: ${getSystemProperty("ro.product.model")}")
            builder.appendLine("ro.product.brand: ${getSystemProperty("ro.product.brand")}")
            builder.appendLine("ro.product.manufacturer: ${getSystemProperty("ro.product.manufacturer")}")
            builder.appendLine("ro.product.device: ${getSystemProperty("ro.product.device")}")
            builder.appendLine("ro.product.name: ${getSystemProperty("ro.product.name")}")
        } catch (e: Exception) {
            builder.appendLine("系统属性读取失败: ${e.message}")
        }
        
        builder.appendLine("===================")
        return builder.toString()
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

