package com.dc.dualcheck.detection

import android.app.Application
import android.os.Build
import com.dc.dualcheck.DualAppDetector
import com.dc.dualcheck.ui.DetectionResult

/**
 * 多开检测模块
 * 负责系统级和用户级多开检测
 */
object DualAppDetectionDetector {
    
    /**
     * 执行所有多开检测
     * @param application Application 实例
     * @param dataDir 应用数据目录
     * @return 检测结果列表
     */
    fun detect(application: Application, dataDir: String): List<DetectionResult> {
        return buildList {
            // 基础检测
            add(detectSystemLevel())
            add(detectUserLevelJava(dataDir))
            add(detectUserLevelNative(dataDir))
            add(detectUserLevelEx(dataDir))
            
            // 增强检测
            add(detectEnhancedNative(dataDir))
            add(HookFrameworkDetector.detectHookFrameworks())
            add(ClassLoaderDetector.detectClassLoader())
            add(ApplicationDetector.detectApplication(application))
            
            // 高级虚拟应用检测（基于反编译分析）
            addAll(AdvancedVirtualAppDetector.detectAll(application, application))
        }
    }
    
    /**
     * 系统级多开检测
     */
    private fun detectSystemLevel(): DetectionResult {
        return DetectionResult(
            label = "系统级多开",
            isDual = DualAppDetector.isSysDualApp()
        )
    }
    
    /**
     * 用户级多开检测 - Java 实现
     */
    private fun detectUserLevelJava(dataDir: String): DetectionResult {
        return DetectionResult(
            label = "用户级多开 Java",
            isDual = DualAppDetector.isDualApp(dataDir)
        )
    }
    
    /**
     * 用户级多开检测 - Native 实现
     */
    private fun detectUserLevelNative(dataDir: String): DetectionResult {
        if (!DualAppDetector.isNativeLibAvailable()) {
            val errorMsg = DualAppDetector.getNativeLibLoadError() ?: "Native 库未加载"
            return DetectionResult(
                label = "用户级多开 Native",
                isDual = false,
                isSupported = false,
                errorMessage = errorMsg
            )
        }
        
        return try {
            val result = DualAppDetector.isDualAppNative(dataDir)
            DetectionResult(
                label = "用户级多开 Native",
                isDual = result
            )
        } catch (e: UnsatisfiedLinkError) {
            DetectionResult(
                label = "用户级多开 Native",
                isDual = false,
                isSupported = false,
                errorMessage = "JNI 函数调用失败: ${e.message ?: "未知错误"}"
            )
        } catch (e: Exception) {
            DetectionResult(
                label = "用户级多开 Native",
                isDual = false,
                isSupported = false,
                errorMessage = "检测失败: ${e.message ?: "未知错误"}"
            )
        }
    }
    
    /**
     * 用户级多开检测 - EX 实现（Android 8.0+）
     */
    private fun detectUserLevelEx(dataDir: String): DetectionResult {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            DetectionResult(
                label = "用户级多开 EX",
                isDual = DualAppDetector.isDualAppEx(dataDir)
            )
        } else {
            DetectionResult(
                label = "用户级多开 EX",
                isDual = false,
                isSupported = false
            )
        }
    }
    
    /**
     * 增强的 Native 层检测
     * 使用多个系统调用进行交叉验证
     */
    private fun detectEnhancedNative(dataDir: String): DetectionResult {
        if (!DualAppDetector.isNativeLibAvailable()) {
            return DetectionResult(
                label = "增强Native检测",
                isDual = false,
                isSupported = false,
                errorMessage = "Native 库未加载"
            )
        }
        
        return try {
            val resultJson = DualAppDetector.detectDualAppEnhanced(dataDir)
            if (resultJson == null) {
                return DetectionResult(
                    label = "增强Native检测",
                    isDual = false,
                    isSupported = false,
                    errorMessage = "检测失败"
                )
            }
            
            val json = org.json.JSONObject(resultJson)
            val detected = json.optBoolean("detected", false)
            val access = json.optBoolean("access", false)
            val stat = json.optBoolean("stat", false)
            val opendir = json.optBoolean("opendir", false)
            val isSymlink = json.optBoolean("isSymlink", false)
            
            val details = buildString {
                append("检测结果:\n")
                append("- access(): ${if (access) "异常" else "正常"}\n")
                append("- stat(): ${if (stat) "异常" else "正常"}\n")
                append("- opendir(): ${if (opendir) "异常" else "正常"}\n")
                append("- 符号链接: ${if (isSymlink) "是" else "否"}")
            }
            
            DetectionResult(
                label = "增强Native检测",
                isDual = detected,
                details = details
            )
        } catch (e: Exception) {
            DetectionResult(
                label = "增强Native检测",
                isDual = false,
                isSupported = false,
                errorMessage = "检测失败: ${e.message}"
            )
        }
    }
}

