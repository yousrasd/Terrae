package com.coderystack.terrae

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.coderystack.terrae.ui.screens.DetailScreen
import com.coderystack.terrae.ui.screens.FeedScreen
import com.coderystack.terrae.ui.screens.MapScreen
import com.coderystack.terrae.ui.screens.ProfileScreen
import com.coderystack.terrae.ui.screens.ReportScreen
import com.coderystack.terrae.ui.theme.TerraPrimary
import com.coderystack.terrae.ui.theme.TerraeTheme
import androidx.activity.compose.BackHandler
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TerraeTheme {
                var selectedTab by rememberSaveable { mutableIntStateOf(0) }
                var detailReportId by rememberSaveable { mutableStateOf<String?>(null) }
                var showReport by rememberSaveable { mutableStateOf(false) }
                var reportFromGallery by rememberSaveable { mutableStateOf(false) }

                // Back handler: report → map, detail → previous screen
                BackHandler(enabled = showReport || detailReportId != null) {
                    when {
                        showReport -> showReport = false
                        detailReportId != null -> detailReportId = null
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFFF0F7F4))
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        when {
                            showReport -> ReportScreen(
                                fromGallery = reportFromGallery,
                                onReportSubmitted = {
                                    showReport = false
                                    selectedTab = 1 // navigate to feed after submit
                                },
                                onCancel = { showReport = false }
                            )
                            detailReportId != null -> DetailScreen(
                                reportId = detailReportId!!,
                                onBack = { detailReportId = null }
                            )
                            selectedTab == 0 -> MapScreen(
                                onNavigateToDetail = { detailReportId = it },
                                onNavigateToReport = { fromGallery ->
                                    reportFromGallery = fromGallery
                                    showReport = true
                                }
                            )
                            selectedTab == 1 -> FeedScreen(
                                onNavigateToDetail = { detailReportId = it }
                            )
                            selectedTab == 2 -> ProfileScreen()
                        }
                    }
                    // Only show bottom nav when not in report/detail flow
                    if (!showReport && detailReportId == null) {
                        TerraBottomNav(
                            selectedTab = selectedTab,
                            onTabSelected = { selectedTab = it }
                        )
                    }
                }
            }
        }
    }
}

private data class NavItem(val icon: ImageVector, val labelRes: Int)

@Composable
private fun TerraBottomNav(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit
) {
    val items = listOf(
        NavItem(Icons.Outlined.Map, R.string.nav_map),
        NavItem(Icons.AutoMirrored.Filled.List, R.string.nav_feed),
        NavItem(Icons.Outlined.Person, R.string.nav_profile),
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEachIndexed { index, item ->
            val isSelected = selectedTab == index
            val label = stringResource(item.labelRes)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (isSelected) TerraPrimary else Color.Transparent)
                    .clickable { onTabSelected(index) }
                    .semantics { contentDescription = label }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = null,
                    tint = if (isSelected) Color.White else Color(0xFF9CA3AF),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
