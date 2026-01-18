package com.dc.dualcheck.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dc.dualcheck.DualAppDetector
import com.dc.dualcheck.ui.theme.DualCheckdemoTheme
import com.dc.dualcheck.ui.components.*

@Composable
fun DualAppDetectionScreen(
    viewModel: DualAppDetectionViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()

    DualCheckdemoTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "多开检测",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 24.dp)
                )

                // 运行环境模块
                uiState.deviceInfo?.let { deviceInfo ->
                    DeviceEnvironmentCard(deviceInfo = deviceInfo)
                }

                // 应用信息模块
                AppInfoCard(
                    packageName = uiState.packageName,
                    dataDir = uiState.dataDir,
                    signatureInfo = uiState.signatureInfo
                )

                // UID 和 UserId 信息模块
                uiState.uidInfo?.let { uidInfo ->
                    UidInfoCard(uidInfo = uidInfo)
                }

                // 多开检测结果模块
                if (uiState.isLoading) {
                    CircularProgressIndicator(modifier = Modifier.padding(24.dp))
                } else if (uiState.results.isNotEmpty()) {
                    DualAppDetectionCard(results = uiState.results)
                }

                Button(
                    onClick = { viewModel.performDetection() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp, bottom = 80.dp)
                ) {
                    Text("重新检测")
                }
            }
        }
    }
}


@Composable
fun DeviceInfoRow(label: String, value: String, isEmulator: Boolean = false) {
    val textColor = if (isEmulator) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onTertiaryContainer
    }
    
    InfoRow(
        label = "$label:",
        value = value,
        labelColor = textColor.copy(alpha = 0.7f),
        valueColor = textColor,
        valueFontWeight = FontWeight.Medium
    )
}

@Composable
fun ArchitectureInfoRow(
    supportedAbis: List<String>, 
    currentArchitecture: String? = null,
    isEmulator: Boolean = false
) {
    val textColor = if (isEmulator) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onTertiaryContainer
    }
    
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        // 显示当前使用的架构
        if (currentArchitecture != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "当前架构:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = textColor.copy(alpha = 0.7f)
                )
                Text(
                    text = currentArchitecture,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.Red
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
        
        // 显示所有支持的架构
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "所有架构:",
                style = MaterialTheme.typography.bodyMedium,
                color = textColor.copy(alpha = 0.7f)
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                supportedAbis.forEachIndexed { index, abi ->
                    // 如果当前架构已知，用红色标注当前使用的架构；否则标注第一个（主架构）
                    val isCurrentArch = currentArchitecture != null && abi == currentArchitecture
                    val isPrimaryArch = currentArchitecture == null && index == 0
                    val shouldHighlight = isCurrentArch || isPrimaryArch
                    
                    Text(
                        text = abi,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (shouldHighlight) FontWeight.Bold else FontWeight.Medium,
                        color = if (shouldHighlight) Color.Red else textColor
                    )
                    if (index < supportedAbis.size - 1) {
                        Text(
                            text = ",",
                            style = MaterialTheme.typography.bodyMedium,
                            color = textColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun IntegrityCheckRow(
    label: String,
    isModified: Boolean,
    textColor: Color
) {
    IntegrityStatusRow(
        label = label,
        isModified = isModified,
        labelColor = textColor.copy(alpha = 0.7f)
    )
}

@Composable
fun DetectionResultCard(result: DetectionResult) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (result.isDual) {
                MaterialTheme.colorScheme.errorContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = result.label,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium
                )
                if (!result.isSupported) {
                    Text(
                        text = "不支持",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }

            Text(
                text = if (result.isDual) "阳性 +" else if (result.isSupported) "阴性" else "不支持",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = if (result.isDual) {
                    MaterialTheme.colorScheme.onErrorContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}

@Composable
fun ExpandableApkIntegrityCard(signatureInfo: SignatureInfo) {
    var isApkExpanded by remember { mutableStateOf(false) }
    var isDexExpanded by remember { mutableStateOf(false) }
    var isNativeExpanded by remember { mutableStateOf(false) }
    var isManifestExpanded by remember { mutableStateOf(false) }
    
    val textColor = MaterialTheme.colorScheme.onSecondaryContainer
    
    // APK 文件完整性主项
    val isApkModified = signatureInfo.originalApkHash != "未设置" && signatureInfo.isApkFileModified
    
    Column(modifier = Modifier.fillMaxWidth()) {
        // APK 文件完整性标题行（可展开/折叠）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { isApkExpanded = !isApkExpanded },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "APK 文件完整性",
                style = MaterialTheme.typography.bodyMedium,
                color = textColor.copy(alpha = 0.7f)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusText(
                    isPositive = isApkModified,
                    positiveText = "破坏",
                    negativeText = "一致",
                    positiveColor = MaterialTheme.colorScheme.error,
                    negativeColor = Color(0xFF4CAF50),
                    style = MaterialTheme.typography.bodyMedium
                )
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = if (isApkExpanded) "收起" else "展开",
                    tint = textColor,
                    modifier = Modifier
                        .size(18.dp)
                        .graphicsLayer {
                            rotationZ = if (isApkExpanded) 90f else 0f
                        }
                )
            }
        }
        
        // APK 文件完整性展开内容
        ExpandableContent(isExpanded = isApkExpanded) {
            Spacer(modifier = Modifier.height(8.dp))
            HashDisplay(
                originalHash = signatureInfo.originalApkHash,
                currentHash = signatureInfo.apkFileHash,
                originalColor = textColor.copy(alpha = 0.6f),
                currentColor = textColor
            )
        }
        
        SectionDivider(color = textColor.copy(alpha = 0.2f))
        
        // DEX 文件完整性子项
        ExpandableIntegritySubItem(
            label = "DEX 文件完整性",
            isModified = signatureInfo.originalDexHash != "未设置" && signatureInfo.isDexFilesModified,
            originalHash = signatureInfo.originalDexHash,
            currentHash = signatureInfo.dexFilesHash,
            isExpanded = isDexExpanded,
            onExpandedChange = { isDexExpanded = it },
            textColor = textColor
        )
        
        SectionDivider(
            color = textColor.copy(alpha = 0.15f),
            verticalPadding = PaddingValues(vertical = 8.dp)
        )
        
        // Native 库完整性子项
        ExpandableIntegritySubItem(
            label = "Native 库完整性",
            isModified = signatureInfo.originalNativeLibsHash != "未设置" && signatureInfo.isNativeLibsModified,
            originalHash = signatureInfo.originalNativeLibsHash,
            currentHash = signatureInfo.nativeLibsHash,
            isExpanded = isNativeExpanded,
            onExpandedChange = { isNativeExpanded = it },
            textColor = textColor,
            showInfoIcon = true
        )
        
        SectionDivider(
            color = textColor.copy(alpha = 0.15f),
            verticalPadding = PaddingValues(vertical = 8.dp)
        )
        
        // Manifest 完整性子项
        ExpandableIntegritySubItem(
            label = "Manifest 完整性",
            isModified = signatureInfo.originalManifestHash != "未设置" && signatureInfo.isManifestModified,
            originalHash = signatureInfo.originalManifestHash,
            currentHash = signatureInfo.manifestHash,
            isExpanded = isManifestExpanded,
            onExpandedChange = { isManifestExpanded = it },
            textColor = textColor
        )
    }
}

@Composable
fun ExpandableIntegritySubItem(
    label: String,
    isModified: Boolean,
    originalHash: String,
    currentHash: String,
    isExpanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    textColor: Color,
    showInfoIcon: Boolean = false
) {
    Column {
        // 子项标题行（可点击展开/收起）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onExpandedChange(!isExpanded) },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = textColor.copy(alpha = 0.7f)
                )
                if (showInfoIcon) {
                    Spacer(modifier = Modifier.width(4.dp))
                    var showTooltip by remember { mutableStateOf(false) }
                    Box {
                        IconButton(
                            onClick = { showTooltip = !showTooltip },
                            modifier = Modifier.size(20.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "提示",
                                modifier = Modifier.size(16.dp),
                                tint = textColor.copy(alpha = 0.6f)
                            )
                        }
                        if (showTooltip) {
                            androidx.compose.ui.window.Popup(
                                onDismissRequest = { showTooltip = false },
                                alignment = Alignment.BottomStart,
                                offset = androidx.compose.ui.unit.IntOffset(0, 40)
                            ) {
                                Card(
                                    modifier = Modifier
                                        .widthIn(max = 280.dp)
                                        .padding(8.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                                    ),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                                ) {
                                    Text(
                                        text = "由于代码中 ZipFile.entries() 的遍历顺序与脚本中 find | sort 的顺序不同，会导致两者结果不一致",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusText(
                    isPositive = isModified,
                    positiveText = "破坏",
                    negativeText = "一致",
                    positiveColor = MaterialTheme.colorScheme.error,
                    negativeColor = Color(0xFF4CAF50),
                    style = MaterialTheme.typography.bodyMedium
                )
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = if (isExpanded) "收起" else "展开",
                    tint = textColor,
                    modifier = Modifier
                        .size(18.dp)
                        .graphicsLayer {
                            rotationZ = if (isExpanded) 90f else 0f
                        }
                )
            }
        }
        
        // 子项展开内容（显示原始值和当前值）
        ExpandableContent(isExpanded = isExpanded) {
            HashDisplay(
                originalHash = originalHash,
                currentHash = currentHash,
                modifier = Modifier.padding(start = 16.dp, top = 8.dp),
                originalColor = textColor.copy(alpha = 0.6f),
                currentColor = textColor,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 3
            )
        }
    }
}

