#!/bin/bash

# APK 克隆脚本
# 用途：通过反编译、修改包名、重新打包和签名来克隆一个 APK
# 用法: ./clone_apk.sh <原始APK路径> <新包名> [签名密钥库路径] [密钥库别名] [密钥库密码]

set -e  # 遇到错误立即退出

# 颜色输出
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# 打印带颜色的消息
print_info() {
    echo -e "${BLUE}[INFO]${NC} $1"
}

print_success() {
    echo -e "${GREEN}[SUCCESS]${NC} $1"
}

print_warning() {
    echo -e "${YELLOW}[WARNING]${NC} $1"
}

print_error() {
    echo -e "${RED}[ERROR]${NC} $1"
}

# 检查参数
if [ $# -lt 2 ]; then
    echo "用法: $0 <原始APK路径> <新包名> [签名密钥库路径] [密钥库别名] [密钥库密码]"
    echo ""
    echo "参数说明:"
    echo "  原始APK路径    : 要克隆的原始 APK 文件路径"
    echo "  新包名         : 克隆后的新包名（如: com.example.app.clone）"
    echo "  签名密钥库路径 : (可选) 用于签名的 .jks 或 .keystore 文件路径"
    echo "  密钥库别名     : (可选) 密钥库别名"
    echo "  密钥库密码     : (可选) 密钥库密码"
    echo ""
    echo "示例:"
    echo "  $0 app.apk com.example.app.clone"
    echo "  $0 app.apk com.example.app.clone dual_detector.jks dual_detector password123"
    exit 1
fi

ORIGINAL_APK="$1"
NEW_PACKAGE_NAME="$2"
KEYSTORE_PATH="${3:-}"
KEYSTORE_ALIAS="${4:-}"
KEYSTORE_PASSWORD="${5:-}"

# 检查原始 APK 是否存在
if [ ! -f "$ORIGINAL_APK" ]; then
    print_error "原始 APK 文件不存在: $ORIGINAL_APK"
    exit 1
fi

# 验证包名格式
if [[ ! "$NEW_PACKAGE_NAME" =~ ^[a-z][a-z0-9_]*(\.[a-z][a-z0-9_]*)*$ ]]; then
    print_error "包名格式不正确: $NEW_PACKAGE_NAME"
    print_error "包名应该符合 Java 包名规范（如: com.example.app.clone）"
    exit 1
fi

print_info "开始克隆 APK..."
print_info "原始 APK: $ORIGINAL_APK"
print_info "新包名: $NEW_PACKAGE_NAME"

# 创建工作目录
WORK_DIR="apk_clone_work_$(date +%s)"
DECOMPILE_DIR="$WORK_DIR/decompile"
OUTPUT_DIR="$WORK_DIR/output"

mkdir -p "$DECOMPILE_DIR"
mkdir -p "$OUTPUT_DIR"

# 清理函数
cleanup() {
    if [ "$?" -ne 0 ]; then
        print_warning "发生错误，清理工作目录..."
    fi
    # 注释掉自动清理，方便调试
    # rm -rf "$WORK_DIR"
}

trap cleanup EXIT

# 检查必要的工具
print_info "检查必要的工具..."

check_tool() {
    if ! command -v "$1" &> /dev/null; then
        print_error "$1 未安装"
        print_info "请安装 $1:"
        case "$1" in
            apktool)
                echo "  macOS: brew install apktool"
                echo "  Linux: sudo apt-get install apktool 或从 https://ibotpeaches.github.io/Apktool/ 下载"
                ;;
            zipalign)
                echo "  macOS: 通常包含在 Android SDK 中"
                echo "  Linux: sudo apt-get install zipalign"
                ;;
            apksigner|jarsigner)
                echo "  通常包含在 Android SDK 或 JDK 中"
                ;;
        esac
        exit 1
    fi
}

check_tool apktool

# 检查签名工具（至少需要一个）
if [ -n "$KEYSTORE_PATH" ]; then
    if [ ! -f "$KEYSTORE_PATH" ]; then
        print_error "签名密钥库文件不存在: $KEYSTORE_PATH"
        exit 1
    fi
    
    # 优先使用 apksigner（Android SDK Build Tools）
    if command -v apksigner &> /dev/null; then
        SIGN_TOOL="apksigner"
        print_info "使用 apksigner 进行签名"
    elif command -v jarsigner &> /dev/null; then
        SIGN_TOOL="jarsigner"
        print_info "使用 jarsigner 进行签名"
    else
        print_warning "未找到签名工具（apksigner 或 jarsigner），将生成未签名的 APK"
        SIGN_TOOL=""
    fi
else
    print_warning "未提供签名密钥库，将生成未签名的 APK"
    SIGN_TOOL=""
fi

# 步骤 1: 反编译 APK
print_info "步骤 1/5: 反编译 APK..."
apktool d -f -o "$DECOMPILE_DIR" "$ORIGINAL_APK" > /dev/null 2>&1 || {
    print_error "反编译失败"
    exit 1
}
print_success "反编译完成"

# 步骤 2: 修改包名
print_info "步骤 2/5: 修改包名..."

# 获取原始包名（兼容 macOS 和 Linux）
# macOS 的 grep 不支持 -P 选项，使用 sed 替代
ORIGINAL_PACKAGE=$(grep 'package=' "$DECOMPILE_DIR/AndroidManifest.xml" | head -1 | sed -n 's/.*package="\([^"]*\)".*/\1/p')
if [ -z "$ORIGINAL_PACKAGE" ]; then
    print_error "无法从 AndroidManifest.xml 中提取原始包名"
    print_info "尝试查看 AndroidManifest.xml 内容..."
    head -5 "$DECOMPILE_DIR/AndroidManifest.xml" || true
    exit 1
fi

print_info "原始包名: $ORIGINAL_PACKAGE"
print_info "新包名: $NEW_PACKAGE_NAME"

# 修改 AndroidManifest.xml
MANIFEST_FILE="$DECOMPILE_DIR/AndroidManifest.xml"
if [ ! -f "$MANIFEST_FILE" ]; then
    print_error "AndroidManifest.xml 不存在"
    exit 1
fi

# 备份原始文件
cp "$MANIFEST_FILE" "$MANIFEST_FILE.bak"

# 替换包名（使用 sed，兼容 macOS 和 Linux）
if [[ "$OSTYPE" == "darwin"* ]]; then
    # macOS
    sed -i '' "s/package=\"$ORIGINAL_PACKAGE\"/package=\"$NEW_PACKAGE_NAME\"/g" "$MANIFEST_FILE"
    # 替换所有引用原始包名的地方
    sed -i '' "s/$ORIGINAL_PACKAGE/$NEW_PACKAGE_NAME/g" "$MANIFEST_FILE"
else
    # Linux
    sed -i "s/package=\"$ORIGINAL_PACKAGE\"/package=\"$NEW_PACKAGE_NAME\"/g" "$MANIFEST_FILE"
    sed -i "s/$ORIGINAL_PACKAGE/$NEW_PACKAGE_NAME/g" "$MANIFEST_FILE"
fi

print_success "包名修改完成"

# 步骤 3: 修改资源文件中的包名引用（可选但推荐）
print_info "步骤 3/5: 修改资源文件中的包名引用..."

# 修改 smali 文件中的包名（处理所有 smali 目录：smali, smali_classes2, smali_classes3 等）
ORIGINAL_PACKAGE_PATH=$(echo "$ORIGINAL_PACKAGE" | tr '.' '/')
NEW_PACKAGE_PATH=$(echo "$NEW_PACKAGE_NAME" | tr '.' '/')

# 查找所有 smali 目录
SMALI_DIRS=$(find "$DECOMPILE_DIR" -maxdepth 1 -type d -name "smali*" 2>/dev/null)

if [ -n "$SMALI_DIRS" ]; then
    print_info "找到 smali 目录，开始修改包名引用..."
    
    for SMALI_DIR in $SMALI_DIRS; do
        print_info "处理目录: $(basename "$SMALI_DIR")"
        
        # 重命名 smali 目录结构
        if [ -d "$SMALI_DIR/$ORIGINAL_PACKAGE_PATH" ]; then
            mkdir -p "$SMALI_DIR/$(dirname "$NEW_PACKAGE_PATH")"
            mv "$SMALI_DIR/$ORIGINAL_PACKAGE_PATH" "$SMALI_DIR/$NEW_PACKAGE_PATH" 2>/dev/null || {
                print_warning "无法移动目录 $SMALI_DIR/$ORIGINAL_PACKAGE_PATH，可能已存在或正在使用"
            }
        fi
        
        # 替换 smali 文件中的包名引用（使用 L 前缀，这是 smali 语法）
        # 替换类引用：Lcom/example/app/ClassName; -> Lcom/test/dual/ClassName;
        find "$SMALI_DIR" -type f -name "*.smali" -exec sed -i.bak "s|L$ORIGINAL_PACKAGE_PATH/|L$NEW_PACKAGE_PATH/|g" {} \; 2>/dev/null || true
        find "$SMALI_DIR" -type f -name "*.smali" -exec sed -i.bak "s|L$ORIGINAL_PACKAGE_PATH;|L$NEW_PACKAGE_PATH;|g" {} \; 2>/dev/null || true
        
        # 替换类定义中的包名
        find "$SMALI_DIR" -type f -name "*.smali" -exec sed -i.bak "s|\.class.*L$ORIGINAL_PACKAGE_PATH|\.class.*L$NEW_PACKAGE_PATH|g" {} \; 2>/dev/null || true
        
        # 清理备份文件
        find "$SMALI_DIR" -type f -name "*.smali.bak" -delete 2>/dev/null || true
    done
else
    print_warning "未找到 smali 目录"
fi

# 修改其他可能的包名引用
find "$DECOMPILE_DIR" -type f \( -name "*.xml" -o -name "*.txt" \) -exec sed -i.bak "s/$ORIGINAL_PACKAGE/$NEW_PACKAGE_NAME/g" {} \; 2>/dev/null || true
find "$DECOMPILE_DIR" -type f -name "*.bak" -delete 2>/dev/null || true

print_success "资源文件修改完成"

# 步骤 4: 重新打包 APK
print_info "步骤 4/5: 重新打包 APK..."
UNSIGNED_APK="$OUTPUT_DIR/${NEW_PACKAGE_NAME//./_}_unsigned.apk"
apktool b -o "$UNSIGNED_APK" "$DECOMPILE_DIR" > /dev/null 2>&1 || {
    print_error "重新打包失败"
    exit 1
}
print_success "重新打包完成: $UNSIGNED_APK"

# 步骤 5: 对齐和签名 APK
print_info "步骤 5/5: 对齐和签名 APK..."

# 对齐 APK（优化）
ALIGNED_APK="$OUTPUT_DIR/${NEW_PACKAGE_NAME//./_}_aligned.apk"
if command -v zipalign &> /dev/null; then
    zipalign -v -p 4 "$UNSIGNED_APK" "$ALIGNED_APK" > /dev/null 2>&1 || {
        print_warning "APK 对齐失败，使用未对齐的版本"
        ALIGNED_APK="$UNSIGNED_APK"
    }
    print_success "APK 对齐完成"
else
    print_warning "zipalign 未找到，跳过对齐步骤"
    ALIGNED_APK="$UNSIGNED_APK"
fi

# 签名 APK
FINAL_APK="$OUTPUT_DIR/${NEW_PACKAGE_NAME//./_}_signed.apk"
if [ -n "$SIGN_TOOL" ] && [ -n "$KEYSTORE_PATH" ]; then
    if [ "$SIGN_TOOL" = "apksigner" ]; then
        # 使用 apksigner（推荐）
        if [ -z "$KEYSTORE_ALIAS" ] || [ -z "$KEYSTORE_PASSWORD" ]; then
            print_warning "未提供密钥库别名或密码，尝试使用默认值"
            KEYSTORE_ALIAS="${KEYSTORE_ALIAS:-androiddebugkey}"
            KEYSTORE_PASSWORD="${KEYSTORE_PASSWORD:-android}"
        fi
        
        apksigner sign \
            --ks "$KEYSTORE_PATH" \
            --ks-key-alias "$KEYSTORE_ALIAS" \
            --ks-pass "pass:$KEYSTORE_PASSWORD" \
            --out "$FINAL_APK" \
            "$ALIGNED_APK" > /dev/null 2>&1 || {
            print_error "APK 签名失败"
            exit 1
        }
        print_success "APK 签名完成（使用 apksigner）"
    elif [ "$SIGN_TOOL" = "jarsigner" ]; then
        # 使用 jarsigner（备选）
        if [ -z "$KEYSTORE_ALIAS" ] || [ -z "$KEYSTORE_PASSWORD" ]; then
            print_warning "未提供密钥库别名或密码，尝试使用默认值"
            KEYSTORE_ALIAS="${KEYSTORE_ALIAS:-androiddebugkey}"
            KEYSTORE_PASSWORD="${KEYSTORE_PASSWORD:-android}"
        fi
        
        jarsigner -verbose \
            -sigalg SHA256withRSA \
            -digestalg SHA-256 \
            -keystore "$KEYSTORE_PATH" \
            -storepass "$KEYSTORE_PASSWORD" \
            "$ALIGNED_APK" \
            "$KEYSTORE_ALIAS" > /dev/null 2>&1 || {
            print_error "APK 签名失败"
            exit 1
        }
        
        cp "$ALIGNED_APK" "$FINAL_APK"
        print_success "APK 签名完成（使用 jarsigner）"
    fi
else
    # 未签名版本
    cp "$ALIGNED_APK" "$FINAL_APK"
    print_warning "APK 未签名，需要手动签名才能安装"
fi

# 输出结果
echo ""
print_success "=========================================="
print_success "APK 克隆完成！"
print_success "=========================================="
echo ""
print_info "输出文件:"
echo "  - 未签名 APK: $UNSIGNED_APK"
if [ "$ALIGNED_APK" != "$UNSIGNED_APK" ]; then
    echo "  - 已对齐 APK: $ALIGNED_APK"
fi
echo "  - 最终 APK: $FINAL_APK"
echo ""
print_info "原始包名: $ORIGINAL_PACKAGE"
print_info "新包名: $NEW_PACKAGE_NAME"
echo ""
print_info "工作目录: $WORK_DIR"
print_info "（如需调试，请手动删除工作目录）"
echo ""

# 如果提供了签名信息，显示签名验证
if [ -n "$SIGN_TOOL" ] && [ -n "$KEYSTORE_PATH" ]; then
    if command -v apksigner &> /dev/null; then
        print_info "验证签名..."
        apksigner verify "$FINAL_APK" > /dev/null 2>&1 && {
            print_success "签名验证通过"
        } || {
            print_warning "签名验证失败或无法验证"
        }
    fi
fi

