package com.dc.dualcheck

/**
 * 签名文件为:dual_detector.jks,使用脚本get_signature.sh,
 * 执行命令: ./get_signature.sh dual_detector.jks dual_detector 获取原始签名值
 */
object SignatureConstants {
    /**
     * 原始签名信息（SHA256）
     */
    const val ORIGINAL_SIGNATURE =
        "78d84bbf0dc45d7d91f8aecea13d52382f60c98e52a1cf9413328140b5c52753"

    /**
     * 原始 APK 文件哈希值（SHA256）
     * 用于校验整个 APK 文件是否被修改
     */
    const val ORIGINAL_APK_HASH = "b116e98f8027cbcbe5501a8f1c57362d126d9c29f3aad2d27b8b18050c269474"

    /**
     * 原始 DEX 文件合并哈希值（SHA256）
     * 用于校验代码文件（classes.dex, classes2.dex 等）是否被修改
     */
    const val ORIGINAL_DEX_HASH = "1bbd67ad5e826d3d77b215e4994027758073b9e68300ba436c72b1118f6d05c0"

    /**
     * 原始 Native 库合并哈希值（SHA256）
     * 用于校验 .so 文件是否被替换或修改
     */
    const val ORIGINAL_NATIVE_LIBS_HASH = "4a7e02c0d70a6254debb5a68daa56871a342a2af6748307ee6682522dc8640f8"

    /**
     * 原始 AndroidManifest.xml 哈希值（SHA256）
     * 用于校验配置文件是否被修改
     */
    const val ORIGINAL_MANIFEST_HASH = "173baaed2d2fef44d3c45124d9f1d11c9e1b22302d0466d16deb4acfd6f71ba0"
}

