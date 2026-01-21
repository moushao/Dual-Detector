package com.dc.dualcheck.ui

import com.dc.dualcheck.DualAppDetector

/**
 * 检测结果数据类
 */
data class DetectionResult(
    val label: String,
    val isDual: Boolean,
    val isSupported: Boolean = true,
    val errorMessage: String? = null, // 失败原因（用于显示错误信息）
    val details: String? = null // 详细信息（用于显示具体检测到的内容）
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
 * 签名和完整性校验信息数据类
 */
data class SignatureInfo(
    val appVersionCode: Int,
    val originalSignature: String, // 原始签名信息（用户填写）
    val currentSignature: String, // 当前签名信息
    val isRepackaged: Boolean, // 是否被重新打包（签名校验）
    // 完整性校验信息
    val apkFileHash: String, // 当前 APK 文件哈希值
    val originalApkHash: String, // 原始 APK 文件哈希值
    val isApkFileModified: Boolean, // APK 文件是否被修改
    val dexFilesHash: String, // 当前 DEX 文件合并哈希值
    val originalDexHash: String, // 原始 DEX 文件合并哈希值
    val isDexFilesModified: Boolean, // DEX 文件是否被修改
    val nativeLibsHash: String, // 当前 Native 库合并哈希值
    val originalNativeLibsHash: String, // 原始 Native 库合并哈希值
    val isNativeLibsModified: Boolean, // Native 库是否被修改
    val manifestHash: String, // 当前 Manifest 哈希值
    val originalManifestHash: String, // 原始 Manifest 哈希值
    val isManifestModified: Boolean // Manifest 是否被修改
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
    val uidInfo: UidInfo? = null,
    val signatureInfo: SignatureInfo? = null
)

