package com.dc.dualcheck.detection

import android.util.Log
import com.dc.dualcheck.DualAppDetector
import com.dc.dualcheck.ui.DetectionResult
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.FileReader

/**
 * Hook 框架检测模块
 * 检测常见的 Hook 框架和虚拟应用框架
 */
object HookFrameworkDetector {
    private const val TAG = "HookFrameworkDetector"
    
    // Hook 框架特征库名列表
    private val HOOK_FRAMEWORK_LIBS = setOf(
        "libjiagu_vip",
        "libjiagu",
        "libxInline",
        "libDroidPluginEngineProtected",
        "libDroidPlugin",
        "libsubstrate",
        "libfrida",
        "libhook",
        "libvirtual",
        "libparallel",
        "libclone",
        "libdual",
        "libmulti"
    )
    
    /**
     * 检测 Hook 框架（Java 实现）
     * 检查 /proc/self/maps 中是否有可疑的 Hook 框架 so 库
     */
    fun detectHookFrameworks(): DetectionResult {
        return try {
            if (!DualAppDetector.isNativeLibAvailable()) {
                // 如果 Native 库不可用，使用 Java 实现
                val detectedLibs = detectHookFrameworksJava()
                DetectionResult(
                    label = "Hook框架检测",
                    isDual = detectedLibs.isNotEmpty(),
                    details = if (detectedLibs.isNotEmpty()) {
                        "检测到以下Hook框架:\n${detectedLibs.joinToString("\n")}"
                    } else {
                        "未检测到Hook框架"
                    }
                )
            } else {
                // 使用 Native 实现（更准确）
                val resultJson = DualAppDetector.detectHookFrameworksNative()
                val json = JSONObject(resultJson)
                val count = json.optInt("count", 0)
                val libs = json.optJSONObject("libs") ?: JSONObject()
                
                val detectedLibs = mutableListOf<String>()
                libs.keys().forEach { key ->
                    val path = libs.optString(key, "")
                    detectedLibs.add("$key: $path")
                }
                
                DetectionResult(
                    label = "Hook框架检测",
                    isDual = count > 0,
                    details = if (count > 0) {
                        "检测到 $count 个Hook框架:\n${detectedLibs.joinToString("\n")}"
                    } else {
                        "未检测到Hook框架"
                    }
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error detecting hook frameworks", e)
            DetectionResult(
                label = "Hook框架检测",
                isDual = false,
                isSupported = false,
                errorMessage = "检测失败: ${e.message}"
            )
        }
    }
    
    /**
     * Java 实现的 Hook 框架检测
     */
    private fun detectHookFrameworksJava(): List<String> {
        val detectedLibs = mutableListOf<String>()
        
        try {
            val mapsFile = File("/proc/self/maps")
            if (!mapsFile.exists() || !mapsFile.canRead()) {
                return detectedLibs
            }
            
            BufferedReader(FileReader(mapsFile)).use { reader ->
                reader.lineSequence().forEach { line ->
                    HOOK_FRAMEWORK_LIBS.forEach { libName ->
                        if (line.contains(libName, ignoreCase = true)) {
                            // 提取库路径（通常在最后一列）
                            val parts = line.trim().split(Regex("\\s+"))
                            val path = parts.lastOrNull() ?: line
                            if (!detectedLibs.contains("$libName: $path")) {
                                detectedLibs.add("$libName: $path")
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error reading /proc/self/maps", e)
        }
        
        return detectedLibs
    }
}
