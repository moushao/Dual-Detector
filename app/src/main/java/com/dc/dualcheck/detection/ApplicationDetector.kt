package com.dc.dualcheck.detection

import android.app.Application
import android.util.Log
import com.dc.dualcheck.ui.DetectionResult

/**
 * Application 检测模块
 * 检测是否使用了 Application 代理（StubApp 等）
 */
object ApplicationDetector {
    private const val TAG = "ApplicationDetector"
    
    // 可疑的 Application 类名特征
    private val SUSPICIOUS_APPLICATIONS = setOf(
        "StubApp",
        "ProxyApplication",
        "VirtualApplication",
        "ParallelApplication",
        "CloneApplication",
        "DualApplication",
        "WrapperApplication"
    )
    
    /**
     * 检测 Application 类型
     * @param application Application 实例
     */
    fun detectApplication(application: Application?): DetectionResult {
        return try {
            if (application == null) {
                return DetectionResult(
                    label = "Application检测",
                    isDual = false,
                    isSupported = false,
                    errorMessage = "Application 实例为空"
                )
            }
            
            val className = application.javaClass.name
            val simpleName = application.javaClass.simpleName
            
            val isSuspicious = SUSPICIOUS_APPLICATIONS.any { suspicious ->
                className.contains(suspicious, ignoreCase = true) ||
                simpleName.contains(suspicious, ignoreCase = true)
            }
            
            // 检查 Application 的父类
            val superClass = application.javaClass.superclass?.name ?: "unknown"
            
            // 检查是否实现了特定接口或继承了特定类
            val interfaces = application.javaClass.interfaces.map { it.name }
            
            DetectionResult(
                label = "Application检测",
                isDual = isSuspicious,
                details = if (isSuspicious) {
                    "检测到可疑Application: $className\n父类: $superClass\n接口: ${interfaces.joinToString(", ")}"
                } else {
                    "Application: $className\n父类: $superClass\n接口: ${interfaces.joinToString(", ")}"
                }
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error detecting Application", e)
            DetectionResult(
                label = "Application检测",
                isDual = false,
                isSupported = false,
                errorMessage = "检测失败: ${e.message}"
            )
        }
    }
}
