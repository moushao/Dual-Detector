#!/bin/bash
# 获取编译好的 dual_detector.so 文件

SOURCE_DIR="app/build/intermediates/stripped_native_libs/debug/stripDebugDebugSymbols/out/lib"
TARGET_DIR="app/src/main/jniLibs"

# 创建目标目录
mkdir -p "$TARGET_DIR/armeabi-v7a"
mkdir -p "$TARGET_DIR/arm64-v8a"
mkdir -p "$TARGET_DIR/x86"
mkdir -p "$TARGET_DIR/x86_64"

# 复制 so 文件
if [ -f "$SOURCE_DIR/armeabi-v7a/dual_detector.so" ]; then
    cp "$SOURCE_DIR/armeabi-v7a/dual_detector.so" "$TARGET_DIR/armeabi-v7a/"
    echo "✓ 已复制 armeabi-v7a/dual_detector.so"
fi

if [ -f "$SOURCE_DIR/arm64-v8a/dual_detector.so" ]; then
    cp "$SOURCE_DIR/arm64-v8a/dual_detector.so" "$TARGET_DIR/arm64-v8a/"
    echo "✓ 已复制 arm64-v8a/dual_detector.so"
fi

if [ -f "$SOURCE_DIR/x86/dual_detector.so" ]; then
    cp "$SOURCE_DIR/x86/dual_detector.so" "$TARGET_DIR/x86/"
    echo "✓ 已复制 x86/dual_detector.so"
fi

if [ -f "$SOURCE_DIR/x86_64/dual_detector.so" ]; then
    cp "$SOURCE_DIR/x86_64/dual_detector.so" "$TARGET_DIR/x86_64/"
    echo "✓ 已复制 x86_64/dual_detector.so"
fi

echo ""
echo "所有 so 文件已复制到 jniLibs 目录"
ls -lh "$TARGET_DIR"/*/dual_detector.so 2>/dev/null
