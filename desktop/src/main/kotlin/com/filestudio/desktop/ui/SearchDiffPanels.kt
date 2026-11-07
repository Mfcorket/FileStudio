package com.filestudio.desktop.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.filestudio.desktop.AppState
import com.filestudio.desktop.SearchFocusTarget
import com.filestudio.engine.SearchOptions

/**
 * 查找与替换面板。
 *
 * 通过 [AppState.pendingFocus] 接收焦点请求：按下 Ctrl+F 时面板可能刚刚
 * 才被展开，此时直接 requestFocus 会打在不存在的节点上，因此把请求记在
 * 状态里，等本组件重组后再兑现。
 *
 * 新增：可折叠的「匹配列表」预览——逐条展示每处命中的上下文片段，
 * 当前选中项高亮，长文档里不必反复按 F3 盲目跳转。
 */
@Composable
fun SearchPanel(state: AppState, modifier: Modifier = Modifier) {
    val queryFocus = remember { FocusRequester() }
    val replacementFocus = remember { FocusRequester() }
    var showPreview by remember { mutableStateOf(false) }

    LaunchedEffect(state.pendingFocus) {
        when (state.pendingFocus) {
            SearchFocusTarget.QUERY -> queryFocus.requestFocus()
            SearchFocusTarget.REPLACEMENT -> replacementFocus.requestFocus()
            null -> return@LaunchedEffect
        }
        state.pendingFocus = null
    }

    Surface(modifier = modifier.fillMaxWidth(), tonalElevation = 2.dp) {
        Column(Modifier.padding(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = { state.updateSearchQuery(it) },
                    label = { Text("查找") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).focusRequester(queryFocus),
                )
                OutlinedTextField(
                    value = state.searchReplacement,
                    onValueChange = { state.updateSearchReplacement(it) },
                    label = { Text("替换为") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).focusRequester(replacementFocus),
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 6.dp),
            ) {
                Text(
                    if (state.matches.isEmpty()) "无匹配" else
                        "第 ${state.currentMatchIndex + 1}/${state.matches.size} 处",
                    style = MaterialTheme.typography.labelMedium,
                )
                Button(
                    onClick = { state.selectPreviousMatch() },
                    enabled = state.matches.isNotEmpty(),
                ) { Text("上一个 (Shift+F3)") }
                Button(
                    onClick = { state.selectNextMatch() },
                    enabled = state.matches.isNotEmpty(),
                ) { Text("下一个 (F3)") }
                Button(
                    onClick = { state.replaceCurrentMatch() },
                    enabled = state.currentMatch() != null,
                ) { Text("替换") }
                Button(
                    onClick = { state.replaceAllMatches() },
                    enabled = state.matches.isNotEmpty(),
                ) { Text("全部替换 (Ctrl+Alt+Enter)") }
                Button(onClick = { state.clearSearch() }) { Text("清除") }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(top = 4.dp),
            ) {
                OptionCheck("区分大小写", state.searchOptions.isCaseSensitive) {
                    state.updateSearchOptions(
                        SearchOptions(
                            it, state.searchOptions.isWholeWord,
                            state.searchOptions.isUseRegex, state.searchOptions.isForward
                        )
                    )
                }
                OptionCheck("全词匹配", state.searchOptions.isWholeWord) {
                    state.updateSearchOptions(
                        SearchOptions(
                            state.searchOptions.isCaseSensitive, it,
                            state.searchOptions.isUseRegex, state.searchOptions.isForward
                        )
                    )
                }
                OptionCheck("正则表达式", state.searchOptions.isUseRegex) {
                    state.updateSearchOptions(
                        SearchOptions(
                            state.searchOptions.isCaseSensitive,
                            state.searchOptions.isWholeWord, it,
                            state.searchOptions.isForward
                        )
                    )
                }
            }

            // ---- 新增：匹配列表预览开关 ----
            if (state.matches.isNotEmpty()) {
                Row(Modifier.padding(top = 4.dp)) {
                    Button(onClick = { showPreview = !showPreview }) {
                        Text(
                            if (showPreview) "收起匹配列表"
                            else "匹配列表 (${state.matches.size})"
                        )
                    }
                }
            }

            // ---- 新增：逐条展示命中的上下文片段 ----
            if (showPreview && state.matches.isNotEmpty()) {
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                val content = state.activeTab?.content.orEmpty()
                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 140.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    state.matches.forEachIndexed { index, match ->
                        val isCurrent = index == state.currentMatchIndex
                        val beforeStart = (match.start - 30).coerceAtLeast(0)
                        val afterEnd = (match.end + 30).coerceAtMost(content.length)
                        val before = content.substring(beforeStart, match.start)
                        val after = content.substring(match.end, afterEnd)
                        val context = buildString {
                            if (beforeStart > 0) append("…")
                            append(before)
                            append("［")
                            append(match.text)
                            append("］")
                            append(after)
                            if (afterEnd < content.length) append("…")
                        }
                        Surface(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant,
                            tonalElevation = if (isCurrent) 2.dp else 0.dp,
                        ) {
                            Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
                                Text(
                                    "第 ${index + 1} 处（偏移 ${match.start}–${match.end}）",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    context,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OptionCheck(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

/**
 * Diff 面板：展示「磁盘上的内容」与「当前编辑内容」的差异。
 *
 * 新增：「仅显示变更」开关——长文档里未变更行可能有数百行，
 * 只看增删行能更快定位改动。
 */
@Composable
fun DiffPanel(state: AppState, modifier: Modifier = Modifier) {
    val tab = state.activeTab
    val content = tab?.content
    val result = remember(tab?.key, content) {
        state.diffWithDisk()
    }
    var onlyChanges by remember { mutableStateOf(false) }

    Surface(modifier = modifier.fillMaxWidth(), tonalElevation = 2.dp) {
        Column(Modifier.padding(8.dp)) {
            if (result == null) {
                Text("无法比较（文件不可读）", style = MaterialTheme.typography.bodyMedium)
                return@Column
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    "与磁盘比较：+${result.addedCount()} 新增 / -${result.removedCount()} 删除 / " +
                        "${result.unchangedCount()} 未变",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.weight(1f),
                )
                Button(onClick = { onlyChanges = !onlyChanges }) {
                    Text(if (onlyChanges) "显示全部" else "仅显示变更")
                }
            }

            HorizontalDivider(Modifier.padding(vertical = 4.dp))

            val lines = result.lines()
            val visible = if (onlyChanges) lines.filter { it.isInsert || it.isDelete } else lines

            Column(
                Modifier
                    .height(180.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                visible.forEach { line ->
                    val color = when {
                        line.isInsert -> MaterialTheme.colorScheme.tertiaryContainer
                        line.isDelete -> MaterialTheme.colorScheme.errorContainer
                        else -> Color.Transparent
                    }
                    Row(Modifier.fillMaxWidth().background(color)) {
                        Text(
                            if (line.isInsert) "+" else if (line.isDelete) "-" else " ",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.width(18.dp),
                        )
                        Text(
                            line.content(),
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                }
            }
        }
    }
}