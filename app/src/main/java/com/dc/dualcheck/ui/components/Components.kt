package com.dc.dualcheck.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * 标准卡片容器
 * 统一卡片样式，减少重复代码
 */
@Composable
fun StandardCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    elevation: CardElevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        colors = CardDefaults.cardColors(
            containerColor = containerColor
        ),
        elevation = elevation
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

/**
 * 章节标题
 * 统一的标题样式
 */
@Composable
fun SectionTitle(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
    style: TextStyle = MaterialTheme.typography.titleMedium
) {
    Text(
        text = text,
        style = style,
        fontWeight = FontWeight.Bold,
        color = color,
        modifier = modifier.padding(bottom = 12.dp)
    )
}

/**
 * 信息行组件（Label-Value 布局）
 * 用于显示键值对信息，左右布局
 */
@Composable
fun InfoRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    labelColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    labelStyle: TextStyle = MaterialTheme.typography.bodyMedium,
    valueStyle: TextStyle = MaterialTheme.typography.bodyMedium,
    valueFontWeight: FontWeight? = FontWeight.Normal,
    maxLines: Int = Int.MAX_VALUE,
    verticalAlignment: Alignment.Vertical = Alignment.CenterVertically
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = verticalAlignment
    ) {
        Text(
            text = label,
            style = labelStyle,
            color = labelColor
        )
        Text(
            text = value,
            style = valueStyle,
            fontWeight = valueFontWeight,
            color = valueColor,
            modifier = Modifier.weight(1f, fill = false),
            maxLines = maxLines
        )
    }
}

/**
 * 分隔线组件
 * 统一的分隔线样式，包含上下间距
 */
@Composable
fun SectionDivider(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f),
    verticalPadding: PaddingValues = PaddingValues(vertical = 12.dp)
) {
    Column(modifier = modifier) {
        Spacer(modifier = Modifier.height(verticalPadding.calculateTopPadding()))
        Divider(color = color)
        Spacer(modifier = Modifier.height(verticalPadding.calculateBottomPadding()))
    }
}

/**
 * 可展开的标题行
 * 用于可折叠卡片，包含标题、状态和展开/收起图标
 */
@Composable
fun ExpandableHeader(
    title: String,
    status: String? = null,
    isExpanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    statusColor: Color? = null,
    icon: ImageVector = Icons.Default.ChevronRight,
    iconSize: Dp = 18.dp,
    useRotation: Boolean = true
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onExpandedChange(!isExpanded) },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = titleColor
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            status?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = statusColor ?: titleColor
                )
            }
            Icon(
                imageVector = icon,
                contentDescription = if (isExpanded) "收起" else "展开",
                tint = titleColor,
                modifier = Modifier
                    .size(iconSize)
                    .graphicsLayer {
                        if (useRotation) {
                            rotationZ = if (isExpanded) 90f else 0f
                        }
                    }
            )
        }
    }
}

/**
 * 可展开内容区域
 * 统一的展开/收起动画
 */
@Composable
fun ExpandableContent(
    isExpanded: Boolean,
    modifier: Modifier = Modifier,
    animationDuration: Int = 300,
    content: @Composable ColumnScope.() -> Unit
) {
    AnimatedVisibility(
        visible = isExpanded,
        modifier = modifier,
        enter = expandVertically(animationSpec = tween(animationDuration)),
        exit = shrinkVertically(animationSpec = tween(animationDuration))
    ) {
        Column(content = content)
    }
}

/**
 * 状态文本组件
 * 用于显示"一致"/"破坏"、"阳性"/"阴性"等状态
 */
@Composable
fun StatusText(
    isPositive: Boolean,
    positiveText: String = "阳性 +",
    negativeText: String = "阴性",
    modifier: Modifier = Modifier,
    positiveColor: Color = MaterialTheme.colorScheme.error,
    negativeColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
    style: TextStyle = MaterialTheme.typography.titleMedium
) {
    Text(
        text = if (isPositive) positiveText else negativeText,
        style = style,
        fontWeight = FontWeight.Bold,
        color = if (isPositive) positiveColor else negativeColor,
        modifier = modifier
    )
}

/**
 * 哈希值显示组件
 * 用于显示"原始: xxx"和"当前: xxx"格式的哈希值
 */
@Composable
fun HashDisplay(
    originalHash: String,
    currentHash: String,
    modifier: Modifier = Modifier,
    originalLabel: String = "原始",
    currentLabel: String = "当前",
    originalColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
    currentColor: Color = MaterialTheme.colorScheme.onSurface,
    originalEmptyColor: Color = Color(0xFFFFA500), // 橙色/黄色
    emptyValue: String = "未设置",
    maxLines: Int = 2,
    style: TextStyle = MaterialTheme.typography.labelMedium
) {
    Column(modifier = modifier) {
        Text(
            text = "$originalLabel: $originalHash",
            style = style,
            color = if (originalHash == emptyValue) originalEmptyColor else originalColor,
            maxLines = maxLines
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "$currentLabel: $currentHash",
            style = style,
            color = currentColor,
            maxLines = maxLines
        )
    }
}

/**
 * 完整性状态行
 * 用于显示完整性校验的状态（一致/破坏）
 */
@Composable
fun IntegrityStatusRow(
    label: String,
    isModified: Boolean,
    modifier: Modifier = Modifier,
    labelColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
    modifiedColor: Color = MaterialTheme.colorScheme.error,
    consistentColor: Color = Color(0xFF4CAF50), // 绿色
    modifiedText: String = "破坏",
    consistentText: String = "一致"
) {
    val statusColor = if (isModified) modifiedColor else consistentColor
    
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = labelColor
        )
        Text(
            text = if (isModified) modifiedText else consistentText,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = statusColor
        )
    }
}

