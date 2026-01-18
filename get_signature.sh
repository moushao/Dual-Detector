#!/bin/bash

# 获取 keystore 的 SHA256 签名信息
# 用法: ./get_signature.sh <keystore_path> [alias]

if [ $# -lt 1 ]; then
    echo "用法: $0 <keystore_path> [alias]"
    echo ""
    echo "示例:"
    echo "  $0 /path/to/keystore.jks"
    echo "  $0 /path/to/keystore.jks myalias"
    exit 1
fi

KEYSTORE_PATH="$1"
ALIAS="${2:-}"

if [ ! -f "$KEYSTORE_PATH" ]; then
    echo "错误: keystore 文件不存在: $KEYSTORE_PATH"
    exit 1
fi

echo "正在获取签名信息..."
echo "提示: 需要输入 keystore 密码"
echo ""

if [ -z "$ALIAS" ]; then
    # 没有指定别名，列出所有别名
    echo "未指定别名，先列出所有别名："
    keytool -list -keystore "$KEYSTORE_PATH" 2>/dev/null | grep -E "^[^ ].*," | head -1
    echo ""
    echo "请使用以下命令并指定别名："
    echo "  $0 $KEYSTORE_PATH <alias>"
    exit 1
fi

# 获取 SHA256
SHA256_OUTPUT=$(keytool -list -v -keystore "$KEYSTORE_PATH" -alias "$ALIAS" 2>&1)

if [ $? -ne 0 ]; then
    echo "错误: 无法读取 keystore，请检查路径和别名是否正确"
    exit 1
fi

# 提取 SHA256 值
SHA256=$(echo "$SHA256_OUTPUT" | grep -i "SHA256:" | head -1 | awk '{print $2}')

if [ -z "$SHA256" ]; then
    echo "错误: 未找到 SHA256 指纹"
    echo ""
    echo "完整输出："
    echo "$SHA256_OUTPUT"
    exit 1
fi

# 去除冒号和空格，转换为小写
SHA256_CLEAN=$(echo "$SHA256" | tr -d ':' | tr -d ' ' | tr '[:upper:]' '[:lower:]')

echo ""
echo "=========================================="
echo "SHA256 签名（原始格式）:"
echo "$SHA256"
echo ""
echo "SHA256 签名（代码格式）:"
echo "$SHA256_CLEAN"
echo "=========================================="
echo ""
echo "请将以下值填写到 SignatureConstants.kt 的 ORIGINAL_SIGNATURE 中："
echo ""
echo "const val ORIGINAL_SIGNATURE = \"$SHA256_CLEAN\""
echo ""

