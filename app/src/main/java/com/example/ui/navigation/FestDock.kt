package com.example.ui.navigation

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BhuMaroon
import com.example.ui.theme.KashiGold
import com.example.ui.theme.LocalFestDarkTheme

val LocalDockInset = compositionLocalOf<Dp> { 0.dp }

data class DockTab(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector
)

@Composable
fun FestDock(
    tabs: List<DockTab>,
    currentRoute: String?,
    unreadNoticesCount: Int,
    visible: Boolean,
    onSelectTab: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalFestDarkTheme.current
    val surfaceColor = MaterialTheme.colorScheme.surface
    val selectedColor = if (isDark) KashiGold else BhuMaroon
    val unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant

    val hiddenFraction by animateFloatAsState(
        targetValue = if (visible) 0f else 1f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "dock_slide"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationY = size.height * hiddenFraction
            }
            .background(surfaceColor)
    ) {
        // Layer 1 (back): skyline art drawn once
        Image(
            painter = painterResource(id = R.drawable.official_footer),
            contentDescription = null,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter),
            contentScale = ContentScale.FillWidth,
            alpha = if (isDark) 0.30f else 0.35f
        )

        // Vertical scrim only behind labels so silhouettes stay visible above tabs
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            surfaceColor.copy(alpha = 0.90f)
                        )
                    )
                )
        )

        // Layer 2 (front): 5 tabs + copyright footer button
        var showCopyrightDialog by remember { mutableStateOf(false) }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { tab ->
                val selected = currentRoute == tab.route
                val tint = if (selected) selectedColor else unselectedColor
                val badge = if (tab.route == FestRoutes.NOTICES) unreadNoticesCount else 0

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clickable { onSelectTab(tab.route) }
                        .padding(vertical = 4.dp)
                        .testTag("bottom_tab_${tab.route}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(28.dp)
                            .height(3.dp)
                            .background(if (selected) selectedColor else Color.Transparent)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(contentAlignment = Alignment.TopEnd) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = stringResource(tab.labelRes),
                            tint = tint,
                            modifier = Modifier.size(22.dp)
                        )
                        if (badge > 0) {
                            Box(
                                modifier = Modifier
                                    .background(AlertCrimson)
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = badge.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(tab.labelRes),
                        style = MaterialTheme.typography.labelSmall,
                        color = tint,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
            Text(
                text = "© Dean of Students, BHU",
                style = MaterialTheme.typography.labelSmall,
                color = unselectedColor,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clickable { showCopyrightDialog = true }
                    .padding(horizontal = 12.dp, vertical = 3.dp)
                    .testTag("footer_copyright_button")
            )
        }

        if (showCopyrightDialog) {
            AlertDialog(
                onDismissRequest = { showCopyrightDialog = false },
                title = { Text("© Dean of Students, BHU", fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        "© 2026–2027 Office of the Dean of Students, Banaras Hindu University (BHU), Varanasi.\n\nOfficial app for Kashi Yuva Mahotsav 2027 — AIU's 40th Inter-University North Central Zone Youth Festival."
                    )
                },
                confirmButton = {
                    Button(onClick = { showCopyrightDialog = false }) {
                        Text("Close")
                    }
                }
            )
        }
    }
}
