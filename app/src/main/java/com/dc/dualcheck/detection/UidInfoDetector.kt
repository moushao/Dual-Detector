package com.dc.dualcheck.detection

import android.os.Process
import com.dc.dualcheck.DualAppDetector
import com.dc.dualcheck.ui.UidInfo

/**
 * UID 和 UserId 信息检测模块
 * 负责收集 UID 和 UserId 相关信息
 */
object UidInfoDetector {
    
    /**
     * 收集 UID 和 UserId 信息
     * @return UidInfo 对象
     */
    fun detect(): UidInfo {
        return UidInfo(
            uid = Process.myUid(),
            userIdByReflect = DualAppDetector.getUserIdByReflect(),
            userIdWithoutReflection = DualAppDetector.getUserId()
        )
    }
}

