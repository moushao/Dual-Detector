package com.dc.dualcheck.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.dc.dualcheck.ui.SignatureInfo
import com.dc.dualcheck.ui.ExpandableApkIntegrityCard

/**
 * 应用信息卡片组件
 * 独立模块，只负责显示应用信息（包名、数据目录、版本号、签名信息）
 */
@Composable
fun AppInfoCard(
    packageName: String,
    dataDir: String,
    signatureInfo: SignatureInfo?,
    modifier: Modifier = Modifier
) {
    if (packageName.isEmpty() && dataDir.isEmpty() && signatureInfo == null) {
        return
    }
    
    val contentColor = MaterialTheme.colorScheme.onSecondaryContainer
    StandardCard(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = contentColor
    ) {
        SectionTitle(
            text = "应用信息",
            color = contentColor
        )
        
        // 包名
        if (packageName.isNotEmpty()) {
            InfoRow(
                label = "包名",
                value = packageName,
                labelColor = contentColor.copy(alpha = 0.7f),
                valueColor = contentColor,
                valueStyle = MaterialTheme.typography.bodySmall
            )
        }
        
        // 版本号
        signatureInfo?.let { info ->
            if (packageName.isNotEmpty()) {
                SectionDivider(color = contentColor.copy(alpha = 0.2f))
            }
            InfoRow(
                label = "版本号",
                value = info.appVersionCode.toString(),
                labelColor = contentColor.copy(alpha = 0.7f),
                valueColor = contentColor,
                valueStyle = MaterialTheme.typography.bodySmall
            )
        }
        
        // 数据目录
        if (dataDir.isNotEmpty()) {
            if (packageName.isNotEmpty() || signatureInfo != null) {
                SectionDivider(color = contentColor.copy(alpha = 0.2f))
            }
            InfoRow(
                label = "数据目录",
                value = dataDir,
                labelColor = contentColor.copy(alpha = 0.7f),
                valueColor = contentColor,
                valueStyle = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                verticalAlignment = Alignment.Top
            )
        }
        
        // 签名信息（可展开/折叠）
        signatureInfo?.let { info ->
            SectionDivider(color = contentColor.copy(alpha = 0.2f))
            
            var isSignatureExpanded by remember { mutableStateOf(false) }
            
            // 签名信息标题行
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isSignatureExpanded = !isSignatureExpanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "签名信息",
                    style = MaterialTheme.typography.bodyMedium,
                    color = contentColor.copy(alpha = 0.7f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (info.originalSignature.isNotEmpty()) {
                        StatusText(
                            isPositive = info.isRepackaged,
                            positiveText = "破坏",
                            negativeText = "一致",
                            positiveColor = MaterialTheme.colorScheme.error,
                            negativeColor = Color(0xFF4CAF50),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = if (isSignatureExpanded) "收起" else "展开",
                        tint = contentColor,
                        modifier = Modifier
                            .size(18.dp)
                            .graphicsLayer {
                                rotationZ = if (isSignatureExpanded) 90f else 0f
                            }
                    )
                }
            }
            
            // 签名信息展开内容
            ExpandableContent(isExpanded = isSignatureExpanded) {
                Spacer(modifier = Modifier.height(8.dp))
                HashDisplay(
                    originalHash = info.originalSignature,
                    currentHash = info.currentSignature,
                    originalColor = contentColor.copy(alpha = 0.6f),
                    currentColor = contentColor
                )
            }
            
            // APK 完整性校验（包含 DEX、Native、Manifest 子项）
            SectionDivider(color = contentColor.copy(alpha = 0.2f))
            ExpandableApkIntegrityCard(signatureInfo = info)
        }
    }
}

