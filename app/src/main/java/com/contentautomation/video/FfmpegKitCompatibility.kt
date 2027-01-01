package com.contentautomation.video

import android.os.Build
import android.os.Process

/**
 * FFmpegKit 8.1.7 ships native binaries only for 64-bit Android ABIs.
 * Keep 32-bit APKs usable for other app features and fail these operations
 * with a clear message instead of allowing a native-linker crash.
 */
internal object FfmpegKitCompatibility {
    fun requireSupported() {
        val hasSupported64BitAbi = Build.SUPPORTED_64_BIT_ABIS.any {
            it == "arm64-v8a" || it == "x86_64"
        }
        check(Process.is64Bit() && hasSupported64BitAbi) {
            "Tính năng xử lý video hiện yêu cầu MuChi bản Android 64-bit. " +
                "Bản 32-bit vẫn dùng được các chức năng khác, nhưng chưa hỗ trợ bộ xử lý video này."
        }
    }
}
