package com.dc.dualcheck

import android.os.Build
import android.os.Process
import android.util.Log
import java.io.File
import java.io.FileOutputStream
import java.lang.reflect.Field
import java.nio.file.Files
import java.nio.file.Paths

/**
 * 多开检测工具类
 * 包含系统级和用户级多开检测方法
 */
object DualAppDetector {
    private const val TAG = "DualAppDetector"
    private var isNativeLibLoaded = false

    init {
        try {
            System.loadLibrary("native-lib")
            isNativeLibLoaded = true
            Log.d(TAG, "Native library loaded successfully")
        } catch (e: UnsatisfiedLinkError) {
            isNativeLibLoaded = false
            Log.e(TAG, "Failed to load native library: ${e.message}", e)
        } catch (e: Exception) {
            isNativeLibLoaded = false
            Log.e(TAG, "Unexpected error loading native library: ${e.message}", e)
        }
    }

    /**
     * 检测系统级多开
     *
     * 按照反编译后的原始逻辑实现：
     * - uid / 100000
     * - 如果结果 != 0，返回 true（检测到多开）
     * - 如果结果 == 0，返回 false（正常）
     *
     * 注意：此逻辑与常规理解可能相反，但按照原始代码实现
     *
     * @return true 如果检测到多开环境，false 否则
     */
    fun isSysDualApp(): Boolean {
        getUserId()
        val reUserid = getUserIdByReflect()
        Log.e("reUserid", reUserid.toString())
        val pid = Process.myPid()
        Log.e("PID", pid.toString())
        val result = (Process.myPid() / 0x186a0) as Int
        return reUserid != 0
    }

    fun getUserIdByReflect(): Int {
        return try {
            val cls = Class.forName("android.os.UserHandle")
            val method = cls.getDeclaredMethod("getUserId", Int::class.javaPrimitiveType)
            method.invoke(null, Process.myUid()) as Int
        } catch (e: Exception) {
            Process.myUid() / 100000
        }
    }

    fun getUserId(): Map<String, Int> {
        val uid = Process.myUid()
        val results = mutableMapOf<String, Int>()
        val userId = uid / 100000
        results["计算(uid/100000)"] = userId
        return results
    }

    /**
     * 检测用户级多开 - Java实现
     * 通过检查路径中是否存在".."来判断
     *
     * 原理：多开环境可能会放宽 dataDir 父目录的权限，使其可读
     */
    fun isDualApp(path: String): Boolean {
        val file = File("$path${File.separator}..")
        return file.canRead()
    }

    /**
     * 检测用户级多开 - EX实现（Android 8.0+）
     * 通过文件描述符和符号链接来检测
     */
    @androidx.annotation.RequiresApi(Build.VERSION_CODES.O)
    fun isDualAppEx(path: String): Boolean {
        return try {
            val fileName = "wtf_jack"
            val filePath = "$path${File.separator}$fileName"

            val fos = FileOutputStream(filePath)
            val fd = fos.fd

            val field: Field = fd.javaClass.getDeclaredField("descriptor")
            field.isAccessible = true
            val descriptor = field.get(fd) as Int

            val symlinkPath = String.format("/proc/self/fd/%d", descriptor)
            val symlink = Paths.get(symlinkPath)
            val realPath = Files.readSymbolicLink(symlink)
            val absolutePath = realPath.toFile().absolutePath

            val lastIndex = absolutePath.lastIndexOf(File.separator)
            val lastPart = absolutePath.substring(lastIndex)
            val expected = "${File.separator}$fileName"

            if (lastPart != expected) {
                return true
            }

            val replacedPath = absolutePath.replace(fileName, "..")
            Log.d(TAG, "isDualAppEx: $replacedPath")
            val file = File(replacedPath)
            file.canRead()
        } catch (e: Exception) {
            e.printStackTrace()
            true
        }
    }

    /**
     * Native方法：检测用户级多开
     *
     * 通过包装类调用原始 SO 文件中的 JNI 函数
     * JNI 函数名：Java_cn_hprotect_checksandbox_MainActivity_isDualAppNative
     */
    fun isDualAppNative(path: String): Boolean {
        if (!isNativeLibLoaded) {
            return false
        }
        return try {
            // 通过包装类调用原始 SO 文件中的 native 方法
            cn.hprotect.checksandbox.MainActivity.isDualAppNative(path)
        } catch (e: UnsatisfiedLinkError) {
            Log.e(TAG, "Native method not found: ${e.message}", e)
            false
        } catch (e: Exception) {
            Log.e(TAG, "Error calling native method: ${e.message}", e)
            false
        }
    }

    fun isNativeLibAvailable(): Boolean = isNativeLibLoaded

    /**
     * 设备信息数据类
     */
    data class DeviceInfo(
        val isEmulator: Boolean,
        val deviceType: String, // "真机" 或 "模拟器"
        val manufacturer: String,
        val brand: String,
        val model: String,
        val hardware: String,
        val device: String,
        val product: String,
        val board: String,
        val fingerprint: String,
        val androidVersion: String,
        val sdkInt: Int,
        val supportedAbis: List<String> // 设备支持的所有 ABI 架构（按优先级排序，第一个为主架构）
    )

    /**
     * 检测当前运行环境是真机还是模拟器
     * 如果是真机，返回详细的设备信息
     *
     * 检测方法：
     * 1. 检查 Build.FINGERPRINT 是否包含模拟器特征
     * 2. 检查 Build.HARDWARE 是否为模拟器硬件
     * 3. 检查 Build.MODEL 是否为模拟器型号
     * 4. 检查系统属性 ro.kernel.qemu
     * 5. 检查系统属性 ro.hardware
     *
     * @return DeviceInfo 包含设备类型和详细信息
     */
    fun detectDeviceEnvironment(): DeviceInfo {
        val isEmulator = checkIsEmulator()
        val deviceType = if (isEmulator) "模拟器" else "真机"

        // 获取设备架构信息
        val supportedAbis = Build.SUPPORTED_ABIS.toList()
        val primaryAbi = if (supportedAbis.isNotEmpty()) supportedAbis[0] else "未知"

        Log.d(TAG, "设备架构信息 - 主架构: $primaryAbi, 所有架构: $supportedAbis")

        return DeviceInfo(
            isEmulator = isEmulator,
            deviceType = deviceType,
            manufacturer = Build.MANUFACTURER,
            brand = Build.BRAND,
            model = Build.MODEL,
            hardware = Build.HARDWARE,
            device = Build.DEVICE,
            product = Build.PRODUCT,
            board = Build.BOARD,
            fingerprint = Build.FINGERPRINT,
            androidVersion = Build.VERSION.RELEASE,
            sdkInt = Build.VERSION.SDK_INT,
            supportedAbis = supportedAbis
        )
    }

    /**
     * 检查是否为模拟器
     *
     * @return true 如果是模拟器，false 如果是真机
     */
    private fun checkIsEmulator(): Boolean {
        // 方法1：检查 FINGERPRINT
        val fingerprint = Build.FINGERPRINT.lowercase()
        if (fingerprint.contains("generic") ||
            fingerprint.contains("unknown") ||
            fingerprint.contains("emulator") ||
            fingerprint.contains("sdk") ||
            fingerprint.contains("genymotion") ||
            fingerprint.contains("x86") ||
            fingerprint.contains("goldfish") ||
            fingerprint.contains("ranchu") ||
            fingerprint.contains("vbox")
        ) {
            Log.d(TAG, "检测到模拟器特征（FINGERPRINT）: $fingerprint")
            return true
        }

        // 方法2：检查 HARDWARE
        val hardware = Build.HARDWARE.lowercase()
        if (hardware.contains("goldfish") ||
            hardware.contains("ranchu") ||
            hardware.contains("vbox86")
        ) {
            Log.d(TAG, "检测到模拟器特征（HARDWARE）: $hardware")
            return true
        }

        // 方法3：检查 MODEL
        val model = Build.MODEL.lowercase()
        if (model.contains("sdk") ||
            model.contains("emulator") ||
            model.contains("google_sdk") ||
            model.contains("droid4x") ||
            model.contains("genymotion") ||
            model.contains("vbox86") ||
            model.contains("virtualbox")
        ) {
            Log.d(TAG, "检测到模拟器特征（MODEL）: $model")
            return true
        }

        // 方法4：检查 PRODUCT
        val product = Build.PRODUCT.lowercase()
        if (product.contains("sdk") ||
            product.contains("emulator") ||
            product.contains("google_sdk") ||
            product.contains("vbox86p") ||
            product.contains("genymotion") ||
            product.contains("sdk_google") ||
            product.contains("sdk_x86")
        ) {
            Log.d(TAG, "检测到模拟器特征（PRODUCT）: $product")
            return true
        }

        // 方法5：检查系统属性 ro.kernel.qemu
        try {
            val qemuProperty = getSystemProperty("ro.kernel.qemu")
            if (qemuProperty == "1") {
                Log.d(TAG, "检测到模拟器特征（ro.kernel.qemu）: $qemuProperty")
                return true
            }
        } catch (e: Exception) {
            Log.d(TAG, "无法读取 ro.kernel.qemu: ${e.message}")
        }

        // 方法6：检查系统属性 ro.hardware
        try {
            val hardwareProperty = getSystemProperty("ro.hardware")
            if (hardwareProperty.contains("goldfish") ||
                hardwareProperty.contains("ranchu") ||
                hardwareProperty.contains("vbox")
            ) {
                Log.d(TAG, "检测到模拟器特征（ro.hardware）: $hardwareProperty")
                return true
            }
        } catch (e: Exception) {
            Log.d(TAG, "无法读取 ro.hardware: ${e.message}")
        }

        // 方法7：检查 BRAND 和 MANUFACTURER
        val brand = Build.BRAND.lowercase()
        val manufacturer = Build.MANUFACTURER.lowercase()
        if ((brand == "generic" && manufacturer == "unknown") ||
            (brand.contains("generic") && manufacturer.contains("unknown"))
        ) {
            Log.d(TAG, "检测到模拟器特征（BRAND/MANUFACTURER）: $brand/$manufacturer")
            return true
        }

        // 如果所有检查都通过，认为是真机
        Log.d(TAG, "检测为真机")
        return false
    }

    /**
     * 获取系统属性值
     */
    private fun getSystemProperty(key: String): String {
        return try {
            val process = Runtime.getRuntime().exec("getprop $key")
            val reader = process.inputStream.bufferedReader()
            val value = reader.readLine()
            reader.close()
            process.destroy()
            value ?: ""
        } catch (e: Exception) {
            Log.e(TAG, "获取系统属性失败: $key", e)
            ""
        }
    }
}

