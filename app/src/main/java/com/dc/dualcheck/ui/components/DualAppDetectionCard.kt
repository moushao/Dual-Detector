package com.dc.dualcheck.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dc.dualcheck.ui.DetectionResult

/**
 * 多开检测结果卡片组件
 * 独立模块，只负责显示多开检测结果
 */
@Composable
fun DualAppDetectionCard(
    results: List<DetectionResult>,
    modifier: Modifier = Modifier
) {
    var isExpanded by remember { mutableStateOf(true) } // 默认展开
    
    // 使用自定义浅绿色背景
    val customBackgroundColor = Color(0xFFE8F5E9) // 浅绿色
    val customTextColor = Color(0xFF1B5E20) // 深绿色文字
    
    StandardCard(
        modifier = modifier,
        containerColor = customBackgroundColor,
        contentColor = customTextColor
    ) {
        // 可点击的标题行
        ExpandableHeader(
            title = "多开检测结果",
            isExpanded = isExpanded,
            onExpandedChange = { isExpanded = it },
            titleColor = customTextColor,
            icon = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
            iconSize = 20.dp,
            useRotation = false
        )

        // 可折叠的内容
        ExpandableContent(isExpanded = isExpanded) {
            SectionDivider(color = customTextColor.copy(alpha = 0.2f))
            
            // 显示所有检测结果
            results.forEachIndexed { index, result ->
                DetectionResultRow(result = result, textColor = customTextColor)
                // 添加分隔线（最后一个不添加）
                if (index < results.size - 1) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Divider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        color = customTextColor.copy(alpha = 0.15f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun DetectionResultRow(result: DetectionResult, textColor: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = result.label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = textColor
            )
            if (!result.isSupported) {
                if (result.errorMessage != null) {
                    // 显示失败原因（红色）
                    Text(
                        text = result.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                } else {
                    Text(
                        text = "不支持",
                        style = MaterialTheme.typography.bodySmall,
                        color = textColor.copy(alpha = 0.6f),
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }

        StatusText(
            isPositive = result.isDual,
            positiveText = "阳性 +",
            negativeText = if (result.isSupported) "阴性" else "不支持",
            positiveColor = MaterialTheme.colorScheme.error,
            negativeColor = textColor.copy(alpha = 0.8f)
        )
    }
}

