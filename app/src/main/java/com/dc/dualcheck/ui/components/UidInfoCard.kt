package com.dc.dualcheck.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dc.dualcheck.ui.UidInfo

/**
 * UID 和 UserId 信息卡片组件
 * 独立模块，只负责显示 UID 和 UserId 信息
 */
@Composable
fun UidInfoCard(
    uidInfo: UidInfo,
    modifier: Modifier = Modifier
) {
    val contentColor = MaterialTheme.colorScheme.onSurfaceVariant
    StandardCard(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = contentColor
    ) {
        SectionTitle(
            text = "UID 和 UserId 信息",
            color = contentColor
        )
        
        SectionDivider(color = contentColor.copy(alpha = 0.2f))
        
        // UID
        InfoRow(
            label = "UID",
            value = uidInfo.uid.toString(),
            labelColor = contentColor.copy(alpha = 0.7f),
            valueColor = contentColor,
            valueFontWeight = FontWeight.Bold
        )
        
        Spacer(modifier = Modifier.height(10.dp))
        
        // getUserIdByReflect
        InfoRow(
            label = "反射获取",
            value = uidInfo.userIdByReflect.toString(),
            labelColor = contentColor.copy(alpha = 0.7f),
            valueColor = contentColor,
            valueFontWeight = FontWeight.Bold
        )
        
        // getUserIdWithoutReflection
        uidInfo.userIdWithoutReflection.forEach { (method, userId) ->
            Spacer(modifier = Modifier.height(10.dp))
            InfoRow(
                label = method,
                value = userId.toString(),
                labelColor = contentColor.copy(alpha = 0.7f),
                valueColor = contentColor,
                labelStyle = MaterialTheme.typography.bodySmall,
                valueFontWeight = FontWeight.Bold
            )
        }
    }
}

