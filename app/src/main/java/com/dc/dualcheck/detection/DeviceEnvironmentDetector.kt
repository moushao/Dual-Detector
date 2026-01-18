package com.dc.dualcheck.detection

import com.dc.dualcheck.DualAppDetector

/**
 * 运行环境检测模块
 * 负责设备环境和模拟器检测
 */
object DeviceEnvironmentDetector {
    
    /**
     * 检测设备环境
     * @return DeviceInfo 对象
     */
    fun detect(): DualAppDetector.DeviceInfo {
        return DualAppDetector.detectDeviceEnvironment()
    }
}

