package com.filestudio.desktop.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.filestudio.desktop.AppState

/**
 * 「转换格式…」对话框。
 *
 * 显示源格式（只读），允许选择目标格式与输出路径，执行转换并反馈结果。
 */
@Composable
fun ConvertDialog(state: AppState, onDismiss: () -> Unit) {
    val tab = state.activeTab
    if (tab == null) return

    val sourceFormat = tab.session.document.extension
    val targets = remember(sourceFormat) {
        listOf("json", "yaml", "toml", "csv", "properties", "ini").filter { it != sourceFormat }
    }
    var targetFormat by remember { mutableStateOf(targets.firstOrNull() ?: "json") }
    var outputPath by remember {
        val base = tab.path.substringBeforeLast('.')
        mutableStateOf("$base.$targetFormat")
    }
    var expanded by remember { mutableStateOf(false) }
    var converting by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("转换格式") },
        text = {
            Column(Modifier.fillMaxWidth().padding(8.dp)) {
                Text("源格式: $sourceFormat", style = MaterialTheme.typography.bodyMedium)
                // 目标格式选择
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("目标格式:")
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        targets.forEach { fmt ->
                            DropdownMenuItem(
                                text = { Text(fmt) },
                                onClick = {
                                    targetFormat = fmt
                                    outputPath = tab.path.substringBeforeLast('.') + ".$fmt"
                                    expanded = false
                                },
                            )
                        }
                    }
                    Button(onClick = { expanded = true }) { Text(targetFormat) }
                }
                // 输出路径
                OutlinedTextField(
                    value = outputPath,
                    onValueChange = { outputPath = it },
                    label = { Text("输出路径") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                )
                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp))
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !converting && outputPath.isNotBlank(),
                onClick = {
                    converting = true
                    error = null
                    val ok = state.convertActive(targetFormat, outputPath)
                    if (ok) {
                        onDismiss()
                    } else {
                        error = "转换失败，请检查格式与路径"
                    }
                    converting = false
                },
            ) {
                Text(if (converting) "转换中..." else "转换")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
    )
}