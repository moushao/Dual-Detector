package com.dc.dualcheck.detection

import android.app.Application
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.util.Log
import com.dc.dualcheck.ui.DetectionResult
import java.io.File

/**
 * 高级虚拟应用检测模块
 * 基于反编译分析，检测分身应用的核心绕过机制
 */
object AdvancedVirtualAppDetector {
    private const val TAG = "AdvancedVirtualAppDetector"
    
    /**
     * 检测1：Application 替换检测
     * 检查 ActivityThread 中的 Application 是否被替换
     */
    fun detectApplicationReplacement(application: Application): DetectionResult {
        return try {
            val activityThreadClass = Class.forName("android.app.ActivityThread")
            val currentActivityThreadMethod = activityThreadClass.getDeclaredMethod("currentActivityThread")
            val activityThread = currentActivityThreadMethod.invoke(null)
            
            // 获取 mInitialApplication 字段
            val mInitialApplicationField = activityThreadClass.getDeclaredField("mInitialApplication")
            mInitialApplicationField.isAccessible = true
            val initialApp = mInitialApplicationField.get(activityThread) as? Application
            
            // 获取 mAllApplications 字段（所有 Application 实例）
            val mAllApplicationsField = try {
                activityThreadClass.getDeclaredField("mAllApplications")
            } catch (e: NoSuchFieldException) {
                null
            }
            
            val allApps = if (mAllApplicationsField != null) {
                mAllApplicationsField.isAccessible = true
                (mAllApplicationsField.get(activityThread) as? ArrayList<*>)?.toList() ?: emptyList()
            } else {
                emptyList()
            }
            
            val currentAppClass = application.javaClass.name
            val initialAppClass = initialApp?.javaClass?.name ?: "null"
            
            // 检测点1：Application 类不一致
            val isReplaced = initialApp != null && initialApp.javaClass != application.javaClass
            
            // 检测点2：发现多个 Application 实例
            val multipleApps = allApps.size > 1
            
            // 检测点3：Application 类名可疑
            val isSuspicious = currentAppClass.contains("StubApp", ignoreCase = true) ||
                              currentAppClass.contains("Proxy", ignoreCase = true) ||
                              currentAppClass.contains("Virtual", ignoreCase = true)
            
            val detected = isReplaced || multipleApps || isSuspicious
            
            val details = buildString {
                append("当前Application: $currentAppClass\n")
                append("ActivityThread.mInitialApplication: $initialAppClass\n")
                append("Application实例数: ${allApps.size}\n")
                if (isReplaced) append("⚠️ Application被替换\n")
                if (multipleApps) append("⚠️ 发现多个Application实例\n")
                if (isSuspicious) append("⚠️ Application类名可疑\n")
            }
            
            DetectionResult(
                label = "Application替换检测",
                isDual = detected,
                details = details
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error detecting application replacement", e)
            DetectionResult(
                label = "Application替换检测",
                isDual = false,
                isSupported = false,
                errorMessage = "检测失败: ${e.message}"
            )
        }
    }
    
    /**
     * 检测2：Context 替换检测
     * 检查 Context 的实现类是否异常
     */
    fun detectContextReplacement(context: Context): DetectionResult {
        return try {
            val contextClassName = context.javaClass.name
            val contextSimpleName = context.javaClass.simpleName
            
            // 正常 Context 类型
            val normalContexts = setOf(
                "ContextImpl",
                "Application",
                "Activity",
                "Service",
                "BroadcastReceiver"
            )
            
            val isNormal = normalContexts.any { contextClassName.contains(it) }
            
            // 可疑 Context 类型
            val suspiciousPatterns = setOf(
                "Proxy",
                "Wrapper",
                "Virtual",
                "Stub",
                "Delegate"
            )
            
            val isSuspicious = suspiciousPatterns.any { contextClassName.contains(it, ignoreCase = true) }
            
            // 检查 Context 的父类
            val superClass = context.javaClass.superclass?.name ?: "unknown"
            val superClassSuspicious = suspiciousPatterns.any { superClass.contains(it, ignoreCase = true) }
            
            val detected = !isNormal || isSuspicious || superClassSuspicious
            
            val details = buildString {
                append("Context类型: $contextClassName\n")
                append("父类: $superClass\n")
                if (isSuspicious) append("⚠️ Context类型可疑\n")
                if (superClassSuspicious) append("⚠️ 父类可疑\n")
                if (!isNormal) append("⚠️ Context类型异常\n")
            }
            
            DetectionResult(
                label = "Context替换检测",
                isDual = detected,
                details = details
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error detecting context replacement", e)
            DetectionResult(
                label = "Context替换检测",
                isDual = false,
                isSupported = false,
                errorMessage = "检测失败: ${e.message}"
            )
        }
    }
    
    /**
     * 检测3：路径不一致检测
     * 通过多种方式获取路径，比较是否一致
     */
    fun detectPathInconsistency(context: Context): DetectionResult {
        return try {
            val packageName = context.packageName
            
            // 方式1：通过 Context.applicationInfo.dataDir
            val dataDir1 = context.applicationInfo.dataDir
            
            // 方式2：通过 PackageManager.getApplicationInfo
            val pm = context.packageManager
            val appInfo = pm.getApplicationInfo(packageName, 0)
            val dataDir2 = appInfo.dataDir
            
            // 方式3：通过反射获取 ContextImpl 的 dataDir
            val dataDir3 = try {
                val contextImplClass = Class.forName("android.app.ContextImpl")
                val getDataDirMethod = contextImplClass.getDeclaredMethod("getDataDir")
                getDataDirMethod.isAccessible = true
                val dataDirFile = getDataDirMethod.invoke(context) as? java.io.File
                dataDirFile?.absolutePath
            } catch (e: Exception) {
                null
            }
            
            // 方式4：通过 getFilesDir().getParent()
            val filesDir = context.filesDir
            val dataDir4 = filesDir?.parent
            
            // 比较路径
            val paths = listOfNotNull(dataDir1, dataDir2, dataDir3, dataDir4).distinct()
            val isInconsistent = paths.size > 1
            
            val details = buildString {
                append("路径获取方式对比:\n")
                append("1. applicationInfo.dataDir: $dataDir1\n")
                append("2. PackageManager: $dataDir2\n")
                if (dataDir3 != null) append("3. ContextImpl反射: $dataDir3\n")
                if (dataDir4 != null) append("4. filesDir.parent: $dataDir4\n")
                if (isInconsistent) {
                    append("\n⚠️ 路径不一致，可能被Hook\n")
                    append("发现 ${paths.size} 个不同路径")
                } else {
                    append("\n✓ 路径一致")
                }
            }
            
            DetectionResult(
                label = "路径一致性检测",
                isDual = isInconsistent,
                details = details
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error detecting path inconsistency", e)
            DetectionResult(
                label = "路径一致性检测",
                isDual = false,
                isSupported = false,
                errorMessage = "检测失败: ${e.message}"
            )
        }
    }
    
    /**
     * 检测4：ActivityThread 异常检测
     * 检查 ActivityThread 中的关键字段是否异常
     */
    fun detectActivityThreadAnomaly(context: Context): DetectionResult {
        return try {
            val packageName = context.packageName
            val activityThreadClass = Class.forName("android.app.ActivityThread")
            val currentActivityThreadMethod = activityThreadClass.getDeclaredMethod("currentActivityThread")
            val activityThread = currentActivityThreadMethod.invoke(null)
            
            // 检查 mPackages
            val mPackagesField = try {
                activityThreadClass.getDeclaredField("mPackages")
            } catch (e: NoSuchFieldException) {
                null
            }
            
            var packageCount = 0
            var hasSuspiciousPackages = false
            val suspiciousPackages = mutableListOf<String>()
            
            if (mPackagesField != null) {
                mPackagesField.isAccessible = true
                val mPackages = mPackagesField.get(activityThread) as? Map<*, *>
                
                // 统计相同包名的应用数量
                packageCount = mPackages?.keys?.count { it.toString() == packageName } ?: 0
                
                // 检查是否有可疑包名
                mPackages?.keys?.forEach { key ->
                    val keyStr = key.toString()
                    if (keyStr.contains("stub", ignoreCase = true) ||
                        keyStr.contains("proxy", ignoreCase = true) ||
                        keyStr.contains("virtual", ignoreCase = true)) {
                        hasSuspiciousPackages = true
                        suspiciousPackages.add(keyStr)
                    }
                }
            }
            
            // 检查 mAllApplications
            val mAllApplicationsField = try {
                activityThreadClass.getDeclaredField("mAllApplications")
            } catch (e: NoSuchFieldException) {
                null
            }
            
            var appCount = 0
            if (mAllApplicationsField != null) {
                mAllApplicationsField.isAccessible = true
                val allApps = mAllApplicationsField.get(activityThread) as? ArrayList<*>
                appCount = allApps?.size ?: 0
            }
            
            val detected = packageCount > 1 || hasSuspiciousPackages || appCount > 1
            
            val details = buildString {
                append("ActivityThread状态:\n")
                append("相同包名应用数: $packageCount\n")
                append("Application实例数: $appCount\n")
                if (hasSuspiciousPackages) {
                    append("可疑包名: ${suspiciousPackages.joinToString(", ")}\n")
                }
                if (detected) {
                    append("\n⚠️ 发现异常")
                } else {
                    append("\n✓ 正常")
                }
            }
            
            DetectionResult(
                label = "ActivityThread异常检测",
                isDual = detected,
                details = details
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error detecting ActivityThread anomaly", e)
            DetectionResult(
                label = "ActivityThread异常检测",
                isDual = false,
                isSupported = false,
                errorMessage = "检测失败: ${e.message}"
            )
        }
    }
    
    /**
     * 检测5：检测 ChangeTopApplication 调用痕迹
     * 检查是否有方法调用了 ChangeTopApplication
     */
    fun detectChangeTopApplication(): DetectionResult {
        return try {
            val activityThreadClass = Class.forName("android.app.ActivityThread")
            val currentActivityThreadMethod = activityThreadClass.getDeclaredMethod("currentActivityThread")
            val activityThread = currentActivityThreadMethod.invoke(null)
            
            // 获取当前 Application
            val getApplicationMethod = activityThreadClass.getDeclaredMethod("getApplication")
            val currentApp = getApplicationMethod.invoke(activityThread) as? Application
            
            // 获取 mInitialApplication
            val mInitialApplicationField = activityThreadClass.getDeclaredField("mInitialApplication")
            mInitialApplicationField.isAccessible = true
            val initialApp = mInitialApplicationField.get(activityThread) as? Application
            
            // 如果两者不一致，可能被 ChangeTopApplication 替换了
            val isReplaced = currentApp != null && initialApp != null && 
                            currentApp.javaClass != initialApp.javaClass
            
            val details = buildString {
                append("Application状态:\n")
                append("currentApplication: ${currentApp?.javaClass?.name ?: "null"}\n")
                append("mInitialApplication: ${initialApp?.javaClass?.name ?: "null"}\n")
                if (isReplaced) {
                    append("\n⚠️ Application可能被ChangeTopApplication替换")
                } else {
                    append("\n✓ Application一致")
                }
            }
            
            DetectionResult(
                label = "ChangeTopApplication检测",
                isDual = isReplaced,
                details = details
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error detecting ChangeTopApplication", e)
            DetectionResult(
                label = "ChangeTopApplication检测",
                isDual = false,
                isSupported = false,
                errorMessage = "检测失败: ${e.message}"
            )
        }
    }
    
    /**
     * 执行所有高级检测
     */
    fun detectAll(application: Application, context: Context): List<DetectionResult> {
        return listOf(
            detectApplicationReplacement(application),
            detectContextReplacement(context),
            detectPathInconsistency(context),
            detectActivityThreadAnomaly(context),
            detectChangeTopApplication()
        )
    }
}
