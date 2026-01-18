package com.dc.dualcheck.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dc.dualcheck.DualAppDetector
import com.dc.dualcheck.ui.DeviceInfoRow
import com.dc.dualcheck.ui.ArchitectureInfoRow

/**
 * 运行环境卡片组件
 * 独立模块，只负责显示设备环境信息
 */
@Composable
fun DeviceEnvironmentCard(
    deviceInfo: DualAppDetector.DeviceInfo,
    modifier: Modifier = Modifier
) {
    var isExpanded by remember { mutableStateOf(false) }
    val containerColor = if (deviceInfo.isEmulator) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.tertiaryContainer
    }
    val contentColor = if (deviceInfo.isEmulator) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onTertiaryContainer
    }

    StandardCard(
        modifier = modifier,
        containerColor = containerColor,
        contentColor = contentColor
    ) {
        // 可点击的标题行
        ExpandableHeader(
            title = "运行环境",
            status = deviceInfo.deviceType,
            isExpanded = isExpanded,
            onExpandedChange = { isExpanded = it },
            titleColor = contentColor,
            statusColor = contentColor
        )

        // 可折叠的内容
        ExpandableContent(isExpanded = isExpanded) {
            SectionDivider(color = contentColor.copy(alpha = 0.2f))

            // 真机和模拟器都显示全部信息
            DeviceInfoRow("制造商", deviceInfo.manufacturer, isEmulator = deviceInfo.isEmulator)
            DeviceInfoRow("品牌", deviceInfo.brand, isEmulator = deviceInfo.isEmulator)
            DeviceInfoRow("型号", deviceInfo.model, isEmulator = deviceInfo.isEmulator)
            DeviceInfoRow("硬件", deviceInfo.hardware, isEmulator = deviceInfo.isEmulator)
            DeviceInfoRow("设备", deviceInfo.device, isEmulator = deviceInfo.isEmulator)
            DeviceInfoRow("产品", deviceInfo.product, isEmulator = deviceInfo.isEmulator)
            DeviceInfoRow("主板", deviceInfo.board, isEmulator = deviceInfo.isEmulator)
            DeviceInfoRow("Android版本", deviceInfo.androidVersion, isEmulator = deviceInfo.isEmulator)
            DeviceInfoRow("SDK版本", deviceInfo.sdkInt.toString(), isEmulator = deviceInfo.isEmulator)
            // 架构信息（显示当前使用的架构和所有支持的架构）
            ArchitectureInfoRow(
                supportedAbis = deviceInfo.supportedAbis,
                currentArchitecture = deviceInfo.currentArchitecture,
                isEmulator = deviceInfo.isEmulator
            )
            
            // 所有检测项信息（真机和模拟器都显示）
            // SectionDivider(color = contentColor.copy(alpha = 0.2f))
            
            // Column(modifier = Modifier.fillMaxWidth()) {
            //     Text(
            //         text = "所有检测项信息:",
            //         style = MaterialTheme.typography.bodyMedium,
            //         fontWeight = FontWeight.Bold,
            //         color = contentColor.copy(alpha = 0.7f),
            //         modifier = Modifier.padding(bottom = 8.dp)
            //     )
            //     Text(
            //         text = deviceInfo.allDetectionInfo,
            //         style = MaterialTheme.typography.bodySmall,
            //         color = contentColor,
            //         modifier = Modifier.fillMaxWidth()
            //     )
            // }
        }
    }
}

