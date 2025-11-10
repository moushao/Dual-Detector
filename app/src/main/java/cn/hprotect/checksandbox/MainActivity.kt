package cn.hprotect.checksandbox

/**
 * 临时包装类，用于匹配原始 SO 文件中的 JNI 函数名
 * JNI 函数名：Java_cn_hprotect_checksandbox_MainActivity_isDualAppNative
 * 
 * 注意：这个类只是为了匹配 SO 文件中的 JNI 函数名
 * 库的加载由 com.dc.dualcheck.DualAppDetector 负责
 */
class MainActivity {
    companion object {
        /**
         * Native 方法：检测用户级多开
         * JNI 函数名：Java_cn_hprotect_checksandbox_MainActivity_isDualAppNative
         * 
         * 注意：调用此方法前，需要先加载 native-lib 库
         */
        @JvmStatic
        external fun isDualAppNative(path: String): Boolean
    }
}

