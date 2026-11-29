package com.prophet1218.originosicon

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.prophet1218.originosicon.ui.AppTheme
import com.prophet1218.originosicon.ui.FontsScreen
import com.prophet1218.originosicon.ui.IconsScreen
import com.prophet1218.originosicon.ui.ThemesScreen
import com.prophet1218.originosicon.ui.WidgetsScreen

private enum class Tab(@StringRes val label: Int, val icon: ImageVector) {
    ICONS(R.string.tab_icons, Icons.Outlined.Apps),
    THEMES(R.string.tab_themes, Icons.Outlined.Palette),
    FONTS(R.string.tab_fonts, Icons.Outlined.TextFields),
    WIDGETS(R.string.tab_widgets, Icons.Outlined.Widgets),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppTheme {
                var tab by rememberSaveable { mutableIntStateOf(0) }
                Scaffold(
                    bottomBar = {
                        NavigationBar {
                            Tab.entries.forEachIndexed { i, t ->
                                NavigationBarItem(
                                    selected = tab == i,
                                    onClick = { tab = i },
                                    icon = { Icon(t.icon, contentDescription = null) },
                                    label = { Text(stringResource(t.label)) },
                                )
                            }
                        }
                    },
                ) { padding ->
                    val m = Modifier.padding(padding)
                    when (Tab.entries[tab]) {
                        Tab.ICONS -> IconsScreen(m)
                        Tab.THEMES -> ThemesScreen(m)
                        Tab.FONTS -> FontsScreen(m)
                        Tab.WIDGETS -> WidgetsScreen(m)
                    }
                }
            }
        }
    }
}
