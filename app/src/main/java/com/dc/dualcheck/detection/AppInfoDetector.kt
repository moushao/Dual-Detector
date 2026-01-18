package com.dc.dualcheck.detection

import android.app.Application
import com.dc.dualcheck.ApkIntegrityChecker
import com.dc.dualcheck.DualAppDetector
import com.dc.dualcheck.SignatureConstants
import com.dc.dualcheck.ui.SignatureInfo

/**
 * 应用信息检测模块
 * 负责签名校验和完整性校验
 */
object AppInfoDetector {
    
    /**
     * 收集应用信息（签名、完整性校验）
     * @param application Application 实例
     * @return SignatureInfo 对象
     */
    fun detect(application: Application): SignatureInfo {
        val appVersionCode = DualAppDetector.getAppVersionCode(application)
        
        // 签名校验
        val originalSignature = SignatureConstants.ORIGINAL_SIGNATURE
        val currentSignature = DualAppDetector.getCurrentSignature(application)
        val isRepackaged = if (originalSignature.isNotBlank()) {
            DualAppDetector.isRepackaged(application, originalSignature)
        } else {
            false
        }
        
        // APK 文件完整性校验
        val apkFileHash = ApkIntegrityChecker.getApkFileHash(application)
        val originalApkHash = SignatureConstants.ORIGINAL_APK_HASH
        val isApkFileModified = if (originalApkHash.isNotBlank()) {
            !ApkIntegrityChecker.verifyApkFile(application, originalApkHash)
        } else {
            false
        }
        
        // DEX 文件完整性校验
        val dexFilesHash = ApkIntegrityChecker.getDexFilesCombinedHash(application)
        val originalDexHash = SignatureConstants.ORIGINAL_DEX_HASH
        val isDexFilesModified = if (originalDexHash.isNotBlank()) {
            !ApkIntegrityChecker.verifyDexFiles(application, originalDexHash)
        } else {
            false
        }
        
        // Native 库完整性校验
        val nativeLibsHash = ApkIntegrityChecker.getNativeLibsCombinedHash(application)
        val originalNativeLibsHash = SignatureConstants.ORIGINAL_NATIVE_LIBS_HASH
        val isNativeLibsModified = if (originalNativeLibsHash.isNotBlank()) {
            !ApkIntegrityChecker.verifyNativeLibs(application, originalNativeLibsHash)
        } else {
            false
        }
        
        // Manifest 完整性校验
        val manifestHash = ApkIntegrityChecker.getManifestHash(application)
        val originalManifestHash = SignatureConstants.ORIGINAL_MANIFEST_HASH
        val isManifestModified = if (originalManifestHash.isNotBlank()) {
            !ApkIntegrityChecker.verifyManifest(application, originalManifestHash)
        } else {
            false
        }
        
        return SignatureInfo(
            appVersionCode = appVersionCode,
            originalSignature = originalSignature.ifBlank { "未设置" },
            currentSignature = currentSignature,
            isRepackaged = isRepackaged,
            apkFileHash = apkFileHash,
            originalApkHash = originalApkHash.ifBlank { "未设置" },
            isApkFileModified = isApkFileModified,
            dexFilesHash = dexFilesHash,
            originalDexHash = originalDexHash.ifBlank { "未设置" },
            isDexFilesModified = isDexFilesModified,
            nativeLibsHash = nativeLibsHash,
            originalNativeLibsHash = originalNativeLibsHash.ifBlank { "未设置" },
            isNativeLibsModified = isNativeLibsModified,
            manifestHash = manifestHash,
            originalManifestHash = originalManifestHash.ifBlank { "未设置" },
            isManifestModified = isManifestModified
        )
    }
}

