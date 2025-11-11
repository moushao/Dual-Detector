package com.dc.dualcheck.ui

import com.dc.dualcheck.DualAppDetector

/**
 * 检测结果数据类
 */
data class DetectionResult(
    val label: String,
    val isDual: Boolean,
    val isSupported: Boolean = true,
    val errorMessage: String? = null // 失败原因（用于显示错误信息）
)

/**
 * UID 和 UserId 信息数据类
 */
data class UidInfo(
    val uid: Int,
    val userIdByReflect: Int,
    val userIdWithoutReflection: Map<String, Int>
)

/**
 * UI 状态数据类
 */
data class DualAppDetectionUiState(
    val isLoading: Boolean = false,
    val results: List<DetectionResult> = emptyList(),
    val dataDir: String = "",
    val packageName: String = "",
    val deviceInfo: DualAppDetector.DeviceInfo? = null,
    val uidInfo: UidInfo? = null
)

