package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.config.WhiteLabelConfig
import com.example.data.AppTab
import com.example.data.LegalTopic
import com.example.ui.theme.ApexTheme

/**
 * Distinctive staggered-line capsule hamburger button (warm ivory + sandstone outline,
 * 48.dp touch target wrapping a 40.dp capsule — zero plain/generic icon).
 */
@Composable
fun StylishHamburgerButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "batches_menu_button",
) {
    val barColor = MaterialTheme.colorScheme.onSurface
    val accentDot = MaterialTheme.colorScheme.primary
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = ApexTheme.colors.cardSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.2.dp, ApexTheme.colors.borderStrong),
            modifier = Modifier.size(38.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.size(18.dp)) {
                    val w = size.width
                    val h = size.height
                    val stroke = 2.4.dp.toPx()
                    // Top staggered long bar
                    drawLine(
                        color = barColor,
                        start = Offset(0f, h * 0.22f),
                        end = Offset(w * 0.88f, h * 0.22f),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round,
                    )
                    // Middle shorter bar with subtle indigo accent dot
                    drawLine(
                        color = barColor,
                        start = Offset(0f, h * 0.50f),
                        end = Offset(w * 0.56f, h * 0.50f),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round,
                    )
                    drawCircle(
                        color = accentDot,
                        radius = 2.2.dp.toPx(),
                        center = Offset(w * 0.88f, h * 0.50f),
                    )
                    // Bottom medium bar
                    drawLine(
                        color = barColor,
                        start = Offset(0f, h * 0.78f),
                        end = Offset(w * 0.76f, h * 0.78f),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
    }
}

/**
 * Sleek 58.dp Bottom Navigation Bar with bold active labels, compact indicator pill,
 * warm ivory surface, and safe navigationBars inset padding.
 */
@Composable
fun SlimBottomNavigationBar(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = ApexTheme.colors.cardSurface,
        shadowElevation = 8.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column {
            HorizontalDivider(thickness = 1.dp, color = ApexTheme.colors.borderStrong)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .height(58.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                AppTab.entries.forEach { tab ->
                    val selected = tab == selectedTab
                    val icon = when (tab) {
                        AppTab.HOME -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
                        AppTab.COURSES -> if (selected) Icons.Rounded.School else Icons.Outlined.School
                        AppTab.NOTES -> if (selected) Icons.Rounded.AutoStories else Icons.Outlined.AutoStories
                        AppTab.CLASSES -> if (selected) Icons.Rounded.VideoLibrary else Icons.Outlined.VideoLibrary
                        AppTab.PROFILE -> if (selected) Icons.Rounded.Person else Icons.Outlined.Person
                    }
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.onBackground else ApexTheme.colors.mutedText,
                        label = "nav_color",
                    )
                    val pillWidth by animateDpAsState(
                        targetValue = if (selected) 46.dp else 0.dp,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "nav_pill",
                    )
                    val interaction = remember { MutableInteractionSource() }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                                onClick = { onSelectTab(tab) },
                            )
                            .testTag("nav_tab_${tab.name.lowercase()}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .height(26.dp)
                                .width(maxOf(pillWidth, 28.dp))
                                .clip(CircleShape)
                                .background(
                                    if (selected) ApexTheme.colors.primarySoft
                                    else MaterialTheme.colorScheme.surface.copy(alpha = 0f),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = tab.label,
                                tint = contentColor,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Clean Astryx Warm-Sand slide-out Navigation Drawer opened from the redesigned hamburger icon.
 */
@Composable
fun DevSamDrawerContent(
    displayName: String,
    email: String,
    selectedGoalLabel: String,
    isDarkTheme: Boolean,
    onClose: () -> Unit,
    onChangeGoal: () -> Unit,
    onSelectTab: (AppTab) -> Unit,
    onToggleTheme: () -> Unit,
    onOpenLegal: (LegalTopic) -> Unit,
    onSignOut: () -> Unit,
) {
    ModalDrawerSheet(
        drawerContainerColor = MaterialTheme.colorScheme.background,
        drawerContentColor = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.width(304.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Brand + Profile Card
            Surface(
                color = ApexTheme.colors.cardSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GurukulBrandLogo(size = 44.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayName.ifBlank { "Student" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = email.ifBlank { WhiteLabelConfig.INSTITUTE_NAME },
                            style = MaterialTheme.typography.bodySmall,
                            color = ApexTheme.colors.mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Active Goal Switcher
            Surface(
                color = ApexTheme.colors.butter.background.copy(alpha = 0.72f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onClose()
                        onChangeGoal()
                    }
                    .testTag("drawer_change_goal"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.School,
                        contentDescription = null,
                        tint = ApexTheme.colors.butter.foreground,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "MY EXAM GOAL",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = ApexTheme.colors.butter.foreground,
                        )
                        Text(
                            text = selectedGoalLabel.ifBlank { "Select Goal" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = "Change",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            HorizontalDivider(color = ApexTheme.colors.border)

            DrawerNavRow(Icons.Outlined.Home, "Home") { onClose(); onSelectTab(AppTab.HOME) }
            DrawerNavRow(Icons.Outlined.School, "All Batches") { onClose(); onSelectTab(AppTab.COURSES) }
            DrawerNavRow(Icons.Outlined.AutoStories, "Notes Store") { onClose(); onSelectTab(AppTab.NOTES) }
            DrawerNavRow(Icons.Outlined.VideoLibrary, "My Classroom") { onClose(); onSelectTab(AppTab.CLASSES) }
            DrawerNavRow(Icons.Outlined.Person, "Profile & Orders") { onClose(); onSelectTab(AppTab.PROFILE) }

            HorizontalDivider(color = ApexTheme.colors.border)

            // Night / Warm Sand Theme Toggle
            Surface(
                color = ApexTheme.colors.cardSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ApexTheme.colors.border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (isDarkTheme) Icons.Outlined.DarkMode else Icons.Outlined.LightMode,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = if (isDarkTheme) "Night Mode" else "Warm Sand Mode",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = isDarkTheme,
                        onCheckedChange = { onToggleTheme() },
                    )
                }
            }

            DrawerNavRow(Icons.Outlined.Gavel, "Terms & Conditions") { onClose(); onOpenLegal(LegalTopic.TERMS) }
            DrawerNavRow(Icons.Outlined.SupportAgent, "Help & Support") { onClose(); onOpenLegal(LegalTopic.CONTACT) }

            Spacer(Modifier.weight(1f))

            Surface(
                color = ApexTheme.colors.rose.background,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ApexTheme.colors.rose.foreground.copy(alpha = 0.25f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onClose()
                        onSignOut()
                    }
                    .testTag("drawer_sign_out"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = "Sign Out",
                        tint = ApexTheme.colors.rose.foreground,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Sign Out",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = ApexTheme.colors.rose.foreground,
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawerNavRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = ApexTheme.colors.slateText,
            modifier = Modifier.size(21.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = ApexTheme.colors.mutedText,
            modifier = Modifier.size(18.dp),
        )
    }
}
