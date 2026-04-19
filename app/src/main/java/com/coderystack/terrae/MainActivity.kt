package com.coderystack.terrae

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Map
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
import androidx.compose.ui.res.stringResource
import com.coderystack.terrae.ui.screens.FeedScreen
import com.coderystack.terrae.ui.screens.MapScreen
import com.coderystack.terrae.ui.theme.TerraeTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TerraeTheme {
                var selectedTab by rememberSaveable { mutableIntStateOf(0) }
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        NavigationBar {
                            NavigationBarItem(
                                selected = selectedTab == 0,
                                onClick = { selectedTab = 0 },
                                icon = { Icon(Icons.Default.Map, contentDescription = null) },
                                label = { Text(stringResource(R.string.nav_map)) }
                            )
                            NavigationBarItem(
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 },
                                icon = { Icon(Icons.Default.List, contentDescription = null) },
                                label = { Text(stringResource(R.string.nav_feed)) }
                            )
                        }
                    }
                ) { innerPadding ->
                    when (selectedTab) {
                        0 -> MapScreen(
                            onNavigateToDetail = { /* DetailScreen — S11 */ },
                            onNavigateToReport = { /* ReportScreen — S10 */ }
                        )
                        1 -> FeedScreen(
                            onNavigateToDetail = { /* DetailScreen — S11 */ }
                        )
                    }
                }
            }
        }
    }
}