cmake_minimum_required(VERSION 3.18.1)
project("dual_detector")

# 设置 C++ 标准
set(CMAKE_CXX_STANDARD 11)

# 添加日志库（用于 android/log.h）
find_library(log-lib log)

# 添加源文件
# 默认会生成 libdual_detector.so（带 lib 前缀），这样可以使用 System.loadLibrary("dual_detector")
add_library(
    dual_detector
    SHARED
    dual_detector.cpp
)

# 链接库
target_link_libraries(
    dual_detector
    ${log-lib}
)

