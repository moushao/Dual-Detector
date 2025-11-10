# 迁移说明

## 已完成的工作

1. ✅ 复制 SO 文件到 `app/src/main/jniLibs/armeabi-v7a/libnative-lib.so`
2. ✅ 创建 `DualAppDetector.kt` 检测工具类（包含所有检测方法）
3. ✅ 创建 `DualAppDetectionViewModel.kt` 和 `DualAppDetectionUiState.kt`（使用 Compose 状态管理）
4. ✅ 创建 `DualAppDetectionScreen.kt` Compose UI 界面
5. ✅ 更新 `MainActivity.kt` 使用 Compose
6. ✅ 更新 `build.gradle.kts` 添加必要依赖

## 重要提示：SO 文件包名问题

### 问题说明

原始项目的包名是：`cn.hprotect.checksandbox`
新项目的包名是：`com.dc.dualcheck`

JNI 函数名是基于包名生成的，格式为：`Java_<包名>_<类名>_<方法名>`

因此，SO 文件中的 JNI 函数名可能是：
- `Java_cn_hprotect_checksandbox_MainActivity_isDualAppNative`

而新项目需要的是：
- `Java_com_dc_dualcheck_DualAppDetector_isDualAppNativeNative`

### 解决方案

有两种解决方案：

#### 方案 1：重新编译 SO 文件（推荐）

如果需要使用 Native 检测功能，需要：

1. 获取原始 C++ 源码（`dual-check.cpp`）
2. 修改 JNI 函数名以匹配新包名
3. 使用 CMake 重新编译 SO 文件

#### 方案 2：使用现有 SO 文件（当前方案）

当前代码已经处理了这种情况：
- 如果 JNI 函数名不匹配，会捕获 `UnsatisfiedLinkError`
- Native 检测会显示为"不支持"
- 其他检测方法（系统级、Java、EX）仍然可以正常工作

## 检测方法说明

1. **系统级多开检测** (`isSysDualApp`)
   - 通过检查 UID 来判断
   - 正常应用 UID 范围：100000-199999
   - 如果 UID 在 10000-99999 范围内，可能是多开环境

2. **用户级多开 Native 检测** (`isDualAppNative`)
   - 通过 JNI 调用 native 库进行检测
   - ⚠️ 当前可能不可用（包名不匹配）

3. **用户级多开 Java 检测** (`isDualApp`)
   - 通过检查 dataDir 父目录是否可读来判断
   - 多开环境可能会放宽父目录权限

4. **用户级多开 EX 检测** (`isDualAppEx`)
   - 通过文件描述符和符号链接来检测
   - 仅支持 Android 8.0 (API 26) 及以上版本

## 项目结构

```
app/src/main/
├── java/com/dc/dualcheck/
│   ├── MainActivity.kt                    # 主 Activity（Compose）
│   ├── DualAppDetector.kt                 # 检测工具类
│   └── ui/
│       ├── DualAppDetectionScreen.kt      # Compose UI
│       ├── DualAppDetectionViewModel.kt    # ViewModel
│       └── DualAppDetectionUiState.kt      # UI 状态
└── jniLibs/
    └── armeabi-v7a/
        └── libnative-lib.so                # Native 库（可能需要重新编译）
```

## 运行项目

直接运行项目即可，应用会自动执行所有检测方法并显示结果。

