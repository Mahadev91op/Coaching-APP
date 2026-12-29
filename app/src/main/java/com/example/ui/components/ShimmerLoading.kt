package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.config.WhiteLabelConfig
import com.example.ui.theme.ApexTheme

/**
 * Reusable Meta Astryx warm shimmer modifier tuned for slow networks.
 * Uses theme tokens only — zero inline hex colors.
 */
fun Modifier.shimmerPlaceholder(): Modifier = composed {
    val transition = rememberInfiniteTransition(label = "astryx_shimmer")
    val translate by transition.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmer_offset",
    )
    val base = ApexTheme.colors.tint
    val highlight = ApexTheme.colors.cardSurface.copy(alpha = 0.72f)
    val edge = ApexTheme.colors.border.copy(alpha = 0.65f)

    background(base).drawWithContent {
        val w = size.width
        val h = size.height
        val startX = w * translate
        val brush = Brush.linearGradient(
            colors = listOf(edge, highlight, edge),
            start = Offset(startX - w * 0.45f, 0f),
            end = Offset(startX + w * 0.45f, h * 0.25f),
        )
        drawRect(brush = brush)
    }
}

@Composable
private fun ShimmerBlock(
    modifier: Modifier,
    cornerRadiusDp: Int = 8,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadiusDp.dp))
            .shimmerPlaceholder(),
    )
}

/**
 * Crisp Meta Astryx branded launch splash overlay shown while initial session & config warm up.
 */
@Composable
fun BrandedLaunchSplash(
    modifier: Modifier = Modifier,
) {
    val pulseTransition = rememberInfiniteTransition(label = "splash_pulse")
    val glowAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "splash_glow",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("branded_launch_splash"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(horizontal = 32.dp),
        ) {
            Surface(
                color = ApexTheme.colors.cardSurface,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.2.dp, ApexTheme.colors.borderStrong),
                shadowElevation = 4.dp,
            ) {
                Box(
                    modifier = Modifier.padding(20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    GurukulBrandLogo(size = 64.dp)
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = WhiteLabelConfig.INSTITUTE_NAME,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = WhiteLabelConfig.TAGLINE,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = ApexTheme.colors.mutedText,
                )
            }

            Spacer(Modifier.height(6.dp))

            LinearProgressIndicator(
                modifier = Modifier
                    .width(132.dp)
                    .height(4.dp)
                    .clip(CircleShape),
                color = MaterialTheme.colorScheme.primary.copy(alpha = glowAlpha),
                trackColor = ApexTheme.colors.tint,
                strokeCap = StrokeCap.Round,
            )
            Text(
                text = "Preparing your classroom…",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = ApexTheme.colors.mutedText,
            )
        }
    }
}

@Composable
fun BatchFeedSkeletonList(
    modifier: Modifier = Modifier,
    count: Int = 3,
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("batches_skeleton_loader"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        userScrollEnabled = false,
    ) {
        item {
            ShimmerBlock(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp),
                cornerRadiusDp = 14,
            )
        }
        items(count) {
            Surface(
                color = ApexTheme.colors.cardSurface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, ApexTheme.colors.border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    ShimmerBlock(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f),
                        cornerRadiusDp = 0,
                    )
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ShimmerBlock(
                            modifier = Modifier
                                .fillMaxWidth(0.78f)
                                .height(18.dp),
                        )
                        ShimmerBlock(
                            modifier = Modifier
                                .fillMaxWidth(0.52f)
                                .height(13.dp),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ShimmerBlock(
                                modifier = Modifier
                                    .width(92.dp)
                                    .height(24.dp),
                            )
                            ShimmerBlock(
                                modifier = Modifier
                                    .width(120.dp)
                                    .height(42.dp),
                                cornerRadiusDp = 12,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NotesStoreSkeletonList(
    modifier: Modifier = Modifier,
    count: Int = 5,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .testTag("notes_skeleton_loader"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        repeat(count) {
            Surface(
                color = ApexTheme.colors.cardSurface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, ApexTheme.colors.border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ShimmerBlock(
                            modifier = Modifier.size(width = 58.dp, height = 66.dp),
                            cornerRadiusDp = 14,
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ShimmerBlock(
                                modifier = Modifier
                                    .width(110.dp)
                                    .height(16.dp),
                                cornerRadiusDp = 6,
                            )
                            ShimmerBlock(
                                modifier = Modifier
                                    .fillMaxWidth(0.9f)
                                    .height(16.dp),
                            )
                            ShimmerBlock(
                                modifier = Modifier
                                    .fillMaxWidth(0.6f)
                                    .height(12.dp),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ShimmerBlock(
                            modifier = Modifier
                                .width(78.dp)
                                .height(22.dp),
                        )
                        ShimmerBlock(
                            modifier = Modifier
                                .width(108.dp)
                                .height(38.dp),
                            cornerRadiusDp = 10,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HomeFeedSkeleton(
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("home_skeleton_loader"),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ShimmerBlock(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            cornerRadiusDp = 14,
        )
        ShimmerBlock(
            modifier = Modifier
                .fillMaxWidth()
                .height(172.dp),
            cornerRadiusDp = 18,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ShimmerBlock(modifier = Modifier.weight(1f).height(64.dp), cornerRadiusDp = 16)
            ShimmerBlock(modifier = Modifier.weight(1f).height(64.dp), cornerRadiusDp = 16)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ShimmerBlock(modifier = Modifier.weight(1f).height(64.dp), cornerRadiusDp = 16)
            ShimmerBlock(modifier = Modifier.weight(1f).height(64.dp), cornerRadiusDp = 16)
        }
        ShimmerBlock(
            modifier = Modifier
                .fillMaxWidth()
                .height(86.dp),
            cornerRadiusDp = 18,
        )
    }
}

@Composable
fun HomeBatchRowSkeleton(
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("home_batches_skeleton"),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        repeat(2) {
            Surface(
                color = ApexTheme.colors.cardSurface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, ApexTheme.colors.border),
                modifier = Modifier.width(236.dp),
            ) {
                Column {
                    ShimmerBlock(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f),
                        cornerRadiusDp = 0,
                    )
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ShimmerBlock(modifier = Modifier.fillMaxWidth(0.85f).height(15.dp))
                        ShimmerBlock(modifier = Modifier.fillMaxWidth(0.55f).height(12.dp))
                        ShimmerBlock(modifier = Modifier.width(72.dp).height(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun AnnouncementsSkeletonList(
    modifier: Modifier = Modifier,
    count: Int = 4,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("announcements_skeleton_loader"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(4) {
                ShimmerBlock(modifier = Modifier.width(70.dp).height(34.dp), cornerRadiusDp = 10)
            }
        }
        repeat(count) {
            Surface(
                color = ApexTheme.colors.cardSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, ApexTheme.colors.border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ShimmerBlock(modifier = Modifier.size(38.dp), cornerRadiusDp = 20)
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            ShimmerBlock(modifier = Modifier.fillMaxWidth(0.45f).height(14.dp))
                            ShimmerBlock(modifier = Modifier.fillMaxWidth(0.32f).height(11.dp))
                        }
                        ShimmerBlock(modifier = Modifier.width(68.dp).height(20.dp), cornerRadiusDp = 10)
                    }
                    ShimmerBlock(modifier = Modifier.fillMaxWidth().height(13.dp))
                    ShimmerBlock(modifier = Modifier.fillMaxWidth(0.84f).height(13.dp))
                    ShimmerBlock(modifier = Modifier.width(120.dp).height(28.dp), cornerRadiusDp = 8)
                }
            }
        }
    }
}

@Composable
fun ClassroomSkeletonList(
    modifier: Modifier = Modifier,
    count: Int = 3,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("classroom_skeleton_loader"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        repeat(count) {
            Surface(
                color = ApexTheme.colors.cardSurface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, ApexTheme.colors.border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ShimmerBlock(modifier = Modifier.size(56.dp), cornerRadiusDp = 14)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ShimmerBlock(modifier = Modifier.fillMaxWidth(0.75f).height(15.dp))
                        ShimmerBlock(modifier = Modifier.fillMaxWidth(0.5f).height(12.dp))
                    }
                    ShimmerBlock(modifier = Modifier.width(68.dp).height(36.dp), cornerRadiusDp = 10)
                }
            }
        }
    }
}
