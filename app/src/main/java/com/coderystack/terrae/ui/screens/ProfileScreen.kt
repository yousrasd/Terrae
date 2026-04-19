package com.coderystack.terrae.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.coderystack.terrae.R
import com.coderystack.terrae.data.model.Badges
import com.coderystack.terrae.data.model.UserProfile
import com.coderystack.terrae.ui.theme.SeverityLow
import com.coderystack.terrae.ui.theme.TerraPrimary
import com.coderystack.terrae.ui.viewmodel.TerraViewModel

private data class BadgeInfo(
    val key: String,
    val labelRes: Int,
    val icon: ImageVector
)

private val allBadges = listOf(
    BadgeInfo(Badges.FIRST_REPORT, R.string.badge_first_report, Icons.Default.Eco),
    BadgeInfo(Badges.FIRST_CLEAN, R.string.badge_first_clean, Icons.Default.Star),
    BadgeInfo(Badges.EARTH_WARDEN, R.string.badge_earth_warden, Icons.Default.EmojiEvents),
    BadgeInfo(Badges.GREEN_GUARDIAN, R.string.badge_green_guardian, Icons.Default.EmojiEvents),
)

@Composable
fun ProfileScreen(
    viewModel: TerraViewModel = hiltViewModel()
) {
    val userState by viewModel.userState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .background(Color(0xFFF0F7F4))
    ) {
        // Header — gradient white → background, avatar, points pill
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.White, Color(0xFFF0F7F4))
                    )
                )
                .padding(horizontal = 24.dp)
                .padding(top = 72.dp, bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Avatar
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .background(TerraPrimary, CircleShape)
                    .border(4.dp, SeverityLow.copy(alpha = 0.3f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Eco,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(48.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.profile_username),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1B4332)
            )
            Spacer(Modifier.height(12.dp))
            // Points pill
            Row(
                modifier = Modifier
                    .background(TerraPrimary, RoundedCornerShape(50))
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = SeverityLow,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = "${userState.totalPoints}",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = stringResource(R.string.profile_pts),
                    fontSize = 14.sp,
                    color = Color.White.copy(alpha = 0.8f)
                )
            }
        }

        // Stats row
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard(
                    value = userState.reportCount.toString(),
                    label = stringResource(R.string.profile_reports),
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    value = userState.cleanCount.toString(),
                    label = stringResource(R.string.profile_cleans),
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    value = userState.badges.size.toString(),
                    label = stringResource(R.string.profile_badges),
                    modifier = Modifier.weight(1f)
                )
            }

            // Achievements header
            Text(
                text = stringResource(R.string.profile_achievements),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1B4332),
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            // Badge grid (2 columns, fixed height cells)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val leftBadges = allBadges.filterIndexed { i, _ -> i % 2 == 0 }
                val rightBadges = allBadges.filterIndexed { i, _ -> i % 2 != 0 }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    leftBadges.forEach { badge ->
                        BadgeCard(badge = badge, earned = userState.badges.contains(badge.key))
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rightBadges.forEach { badge ->
                        BadgeCard(badge = badge, earned = userState.badges.contains(badge.key))
                    }
                }
            }

            // Share button
            OutlinedButton(
                onClick = { /* TODO share */ },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TerraPrimary)
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text(
                    text = stringResource(R.string.profile_share),
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun StatCard(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(Color.White, RoundedCornerShape(16.dp))
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = TerraPrimary
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = Color(0xFF495057)
        )
    }
}

@Composable
private fun BadgeCard(badge: BadgeInfo, earned: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Color.White,
                RoundedCornerShape(16.dp)
            )
            .then(
                if (earned) Modifier.border(1.dp, SeverityLow.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                else Modifier
            )
            .alpha(if (earned) 1f else 0.4f)
            .padding(vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .background(
                    if (earned) TerraPrimary else Color(0xFFE8F5E9),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (earned) {
                Icon(
                    imageVector = badge.icon,
                    contentDescription = null,
                    tint = SeverityLow,
                    modifier = Modifier.size(32.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = Color(0xFF495057).copy(alpha = 0.3f),
                    modifier = Modifier.size(32.dp)
                )
            }
        }
        Text(
            text = stringResource(badge.labelRes),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF1B4332)
        )
    }
}
