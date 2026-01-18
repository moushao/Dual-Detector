package com.dc.dualcheck

import android.content.Context
import android.util.Log
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest
import java.util.zip.ZipFile

/**
 * APK 完整性校验工具类
 * 用于检测 APK 文件、DEX 文件、Native 库和 Manifest 是否被修改
 */
object ApkIntegrityChecker {
    private const val TAG = "ApkIntegrityChecker"
    
    /**
     * 计算文件的 SHA256 哈希值
     */
    private fun calculateFileHash(file: File): String {
        return try {
            val md = MessageDigest.getInstance("SHA-256")
            FileInputStream(file).use { input ->
                val buffer = ByteArray(8192)
                var bytesRead: Int
                while (input.read(buffer).also { bytesRead = it } != -1) {
                    md.update(buffer, 0, bytesRead)
                }
            }
            md.digest().joinToString("") { "%02x".format(it) }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to calculate file hash: ${file.path}", e)
            ""
        }
    }
    
    /**
     * 从已打开的 ZipFile 中提取文件的哈希值
     */
    private fun getFileHashFromZipFile(zipFile: ZipFile, entryPath: String): String {
        return try {
            val entry = zipFile.getEntry(entryPath) ?: return ""
            
            zipFile.getInputStream(entry).use { input ->
                val md = MessageDigest.getInstance("SHA-256")
                val buffer = ByteArray(8192)
                var bytesRead: Int
                while (input.read(buffer).also { bytesRead = it } != -1) {
                    md.update(buffer, 0, bytesRead)
                }
                md.digest().joinToString("") { "%02x".format(it) }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get file hash from APK: $entryPath", e)
            ""
        }
    }
    
    /**
     * 从 APK 中提取单个文件的哈希值（用于 Manifest）
     */
    private fun getFileHashFromApk(apkPath: String, entryPath: String): String {
        return try {
            ZipFile(apkPath).use { zipFile ->
                getFileHashFromZipFile(zipFile, entryPath)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get file hash from APK: $entryPath", e)
            ""
        }
    }
    
    /**
     * 获取 APK 文件路径
     */
    private fun getApkPath(context: Context): String? {
        return try {
            val appInfo = context.packageManager.getApplicationInfo(
                context.packageName,
                0
            )
            appInfo.sourceDir
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get APK path", e)
            null
        }
    }
    
    /**
     * 计算 APK 文件的整体哈希值
     * 
     * @param context 应用上下文
     * @return APK 文件的 SHA256 哈希值
     */
    fun getApkFileHash(context: Context): String {
        val apkPath = getApkPath(context) ?: return "获取失败"
        val apkFile = File(apkPath)
        if (!apkFile.exists()) {
            Log.e(TAG, "APK file not found: $apkPath")
            return "文件不存在"
        }
        
        val hash = calculateFileHash(apkFile)
        Log.d(TAG, "APK file hash (SHA256): $hash")
        return hash
    }
    
    /**
     * 获取 DEX 文件的哈希值
     * 检查所有 classes.dex, classes2.dex 等文件
     * 
     * @param context 应用上下文
     * @return DEX 文件哈希值列表（按文件名排序）
     */
    fun getDexFilesHash(context: Context): Map<String, String> {
        val apkPath = getApkPath(context) ?: return emptyMap()
        val dexHashes = mutableMapOf<String, String>()
        
        return try {
            ZipFile(apkPath).use { zipFile ->
                val entries = zipFile.entries()
                
                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()
                    val name = entry.name
                    
                    // 检查所有 classes*.dex 文件
                    if (name.startsWith("classes") && name.endsWith(".dex")) {
                        val hash = getFileHashFromZipFile(zipFile, name)
                        if (hash.isNotEmpty()) {
                            dexHashes[name] = hash
                            Log.d(TAG, "DEX file hash - $name: $hash")
                        }
                    }
                }
            }
            
            dexHashes.toSortedMap()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get DEX files hash", e)
            emptyMap()
        }
    }
    
    /**
     * 获取所有 DEX 文件的合并哈希值（用于简化校验）
     * 
     * @param context 应用上下文
     * @return 所有 DEX 文件的合并哈希值
     */
    fun getDexFilesCombinedHash(context: Context): String {
        val dexHashes = getDexFilesHash(context)
        if (dexHashes.isEmpty()) {
            return "无 DEX 文件"
        }
        
        // 将所有 DEX 文件的哈希值按文件名排序后合并，再计算一次哈希
        val combined = dexHashes.entries
            .sortedBy { it.key }
            .joinToString("") { "${it.key}:${it.value}" }
        
        val md = MessageDigest.getInstance("SHA-256")
        val hash = md.digest(combined.toByteArray())
            .joinToString("") { "%02x".format(it) }
        
        Log.d(TAG, "DEX files combined hash: $hash")
        return hash
    }
    
    /**
     * 获取 Native 库文件的哈希值
     * 检查所有 .so 文件
     * 
     * @param context 应用上下文
     * @return Native 库文件哈希值列表（按路径排序）
     */
    fun getNativeLibsHash(context: Context): Map<String, String> {
        val apkPath = getApkPath(context) ?: return emptyMap()
        val soHashes = mutableMapOf<String, String>()
        
        return try {
            ZipFile(apkPath).use { zipFile ->
                val entries = zipFile.entries()
                
                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()
                    val name = entry.name
                    
                    // 检查所有 lib/*/*.so 文件
                    if (name.startsWith("lib/") && name.endsWith(".so")) {
                        val hash = getFileHashFromZipFile(zipFile, name)
                        if (hash.isNotEmpty()) {
                            soHashes[name] = hash
                            Log.d(TAG, "Native lib hash - $name: $hash")
                        }
                    }
                }
            }
            
            soHashes.toSortedMap()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get native libs hash", e)
            emptyMap()
        }
    }
    
    /**
     * 获取所有 Native 库文件的合并哈希值（用于简化校验）
     * 
     * @param context 应用上下文
     * @return 所有 Native 库文件的合并哈希值
     */
    fun getNativeLibsCombinedHash(context: Context): String {
        val soHashes = getNativeLibsHash(context)
        if (soHashes.isEmpty()) {
            return "无 Native 库"
        }
        
        // 将所有 .so 文件的哈希值按路径排序后合并，再计算一次哈希
        val combined = soHashes.entries
            .sortedBy { it.key }
            .joinToString("") { "${it.key}:${it.value}" }
        
        val md = MessageDigest.getInstance("SHA-256")
        val hash = md.digest(combined.toByteArray())
            .joinToString("") { "%02x".format(it) }
        
        Log.d(TAG, "Native libs combined hash: $hash")
        return hash
    }
    
    /**
     * 获取 AndroidManifest.xml 文件的哈希值
     * 
     * @param context 应用上下文
     * @return AndroidManifest.xml 的 SHA256 哈希值
     */
    fun getManifestHash(context: Context): String {
        val apkPath = getApkPath(context) ?: return "获取失败"
        
        val hash = getFileHashFromApk(apkPath, "AndroidManifest.xml")
        if (hash.isNotEmpty()) {
            Log.d(TAG, "AndroidManifest.xml hash: $hash")
        }
        return hash.ifEmpty { "获取失败" }
    }
    
    /**
     * 校验 APK 文件完整性
     * 
     * @param context 应用上下文
     * @param originalHash 原始 APK 文件哈希值
     * @return true 如果哈希值匹配，false 否则
     */
    fun verifyApkFile(context: Context, originalHash: String): Boolean {
        if (originalHash.isBlank()) return false
        val currentHash = getApkFileHash(context)
        return currentHash == originalHash
    }
    
    /**
     * 校验 DEX 文件完整性
     * 
     * @param context 应用上下文
     * @param originalHash 原始 DEX 文件合并哈希值
     * @return true 如果哈希值匹配，false 否则
     */
    fun verifyDexFiles(context: Context, originalHash: String): Boolean {
        if (originalHash.isBlank()) return false
        val currentHash = getDexFilesCombinedHash(context)
        return currentHash == originalHash
    }
    
    /**
     * 校验 Native 库完整性
     * 
     * @param context 应用上下文
     * @param originalHash 原始 Native 库合并哈希值
     * @return true 如果哈希值匹配，false 否则
     */
    fun verifyNativeLibs(context: Context, originalHash: String): Boolean {
        if (originalHash.isBlank()) return false
        val currentHash = getNativeLibsCombinedHash(context)
        return currentHash == originalHash
    }
    
    /**
     * 校验 AndroidManifest.xml 完整性
     * 
     * @param context 应用上下文
     * @param originalHash 原始 Manifest 哈希值
     * @return true 如果哈希值匹配，false 否则
     */
    fun verifyManifest(context: Context, originalHash: String): Boolean {
        if (originalHash.isBlank()) return false
        val currentHash = getManifestHash(context)
        return currentHash == originalHash
    }
}

