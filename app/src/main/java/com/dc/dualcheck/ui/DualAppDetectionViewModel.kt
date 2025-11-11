package com.dc.dualcheck.ui

import android.app.Application
import android.os.Build
import android.os.Process
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dc.dualcheck.DualAppDetector
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * 多开检测 ViewModel
 * 负责执行所有检测方法并管理 UI 状态
 */
class DualAppDetectionViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(DualAppDetectionUiState())
    val uiState: StateFlow<DualAppDetectionUiState> = _uiState.asStateFlow()

    init {
        performDetection()
    }

    /**
     * 执行所有检测方法
     */
    fun performDetection() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)

            try {
                val appInfo = getApplicationInfo()
                val results = performAllDetections(appInfo.dataDir)
                val deviceInfo = DualAppDetector.detectDeviceEnvironment()
                val uidInfo = collectUidInfo()

                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    results = results,
                    dataDir = appInfo.dataDir,
                    packageName = appInfo.packageName,
                    deviceInfo = deviceInfo,
                    uidInfo = uidInfo
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false)
            }
        }
    }
    
    private fun getApplicationInfo(): AppInfo {
        val application = getApplication<Application>()
        return AppInfo(
            dataDir = application.applicationInfo.dataDir,
            packageName = application.packageName
        )
    }
    
    private fun performAllDetections(dataDir: String): List<DetectionResult> {
        return buildList {
            add(detectSystemLevelDualApp())
            add(detectUserLevelDualAppJava(dataDir))
            add(detectUserLevelDualAppNative(dataDir))
            add(detectUserLevelDualAppEx(dataDir))
        }
    }
    
    private fun detectSystemLevelDualApp(): DetectionResult {
        return DetectionResult(
            label = "系统级多开",
            isDual = DualAppDetector.isSysDualApp()
        )
    }
    
    private fun detectUserLevelDualAppJava(dataDir: String): DetectionResult {
        return DetectionResult(
            label = "用户级多开 Java",
            isDual = DualAppDetector.isDualApp(dataDir)
        )
    }
    
    private fun detectUserLevelDualAppNative(dataDir: String): DetectionResult {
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
    
    private fun detectUserLevelDualAppEx(dataDir: String): DetectionResult {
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
    
    private fun collectUidInfo(): UidInfo {
        return UidInfo(
            uid = Process.myUid(),
            userIdByReflect = DualAppDetector.getUserIdByReflect(),
            userIdWithoutReflection = DualAppDetector.getUserId()
        )
    }
    
    private data class AppInfo(
        val dataDir: String,
        val packageName: String
    )
}

