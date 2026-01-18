package com.dc.dualcheck.detection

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
     * @param dataDir 应用数据目录
     * @return 检测结果列表
     */
    fun detect(dataDir: String): List<DetectionResult> {
        return buildList {
            add(detectSystemLevel())
            add(detectUserLevelJava(dataDir))
            add(detectUserLevelNative(dataDir))
            add(detectUserLevelEx(dataDir))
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
}

