#!/bin/bash

# 从本地 APK 文件获取完整性校验哈希值
# 用法: ./get_apk_hash.sh <apk_path>

if [ $# -lt 1 ]; then
    echo "用法: $0 <apk文件路径>"
    echo ""
    echo "示例:"
    echo "  $0 /path/to/app.apk"
    exit 1
fi

APK_PATH="$1"

if [ ! -f "$APK_PATH" ]; then
    echo "错误: APK 文件不存在: $APK_PATH"
    exit 1
fi

echo "正在分析 APK 文件: $APK_PATH"
echo ""

# 检查是否有 Java 环境
if ! command -v java &> /dev/null; then
    echo "警告: 未找到 Java，部分功能可能无法使用"
    echo ""
fi

# 1. APK 文件整体哈希值
echo "=========================================="
echo "1. APK 文件整体哈希值 (SHA256)"
echo "=========================================="
if command -v shasum &> /dev/null; then
    APK_HASH=$(shasum -a 256 "$APK_PATH" | awk '{print $1}')
    echo "$APK_HASH"
elif command -v sha256sum &> /dev/null; then
    APK_HASH=$(sha256sum "$APK_PATH" | awk '{print $1}')
    echo "$APK_HASH"
else
    echo "错误: 未找到 shasum 或 sha256sum 命令"
    APK_HASH=""
fi
echo ""

# 2. DEX 文件哈希值
echo "=========================================="
echo "2. DEX 文件哈希值"
echo "=========================================="
if command -v unzip &> /dev/null; then
    # 提取所有 DEX 文件
    TEMP_DIR=$(mktemp -d)
    unzip -q "$APK_PATH" "classes*.dex" -d "$TEMP_DIR" 2>/dev/null
    
    DEX_FILES=$(find "$TEMP_DIR" -name "classes*.dex" | sort)
    
    if [ -z "$DEX_FILES" ]; then
        echo "未找到 DEX 文件"
        DEX_COMBINED=""
    else
        DEX_HASHES=""
        for dex_file in $DEX_FILES; do
            dex_name=$(basename "$dex_file")
            if command -v shasum &> /dev/null; then
                dex_hash=$(shasum -a 256 "$dex_file" | awk '{print $1}')
            elif command -v sha256sum &> /dev/null; then
                dex_hash=$(sha256sum "$dex_file" | awk '{print $1}')
            else
                dex_hash=""
            fi
            
            if [ -n "$dex_hash" ]; then
                echo "$dex_name: $dex_hash"
                DEX_HASHES="${DEX_HASHES}${dex_name}:${dex_hash}"
            fi
        done
        
        # 计算合并哈希
        if [ -n "$DEX_HASHES" ]; then
            if command -v shasum &> /dev/null; then
                DEX_COMBINED=$(echo -n "$DEX_HASHES" | shasum -a 256 | awk '{print $1}')
            elif command -v sha256sum &> /dev/null; then
                DEX_COMBINED=$(echo -n "$DEX_HASHES" | sha256sum | awk '{print $1}')
            else
                DEX_COMBINED=""
            fi
            echo ""
            echo "DEX 文件合并哈希: $DEX_COMBINED"
        fi
    fi
    
    rm -rf "$TEMP_DIR"
else
    echo "错误: 未找到 unzip 命令"
    DEX_COMBINED=""
fi
echo ""

# 3. Native 库哈希值
echo "=========================================="
echo "3. Native 库文件哈希值"
echo "=========================================="
if command -v unzip &> /dev/null; then
    TEMP_DIR=$(mktemp -d)
    unzip -q "$APK_PATH" "lib/*/*.so" -d "$TEMP_DIR" 2>/dev/null
    
    SO_FILES=$(find "$TEMP_DIR" -name "*.so" | sort)
    
    if [ -z "$SO_FILES" ]; then
        echo "未找到 Native 库文件"
        NATIVE_COMBINED=""
    else
        NATIVE_HASHES=""
        for so_file in $SO_FILES; do
            # 获取相对于 lib/ 的路径
            so_path=$(echo "$so_file" | sed "s|$TEMP_DIR/||")
            if command -v shasum &> /dev/null; then
                so_hash=$(shasum -a 256 "$so_file" | awk '{print $1}')
            elif command -v sha256sum &> /dev/null; then
                so_hash=$(sha256sum "$so_file" | awk '{print $1}')
            else
                so_hash=""
            fi
            
            if [ -n "$so_hash" ]; then
                echo "$so_path: $so_hash"
                NATIVE_HASHES="${NATIVE_HASHES}${so_path}:${so_hash}"
            fi
        done
        
        # 计算合并哈希
        if [ -n "$NATIVE_HASHES" ]; then
            if command -v shasum &> /dev/null; then
                NATIVE_COMBINED=$(echo -n "$NATIVE_HASHES" | shasum -a 256 | awk '{print $1}')
            elif command -v sha256sum &> /dev/null; then
                NATIVE_COMBINED=$(echo -n "$NATIVE_HASHES" | sha256sum | awk '{print $1}')
            else
                NATIVE_COMBINED=""
            fi
            echo ""
            echo "Native 库合并哈希: $NATIVE_COMBINED"
        fi
    fi
    
    rm -rf "$TEMP_DIR"
else
    echo "错误: 未找到 unzip 命令"
    NATIVE_COMBINED=""
fi
echo ""

# 4. AndroidManifest.xml 哈希值
echo "=========================================="
echo "4. AndroidManifest.xml 哈希值"
echo "=========================================="
if command -v unzip &> /dev/null; then
    TEMP_DIR=$(mktemp -d)
    unzip -q "$APK_PATH" "AndroidManifest.xml" -d "$TEMP_DIR" 2>/dev/null
    
    MANIFEST_FILE="$TEMP_DIR/AndroidManifest.xml"
    if [ -f "$MANIFEST_FILE" ]; then
        if command -v shasum &> /dev/null; then
            MANIFEST_HASH=$(shasum -a 256 "$MANIFEST_FILE" | awk '{print $1}')
        elif command -v sha256sum &> /dev/null; then
            MANIFEST_HASH=$(sha256sum "$MANIFEST_FILE" | awk '{print $1}')
        else
            MANIFEST_HASH=""
        fi
        
        if [ -n "$MANIFEST_HASH" ]; then
            echo "$MANIFEST_HASH"
        else
            echo "错误: 无法计算哈希值"
        fi
    else
        echo "错误: 未找到 AndroidManifest.xml"
        MANIFEST_HASH=""
    fi
    
    rm -rf "$TEMP_DIR"
else
    echo "错误: 未找到 unzip 命令"
    MANIFEST_HASH=""
fi
echo ""

# 5. 签名信息
echo "=========================================="
echo "5. APK 签名信息 (SHA256)"
echo "=========================================="
if command -v apksigner &> /dev/null; then
    # 使用 apksigner（Android SDK Build Tools）
    SIGNATURE_OUTPUT=$(apksigner verify --print-certs "$APK_PATH" 2>&1)
    SHA256_LINE=$(echo "$SIGNATURE_OUTPUT" | grep -i "SHA256:" | head -1)
    if [ -n "$SHA256_LINE" ]; then
        SHA256_VALUE=$(echo "$SHA256_LINE" | awk '{print $2}' | tr -d ':' | tr '[:upper:]' '[:lower:]')
        echo "$SHA256_VALUE"
    else
        echo "未找到签名信息"
    fi
elif command -v jarsigner &> /dev/null; then
    # 使用 jarsigner 验证（但无法直接获取 SHA256）
    echo "提示: 使用 jarsigner 无法直接获取 SHA256，建议使用 apksigner"
    jarsigner -verify -verbose -certs "$APK_PATH" 2>&1 | grep -i "SHA256" | head -3
else
    echo "提示: 未找到 apksigner 或 jarsigner，无法获取签名信息"
    echo "      可以安装 Android SDK Build Tools 或使用 keytool"
fi
echo ""

# 输出总结
echo "=========================================="
echo "总结 - 代码中使用的值"
echo "=========================================="
echo ""
echo "// 填写到 SignatureConstants.kt"
echo ""
if [ -n "$APK_HASH" ]; then
    echo "const val ORIGINAL_APK_HASH = \"$APK_HASH\""
fi
if [ -n "$DEX_COMBINED" ]; then
    echo "const val ORIGINAL_DEX_HASH = \"$DEX_COMBINED\""
fi
if [ -n "$NATIVE_COMBINED" ]; then
    echo "const val ORIGINAL_NATIVE_LIBS_HASH = \"$NATIVE_COMBINED\""
fi
if [ -n "$MANIFEST_HASH" ]; then
    echo "const val ORIGINAL_MANIFEST_HASH = \"$MANIFEST_HASH\""
fi
echo ""

