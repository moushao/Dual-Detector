#include <jni.h>
#include <string>
#include <unistd.h>
#include <sys/stat.h>
#include <dirent.h>
#include <cstring>
#include <cstdio>
#include <android/log.h>

#define TAG "DualAppDetector"
#define LOGD(...) __android_log_print(ANDROID_LOG_DEBUG, TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, TAG, __VA_ARGS__)

/**
 * Native 方法：检测用户级多开
 * 
 * 检测原理：
 * 在正常 Android 环境中，应用只能访问自己的数据目录 /data/data/包名/，
 * 不能访问父目录 /data/data/。但在多开环境中，为了支持多开功能，
 * 系统可能会放宽 /data/data/ 目录的权限，允许应用访问父目录。
 * 
 * 实现方式：
 * 1. 将传入的路径与 ".." 拼接，得到父目录路径
 * 2. 使用 access() 系统调用检查父目录是否可读
 * 3. 如果可读，说明权限被放宽，可能是多开环境
 * 
 * 为什么使用 access() 而不是 open()？
 * - access() 只检查权限，不实际打开文件，性能更好
 * - access() 是 POSIX 标准系统调用，兼容性好
 * - 更底层，更难被 Hook
 * 
 * JNI 函数名：Java_com_dc_dualcheck_DualAppDetector_isDualAppNativeNew
 * 
 * @param env JNI 环境指针
 * @param thiz Java 对象（静态方法中通常为 null）
 * @param path 应用数据目录路径（如 /data/data/com.example.app）
 * @return true 如果检测到多开环境，false 否则
 */
extern "C" JNIEXPORT jboolean JNICALL
Java_com_dc_dualcheck_DualAppDetector_isDualAppNativeNew(
    JNIEnv *env,
    jobject thiz,
    jstring path) {
    
    if (path == nullptr) {
        LOGE("isDualAppNativeNew: path is null");
        return JNI_FALSE;
    }
    
    // 将 Java String 转换为 C 字符串
    const char *dataDir = env->GetStringUTFChars(path, nullptr);
    if (dataDir == nullptr) {
        LOGE("isDualAppNativeNew: failed to get string chars");
        return JNI_FALSE;
    }
    
    LOGD("isDualAppNativeNew: checking path: %s", dataDir);
    
    // 构建父目录路径：dataDir + "/.."
    // 例如：/data/data/com.example.app/.. -> /data/data/
    size_t pathLen = strlen(dataDir);
    size_t parentPathLen = pathLen + 4; // "/.." + '\0'
    
    // 检查路径长度，防止缓冲区溢出
    if (parentPathLen > 1024) {
        LOGE("isDualAppNativeNew: path too long");
        env->ReleaseStringUTFChars(path, dataDir);
        return JNI_FALSE;
    }
    
    char *parentPath = new char[parentPathLen];
    if (parentPath == nullptr) {
        LOGE("isDualAppNativeNew: failed to allocate memory");
        env->ReleaseStringUTFChars(path, dataDir);
        return JNI_FALSE;
    }
    
    // 拼接路径
    strcpy(parentPath, dataDir);
    strcat(parentPath, "/..");
    
    LOGD("isDualAppNativeNew: checking parent path: %s", parentPath);
    
    // 使用 access() 系统调用检查父目录是否可读
    // R_OK 表示检查读权限
    // 返回值：0 表示有权限，-1 表示无权限或出错
    int result = access(parentPath, R_OK);
    
    // 记录检测结果
    if (result == 0) {
        LOGD("isDualAppNativeNew: parent directory is readable, possible dual app environment");
    } else {
        LOGD("isDualAppNativeNew: parent directory is not readable, normal environment");
    }
    
    // 清理资源
    delete[] parentPath;
    env->ReleaseStringUTFChars(path, dataDir);
    
    // 如果 access() 返回 0，说明父目录可读，可能是多开环境
    // 如果返回 -1，说明父目录不可读，是正常环境
    return (result == 0) ? JNI_TRUE : JNI_FALSE;
}

/**
 * Native 方法：增强的直接系统调用检测
 * 使用多个系统调用进行交叉验证，绕过 Hook
 * 
 * JNI 函数名：Java_com_dc_dualcheck_DualAppDetector_detectDualAppEnhancedNative
 * 
 * @param env JNI 环境指针
 * @param thiz Java 对象
 * @param dataDir 应用数据目录路径
 * @return 检测结果 JSON 字符串
 */
extern "C" JNIEXPORT jstring JNICALL
Java_com_dc_dualcheck_DualAppDetector_detectDualAppEnhancedNative(
    JNIEnv *env,
    jobject thiz,
    jstring dataDir) {
    
    if (dataDir == nullptr) {
        LOGE("detectDualAppEnhanced: dataDir is null");
        return env->NewStringUTF("{\"error\":\"dataDir is null\"}");
    }
    
    const char *dataDirStr = env->GetStringUTFChars(dataDir, nullptr);
    if (dataDirStr == nullptr) {
        return env->NewStringUTF("{\"error\":\"failed to get string chars\"}");
    }
    
    // 构建父目录路径
    size_t pathLen = strlen(dataDirStr);
    size_t parentPathLen = pathLen + 4;
    char *parentPath = new char[parentPathLen];
    strcpy(parentPath, dataDirStr);
    strcat(parentPath, "/..");
    
    // 检测1: access() 系统调用
    int accessResult = access(parentPath, R_OK);
    bool accessDetected = (accessResult == 0);
    
    // 检测2: stat() 系统调用 - 检查父目录是否存在且可读
    struct stat st;
    int statResult = stat(parentPath, &st);
    bool statDetected = (statResult == 0 && S_ISDIR(st.st_mode));
    
    // 检测3: opendir() 系统调用 - 尝试打开父目录
    bool opendirDetected = false;
    DIR *dir = opendir(parentPath);
    if (dir != nullptr) {
        opendirDetected = true;
        closedir(dir);
    }
    
    // 检测4: readlink() - 检查路径是否为符号链接（多开环境可能使用符号链接）
    char realPath[1024];
    ssize_t readlinkResult = readlink(dataDirStr, realPath, sizeof(realPath) - 1);
    bool isSymlink = (readlinkResult != -1);
    if (isSymlink) {
        realPath[readlinkResult] = '\0';
    }
    
    // 构建结果 JSON
    bool detected = accessDetected || statDetected || opendirDetected;
    char result[2048];
    snprintf(result, sizeof(result),
        "{\"access\":%s,\"stat\":%s,\"opendir\":%s,\"isSymlink\":%s,\"detected\":%s}",
        accessDetected ? "true" : "false",
        statDetected ? "true" : "false",
        opendirDetected ? "true" : "false",
        isSymlink ? "true" : "false",
        detected ? "true" : "false"
    );
    
    delete[] parentPath;
    env->ReleaseStringUTFChars(dataDir, dataDirStr);
    
    return env->NewStringUTF(result);
}

/**
 * Native 方法：检测 Hook 框架
 * 检查 /proc/self/maps 中是否有可疑的 Hook 框架 so 库
 * 
 * JNI 函数名：Java_com_dc_dualcheck_DualAppDetector_detectHookFrameworksNativeInternal
 * 
 * @param env JNI 环境指针
 * @param thiz Java 对象
 * @return 检测到的 Hook 框架列表 JSON 字符串
 */
extern "C" JNIEXPORT jstring JNICALL
Java_com_dc_dualcheck_DualAppDetector_detectHookFrameworksNativeInternal(
    JNIEnv *env,
    jobject thiz) {
    
    // Hook 框架特征库名列表
    const char* hookLibs[] = {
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
        "libmulti",
        "StubApp",
        "QHClassLoader",
        "DtcLoader"
    };
    
    FILE *mapsFile = fopen("/proc/self/maps", "r");
    if (mapsFile == nullptr) {
        return env->NewStringUTF("{\"error\":\"cannot open /proc/self/maps\"}");
    }
    
    char line[1024];
    char detectedLibs[8192] = "{";
    bool first = true;
    int detectedCount = 0;
    bool foundLibs[sizeof(hookLibs) / sizeof(hookLibs[0])] = {false};
    
    while (fgets(line, sizeof(line), mapsFile) != nullptr) {
        // 检查每一行是否包含 Hook 框架特征
        for (int i = 0; i < sizeof(hookLibs) / sizeof(hookLibs[0]); i++) {
            if (!foundLibs[i] && strstr(line, hookLibs[i]) != nullptr) {
                foundLibs[i] = true;
                if (!first) {
                    strcat(detectedLibs, ",");
                }
                first = false;
                
                // 提取库路径（通常在最后一列）
                char *lastSpace = strrchr(line, ' ');
                if (lastSpace != nullptr) {
                    char libPath[512];
                    int scanned = sscanf(lastSpace + 1, "%511s", libPath);
                    if (scanned > 0) {
                        char entry[1024];
                        snprintf(entry, sizeof(entry), "\"%s\":\"%s\"", hookLibs[i], libPath);
                        strcat(detectedLibs, entry);
                    } else {
                        char entry[512];
                        snprintf(entry, sizeof(entry), "\"%s\":\"found\"", hookLibs[i]);
                        strcat(detectedLibs, entry);
                    }
                } else {
                    char entry[512];
                    snprintf(entry, sizeof(entry), "\"%s\":\"found\"", hookLibs[i]);
                    strcat(detectedLibs, entry);
                }
                detectedCount++;
            }
        }
    }
    
    fclose(mapsFile);
    
    strcat(detectedLibs, "}");
    char result[10240];
    snprintf(result, sizeof(result), "{\"count\":%d,\"libs\":%s}", detectedCount, detectedLibs);
    
    return env->NewStringUTF(result);
}