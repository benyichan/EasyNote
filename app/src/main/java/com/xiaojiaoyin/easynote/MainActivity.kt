package com.xiaojiaoyin.easynote

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.xiaojiaoyin.easynote.ui.drawer.SideDrawer
import com.xiaojiaoyin.easynote.ui.home.HomeScreen
import com.xiaojiaoyin.easynote.ui.theme.EasyTheme
import com.xiaojiaoyin.easynote.ui.theme.EasyThemeKind
import com.xiaojiaoyin.easynote.ui.theme.LocalEasyColors
import com.xiaojiaoyin.easynote.ui.theme.LocalEasyType
import kotlinx.coroutines.launch

/**
 * 主框架（flomo 形态）：全宽内容 + 左滑/左上菜单唤起 flomo 式抽屉
 * （统计摘要+热力图+导航+标签）+ 右下「新建笔记」FAB。
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            var themeKind by remember { mutableStateOf(EasyThemeKind.FLOMO_LIGHT) }
            var page by remember { mutableStateOf("notes") }
            // 标签筛选态（M3）：非 null 时笔记页只显示该标签
            var filterTag by remember { mutableStateOf<String?>(null) }
            val drawerState = rememberDrawerState(DrawerValue.Closed)
            val scope = rememberCoroutineScope()

            val navigate: (String) -> Unit = { target ->
                if (target.startsWith("tag:")) {
                    filterTag = target.removePrefix("tag:")
                    page = "notes"
                } else {
                    filterTag = null
                    page = target
                }
                scope.launch { drawerState.close() }
            }

            EasyTheme(kind = themeKind) {
                val c = LocalEasyColors.current
                ModalNavigationDrawer(
                    drawerState = drawerState,
                    drawerContent = {
                        ModalDrawerSheet(drawerContainerColor = c.surface) {
                            SideDrawer(
                                currentPageTag = if (page == "notes" && filterTag != null) "tag:$filterTag" else page,
                                onNavigate = navigate,
                                themeKind = themeKind,
                                onThemeSelect = { themeKind = it },
                            )
                        }
                    },
                ) {
                    Box(modifier = Modifier.fillMaxSize().background(c.bg)) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding(),
                        ) {
                            when (page) {
                                "notes" -> HomeScreen(
                                    filterTag = filterTag,
                                    onClearFilter = { filterTag = null },
                                    onMenuClick = { scope.launch { drawerState.open() } },
                                )
                                "stats" -> com.xiaojiaoyin.easynote.ui.stats.StatsScreen(onMenuClick = { scope.launch { drawerState.open() } })
                                "review" -> com.xiaojiaoyin.easynote.ui.review.ReviewScreen(
                                    onMenuClick = { scope.launch { drawerState.open() } },
                                    onOpenMemo = { target ->
                                        page = "notes"
                                        scope.launch {
                                            kotlinx.coroutines.delay(200)
                                            // 详情跳转由 HomeScreen 内部 state 承载，这里通过重新进入 notes 后由用户点击；M8 打磨直连
                                        }
                                    },
                                )
                                "settings" -> com.xiaojiaoyin.easynote.ui.settings.SettingsScreen(
                                    onMenuClick = { scope.launch { drawerState.open() } },
                                    onOpenTrash = {
                                        page = "trash"
                                        scope.launch { drawerState.close() }
                                    },
                                )
                                "trash" -> com.xiaojiaoyin.easynote.ui.trash.TrashScreen(onMenuClick = { scope.launch { drawerState.open() } })
                            }
                        }
                    }
                }
            }
        }
    }
}

// PlaceholderPage 已删除：统计/回顾/设置/回收站均已接真身页面
