package com.dc.dualcheck.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dc.dualcheck.detection.AppInfoDetector
import com.dc.dualcheck.detection.DeviceEnvironmentDetector
import com.dc.dualcheck.detection.DualAppDetectionDetector
import com.dc.dualcheck.detection.UidInfoDetector
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * 多开检测 ViewModel
 * 负责协调各个检测模块，实现并行独立检测
 */
class DualAppDetectionViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(DualAppDetectionUiState())
    val uiState: StateFlow<DualAppDetectionUiState> = _uiState.asStateFlow()

    init {
        performDetection()
    }

    /**
     * 执行所有检测方法（并行执行）
     */
    fun performDetection() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)

            try {
                val application = getApplication<Application>()
                val appInfo = getApplicationInfo()
                
                // 并行执行所有检测模块
                val dualAppResultsDeferred = async {
                    DualAppDetectionDetector.detect(application, appInfo.dataDir)
                }
                
                val deviceInfoDeferred = async {
                    DeviceEnvironmentDetector.detect()
                }
                
                val uidInfoDeferred = async {
                    UidInfoDetector.detect()
                }
                
                val signatureInfoDeferred = async {
                    AppInfoDetector.detect(application)
                }
                
                // 等待所有检测完成
                val results = dualAppResultsDeferred.await()
                val deviceInfo = deviceInfoDeferred.await()
                val uidInfo = uidInfoDeferred.await()
                val signatureInfo = signatureInfoDeferred.await()

                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    results = results,
                    dataDir = appInfo.dataDir,
                    packageName = appInfo.packageName,
                    deviceInfo = deviceInfo,
                    uidInfo = uidInfo,
                    signatureInfo = signatureInfo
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
    
    private data class AppInfo(
        val dataDir: String,
        val packageName: String
    )
}

