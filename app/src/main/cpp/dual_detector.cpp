#include <jni.h>
#include <string>
#include <unistd.h>
#include <sys/stat.h>
#include <cstring>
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
 * Native 方法：获取当前应用实际使用的 CPU 架构
 * 
 * 通过预处理器宏判断编译时的架构，这是最准确的方法
 * 因为 native 代码在编译时就确定了架构
 * 
 * JNI 函数名：Java_com_dc_dualcheck_DualAppDetector_getCurrentArchitecture
 * 
 * @param env JNI 环境指针
 * @param thiz Java 对象（静态方法中通常为 null）
 * @return 当前架构字符串，如 "arm64-v8a", "armeabi-v7a", "x86", "x86_64"
 */
extern "C" JNIEXPORT jstring JNICALL
Java_com_dc_dualcheck_DualAppDetector_getCurrentArchitecture(
    JNIEnv *env,
    jobject thiz) {
    
    const char* arch = nullptr;
    
    // 使用预处理器宏判断架构
    // 这些宏在编译时就已经确定，无法被运行时修改
#if defined(__aarch64__) || defined(_M_ARM64)
    arch = "arm64-v8a";
#elif defined(__arm__) || defined(_M_ARM)
    arch = "armeabi-v7a";
#elif defined(__i386__) || defined(_M_IX86)
    arch = "x86";
#elif defined(__x86_64__) || defined(_M_X64)
    arch = "x86_64";
#else
    arch = "unknown";
#endif
    
    LOGD("getCurrentArchitecture: %s", arch);
    return env->NewStringUTF(arch);
}