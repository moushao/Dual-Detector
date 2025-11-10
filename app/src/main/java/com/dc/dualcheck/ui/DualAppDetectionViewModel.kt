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
                val application = getApplication<Application>()
                val dataDir = application.applicationInfo.dataDir
                val packageName = application.packageName
                val results = mutableListOf<DetectionResult>()

                // 1. 系统级多开检测
                results.add(
                    DetectionResult(
                        label = "系统级多开",
                        isDual = DualAppDetector.isSysDualApp()
                    )
                )

                // 2. 用户级多开 Native 检测
                val nativeResult = try {
                    if (DualAppDetector.isNativeLibAvailable()) {
                        val result = DualAppDetector.isDualAppNative(dataDir)
                        DetectionResult(
                            label = "用户级多开 Native",
                            isDual = result,
                            isSupported = true
                        )
                    } else {
                        DetectionResult(
                            label = "用户级多开 Native",
                            isDual = false,
                            isSupported = false
                        )
                    }
                } catch (e: UnsatisfiedLinkError) {
                    // JNI 函数名不匹配（包名不同）
                    DetectionResult(
                        label = "用户级多开 Native",
                        isDual = false,
                        isSupported = false
                    )
                }
                results.add(nativeResult)

                // 3. 用户级多开 Java 检测
                results.add(
                    DetectionResult(
                        label = "用户级多开 Java",
                        isDual = DualAppDetector.isDualApp(dataDir)
                    )
                )

                // 4. 用户级多开 EX 检测（Android 8.0+）
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    results.add(
                        DetectionResult(
                            label = "用户级多开 EX",
                            isDual = DualAppDetector.isDualAppEx(dataDir)
                        )
                    )
                } else {
                    results.add(
                        DetectionResult(
                            label = "用户级多开 EX",
                            isDual = false,
                            isSupported = false
                        )
                    )
                }

                // 5. 设备环境检测（真机/模拟器）
                val deviceInfo = DualAppDetector.detectDeviceEnvironment()

                // 6. 获取 UID 和 UserId 信息
                val uid = Process.myUid()
                val userIdByReflect = DualAppDetector.getUserIdByReflect()
                val userIdWithoutReflection = DualAppDetector.getUserId()
                val uidInfo = UidInfo(
                    uid = uid,
                    userIdByReflect = userIdByReflect,
                    userIdWithoutReflection = userIdWithoutReflection
                )

                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    results = results,
                    dataDir = dataDir,
                    packageName = packageName,
                    deviceInfo = deviceInfo,
                    uidInfo = uidInfo
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false)
            }
        }
    }
}

