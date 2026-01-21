package com.dc.dualcheck

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.util.Log
import java.io.File
import java.io.FileOutputStream
import java.lang.reflect.Field
import java.nio.file.Files
import java.nio.file.Paths
import java.security.MessageDigest

/**
 * 多开检测工具类
 * 包含系统级和用户级多开检测方法
 */
object DualAppDetector {
    private const val TAG = "DualAppDetector"
    private const val PER_USER_RANGE = 100_000
    private const val USER_SYSTEM = 0
    private const val NATIVE_LIB_NAME = "dual_detector"
    private const val TEMP_FILE_NAME = "temp"
    private const val PARENT_DIR_SUFFIX = "/.."
    
    private var isDualDetectorLibLoaded = false
    private var loadError: String? = null

    init {
        loadNativeLibrary()
    }
    
    /**
     * 加载 Native 库
     */
    private fun loadNativeLibrary() {
        try {
            System.loadLibrary(NATIVE_LIB_NAME)
            isDualDetectorLibLoaded = true
            loadError = null
            Log.d(TAG, "Native library loaded successfully")
        } catch (e: UnsatisfiedLinkError) {
            handleLoadError(e.message ?: "Unknown error")
            Log.e(TAG, "Failed to load native library", e)
        } catch (e: Exception) {
            handleLoadError(e.message ?: "Unknown error")
            Log.e(TAG, "Unexpected error loading native library", e)
        }
    }
    
    private fun handleLoadError(message: String) {
        isDualDetectorLibLoaded = false
        loadError = message
    }
    
    /**
     * 获取 native 库加载失败的原因
     * @return 失败原因，如果加载成功则返回 null
     */
    fun getNativeLibLoadError(): String? = loadError
    
    /**
     * Native 方法声明：使用 dual_detector 库
     * JNI 函数名：Java_com_dc_dualcheck_DualAppDetector_isDualAppNative
     */
    private external fun isDualAppNativeNew(path: String): Boolean
    
    /**
     * Native 方法声明：增强的直接系统调用检测
     * JNI 函数名：Java_com_dc_dualcheck_DualAppDetector_detectDualAppEnhancedNative
     * @param dataDir 应用数据目录路径
     * @return 检测结果 JSON 字符串
     */
    private external fun detectDualAppEnhancedNative(dataDir: String): String
    
    /**
     * Native 方法声明：检测 Hook 框架
     * JNI 函数名：Java_com_dc_dualcheck_DualAppDetector_detectHookFrameworksNative
     * @return 检测到的 Hook 框架列表 JSON 字符串
     */
    private external fun detectHookFrameworksNativeInternal(): String

    /**
     * 检测系统级多开
     *
     * 原理：Android 系统通过 userId 区分不同用户空间
     * - userId = 0：主用户（正常环境）
     * - userId != 0：非主用户（多开环境）
     *
     * @return true 如果检测到多开环境，false 否则
     */
    fun isSysDualApp(): Boolean {
        val userId = getUserIdByReflect()
        Log.d(TAG, "System dual app detection - userId: $userId")
        return userId != USER_SYSTEM
    }

    /**
     * 通过反射获取 userId
     * 
     * @return userId，如果反射失败则通过计算获取
     */
    fun getUserIdByReflect(): Int {
        return try {
            val userHandleClass = Class.forName("android.os.UserHandle")
            val getUserIdMethod = userHandleClass.getDeclaredMethod(
                "getUserId",
                Int::class.javaPrimitiveType
            )
            getUserIdMethod.invoke(null, Process.myUid()) as Int
        } catch (e: Exception) {
            Log.w(TAG, "Failed to get userId by reflection, using calculation", e)
            calculateUserId()
        }
    }

    /**
     * 通过计算获取 userId
     * 
     * @return userId 计算结果
     */
    fun getUserId(): Map<String, Int> {
        val userId = calculateUserId()
        return mapOf("计算(uid/$PER_USER_RANGE)" to userId)
    }
    
    private fun calculateUserId(): Int {
        return Process.myUid() / PER_USER_RANGE
    }

    /**
     * 检测用户级多开 - Java实现
     * 
     * 原理：多开环境可能会放宽 dataDir 父目录的权限，使其可读
     * 正常环境中，应用无法读取父目录 `/data/data/`
     * 
     * @param dataDir 应用数据目录路径
     * @return true 如果检测到多开环境，false 否则
     */
    fun isDualApp(dataDir: String): Boolean {
        val parentDir = File(dataDir, PARENT_DIR_SUFFIX.trimStart('/'))
        return parentDir.canRead()
    }

    /**
     * 检测用户级多开 - EX实现（Android 8.0+）
     * 
     * 原理：通过文件描述符和符号链接检测路径重定向
     * 1. 创建临时文件并获取文件描述符
     * 2. 通过 /proc/self/fd/ 读取真实路径
     * 3. 检查路径是否被重定向
     * 4. 检查父目录是否可读
     * 
     * @param dataDir 应用数据目录路径
     * @return true 如果检测到多开环境，false 否则
     */
    @androidx.annotation.RequiresApi(Build.VERSION_CODES.O)
    fun isDualAppEx(dataDir: String): Boolean {
        return try {
            val tempFile = createTempFile(dataDir)
            val realPath = getRealPathFromFileDescriptor(tempFile.fd)
            
            if (isPathRedirected(realPath, TEMP_FILE_NAME)) {
                Log.d(TAG, "Path redirected detected: $realPath")
                return true
            }
            
            checkParentDirectoryReadable(realPath, TEMP_FILE_NAME)
        } catch (e: Exception) {
            Log.e(TAG, "Error in EX detection", e)
            true // 异常情况下返回 true，保守策略
        }
    }
    
    @androidx.annotation.RequiresApi(Build.VERSION_CODES.O)
    private fun createTempFile(dataDir: String): FileOutputStream {
        val filePath = File(dataDir, TEMP_FILE_NAME).absolutePath
        return FileOutputStream(filePath)
    }
    
    @androidx.annotation.RequiresApi(Build.VERSION_CODES.O)
    private fun getRealPathFromFileDescriptor(fd: java.io.FileDescriptor): String {
        val descriptorField: Field = fd.javaClass.getDeclaredField("descriptor")
        descriptorField.isAccessible = true
        val descriptor = descriptorField.get(fd) as Int
        
        val symlinkPath = "/proc/self/fd/$descriptor"
        val realPath = Files.readSymbolicLink(Paths.get(symlinkPath))
        return realPath.toFile().absolutePath
    }
    
    private fun isPathRedirected(absolutePath: String, expectedFileName: String): Boolean {
        val lastSeparatorIndex = absolutePath.lastIndexOf(File.separator)
        val lastPart = absolutePath.substring(lastSeparatorIndex)
        val expected = "${File.separator}$expectedFileName"
        return lastPart != expected
    }
    
    private fun checkParentDirectoryReadable(absolutePath: String, fileName: String): Boolean {
        val parentPath = absolutePath.replace(fileName, "..")
        Log.d(TAG, "Checking parent directory: $parentPath")
        return File(parentPath).canRead()
    }

    /**
     * Native方法：检测用户级多开
     *
     * 使用 dual_detector 库，在 native 层使用 access() 系统调用检测
     * JNI 函数名：Java_com_dc_dualcheck_DualAppDetector_isDualAppNativeNew
     * 
     * @param dataDir 应用数据目录路径
     * @return true 如果检测到多开环境，false 否则
     */
    fun isDualAppNative(dataDir: String): Boolean {
        if (!isDualDetectorLibLoaded) {
            Log.w(TAG, "Native library not loaded, cannot perform native detection")
            return false
        }
        return try {
            isDualAppNativeNew(dataDir)
        } catch (e: UnsatisfiedLinkError) {
            Log.e(TAG, "Native method not found", e)
            false
        } catch (e: Exception) {
            Log.e(TAG, "Error calling native method", e)
            false
        }
    }

    /**
     * 检查 Native 库是否可用
     */
    fun isNativeLibAvailable(): Boolean = isDualDetectorLibLoaded
    
    /**
     * 增强的直接系统调用检测
     * 使用多个系统调用进行交叉验证
     * @param dataDir 应用数据目录路径
     * @return 检测结果 JSON 字符串，如果 Native 库不可用则返回 null
     */
    fun detectDualAppEnhanced(dataDir: String): String? {
        if (!isDualDetectorLibLoaded) {
            return null
        }
        return try {
            detectDualAppEnhancedNative(dataDir)
        } catch (e: Exception) {
            Log.e(TAG, "Error calling detectDualAppEnhancedNative", e)
            null
        }
    }
    
    /**
     * 检测 Hook 框架（Native 实现）
     * @return 检测结果 JSON 字符串，如果 Native 库不可用则返回 null
     */
    fun detectHookFrameworksNative(): String? {
        if (!isDualDetectorLibLoaded) {
            return null
        }
        return try {
            detectHookFrameworksNativeInternal()
        } catch (e: Exception) {
            Log.e(TAG, "Error calling detectHookFrameworksNativeInternal", e)
            null
        }
    }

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
        val supportedAbis: List<String>, // 设备支持的所有 ABI 架构（按优先级排序，第一个为主架构）
        val allDetectionInfo: String // 所有检测项信息的拼接字符串，用于分析
    )

    /**
     * 检测当前运行环境是真机还是模拟器
     * 
     * 通过多种方式检测设备特征，包括 Build 信息和系统属性
     * 
     * @return DeviceInfo 包含设备类型和详细信息
     */
    fun detectDeviceEnvironment(): DeviceInfo {
        val isEmulator = checkIsEmulator()
        val supportedAbis = Build.SUPPORTED_ABIS.toList()
        
        Log.d(TAG, "Device environment - isEmulator: $isEmulator, ABIs: $supportedAbis")

        // 生成所有检测项信息的拼接字符串
        val allDetectionInfo = EmulatorDetector.getAllDetectionInfoString()

        return DeviceInfo(
            isEmulator = isEmulator,
            deviceType = if (isEmulator) "模拟器" else "真机",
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
            supportedAbis = supportedAbis,
            allDetectionInfo = allDetectionInfo
        )
    }

    /**
     * 检查是否为模拟器
     *
     * @return true 如果是模拟器，false 如果是真机
     */
    private fun checkIsEmulator(): Boolean {
        return EmulatorDetector.detect()
    }
    
    /**
     * 获取应用版本号
     * 
     * @param context 应用上下文
     * @return 版本号（versionCode）
     */
    fun getAppVersionCode(context: Context): Int {
        return try {
            val packageInfo = context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.GET_META_DATA
            )
            @Suppress("DEPRECATION")
            packageInfo.versionCode
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get app version code", e)
            0
        }
    }
    
    /**
     * 获取当前应用的签名信息（SHA256）
     * 
     * 注意：即使是 debug 版本，Android 也会使用默认的 debug keystore 进行签名
     * Debug 签名通常位于：~/.android/debug.keystore
     * 
     * @param context 应用上下文
     * @return 签名的 SHA256 值（十六进制字符串）
     */
    fun getCurrentSignature(context: Context): String {
        return try {
            val packageManager = context.packageManager
            val packageName = context.packageName
            
            val signatureBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                // Android 9.0+ 使用新的 API
                val packageInfo = packageManager.getPackageInfo(
                    packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES
                )
                val signingInfo = packageInfo.signingInfo
                if (signingInfo == null || signingInfo.apkContentsSigners.isEmpty()) {
                    Log.w(TAG, "No signing certificates found")
                    return "无签名"
                }
                signingInfo.apkContentsSigners[0].toByteArray()
            } else {
                // Android 9.0 以下使用旧的 API
                @Suppress("DEPRECATION")
                val packageInfo = packageManager.getPackageInfo(
                    packageName,
                    PackageManager.GET_SIGNATURES
                )
                val signatures = packageInfo.signatures
                if (signatures.isNullOrEmpty()) {
                    Log.w(TAG, "No signatures found")
                    return "无签名"
                }
                signatures[0].toByteArray()
            }
            
            // 计算 SHA256
            val md = MessageDigest.getInstance("SHA-256")
            val digest = md.digest(signatureBytes)
            
            // 转换为十六进制字符串
            val signatureHash = digest.joinToString("") { "%02x".format(it) }
            
            Log.d(TAG, "Current signature (SHA256): $signatureHash")
            signatureHash
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get signature", e)
            "获取失败"
        }
    }
    
    /**
     * 检查应用是否被重新打包
     * 
     * @param context 应用上下文
     * @param originalSignature 原始签名信息（SHA256）
     * @return true 如果被重新打包（签名不匹配），false 否则
     */
    fun isRepackaged(context: Context, originalSignature: String): Boolean {
        if (originalSignature.isBlank()) {
            Log.w(TAG, "Original signature is blank, cannot determine if repackaged")
            return false
        }
        
        val currentSignature = getCurrentSignature(context)
        val isRepackaged = currentSignature != originalSignature
        
        Log.d(TAG, "Signature check - Original: $originalSignature, Current: $currentSignature, Repackaged: $isRepackaged")
        
        return isRepackaged
    }
}

