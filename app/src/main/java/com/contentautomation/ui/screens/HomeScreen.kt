package com.contentautomation.ui.screens

import androidx.compose.runtime.Composable
import com.contentautomation.data.db.entity.PipelineJob
import com.contentautomation.ui.components.ScreenColumn
import com.contentautomation.ui.models.AppError

/**
 * Trang chủ được để trống theo yêu cầu.
 * Giữ nguyên tab và các luồng chức năng ở những màn hình khác.
 */
@Composable
fun HomeScreen(
    systemOn: Boolean,
    errors: List<AppError>,
    jobs: List<PipelineJob>,
    onToggleSystem: () -> Unit,
    onOpenWork: () -> Unit,
    onErrorAction: (AppError) -> Unit,
    onDeleteError: (String) -> Unit,
    onClearErrors: () -> Unit
) {
    ScreenColumn {
        // Nội dung trang chủ đã được gỡ bỏ.
    }
}
