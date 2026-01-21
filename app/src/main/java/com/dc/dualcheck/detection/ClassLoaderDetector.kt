package com.dc.dualcheck.detection

import android.util.Log
import com.dc.dualcheck.ui.DetectionResult

/**
 * ClassLoader 检测模块
 * 检测是否使用了自定义 ClassLoader（可能是虚拟应用框架）
 */
object ClassLoaderDetector {
    private const val TAG = "ClassLoaderDetector"
    
    // 可疑的 ClassLoader 类名特征
    private val SUSPICIOUS_CLASS_LOADERS = setOf(
        "QHClassLoader",
        "DtcLoader",
        "StubApp",
        "ProxyClassLoader",
        "VirtualClassLoader",
        "ParallelClassLoader",
        "CloneClassLoader",
        "DualClassLoader"
    )
    
    /**
     * 检测 ClassLoader 类型
     */
    fun detectClassLoader(): DetectionResult {
        return try {
            val classLoader = ClassLoaderDetector::class.java.classLoader
            val className = classLoader?.javaClass?.name ?: "unknown"
            
            val isSuspicious = SUSPICIOUS_CLASS_LOADERS.any { suspicious ->
                className.contains(suspicious, ignoreCase = true)
            }
            
            // 检查 ClassLoader 的父类链
            val parentChain = mutableListOf<String>()
            var currentLoader: ClassLoader? = classLoader
            while (currentLoader != null && parentChain.size < 5) {
                parentChain.add(currentLoader.javaClass.name)
                currentLoader = currentLoader.parent
            }
            
            val parentChainStr = parentChain.joinToString(" -> ")
            
            DetectionResult(
                label = "ClassLoader检测",
                isDual = isSuspicious,
                details = if (isSuspicious) {
                    "检测到可疑ClassLoader: $className\n父类链: $parentChainStr"
                } else {
                    "ClassLoader: $className\n父类链: $parentChainStr"
                }
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error detecting ClassLoader", e)
            DetectionResult(
                label = "ClassLoader检测",
                isDual = false,
                isSupported = false,
                errorMessage = "检测失败: ${e.message}"
            )
        }
    }
}
