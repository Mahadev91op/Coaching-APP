package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.StandaloneNote
import com.example.ui.components.MediumTag
import com.example.ui.components.formatInr
import com.example.ui.theme.ApexTheme

@Composable
fun SampleNoteReaderDialog(
    note: StandaloneNote,
    isBookmarked: Boolean,
    onBookmarkToggle: () -> Unit,
    onUnlockClick: () -> Unit,
    onDismiss: () -> Unit,
) {
    val pages = note.samplePages
    var pageIndex by remember { mutableIntStateOf(0) }
    var textScale by remember { mutableFloatStateOf(1f) }
    val page = pages.getOrNull(pageIndex)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top Reader Bar
                Surface(color = MaterialTheme.colorScheme.surface) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("close_reader_button"),
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close sample reader")
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "FREE SAMPLE PREVIEW",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ApexTheme.colors.success,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = note.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(onClick = { textScale = (textScale - 0.1f).coerceAtLeast(0.85f) }) {
                                Text("A-", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            }
                            IconButton(onClick = { textScale = (textScale + 0.1f).coerceAtMost(1.3f) }) {
                                Text("A+", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            }
                            IconButton(onClick = onBookmarkToggle) {
                                Icon(
                                    imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                    contentDescription = if (isBookmarked) "Remove bookmark" else "Save note",
                                    tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                        HorizontalDivider(color = ApexTheme.colors.border)
                    }
                }

                // Reader Page Body
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MediumTag(note.medium)
                            Surface(
                                color = ApexTheme.colors.notesTealSoft,
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Text(
                                    text = note.subject,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ApexTheme.colors.notesTeal,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                        Text(
                            text = "Sample ${pageIndex + 1} of ${pages.size.coerceAtLeast(1)} (${note.pageCount} total pgs)",
                            style = MaterialTheme.typography.labelSmall,
                            color = ApexTheme.colors.mutedText,
                        )
                    }

                    if (page != null) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, ApexTheme.colors.border),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Text(
                                    text = "Page ${page.pageNumber} · ${page.heading}",
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontSize = (20 * textScale).sp,
                                        lineHeight = (26 * textScale).sp,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = page.body,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = (15 * textScale).sp,
                                        lineHeight = (24 * textScale).sp,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (page.formulaBox.isNotBlank()) {
                                    Surface(
                                        color = ApexTheme.colors.tint,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, ApexTheme.colors.border),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = page.formulaBox,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = (13.5 * textScale).sp,
                                            ),
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(14.dp),
                                        )
                                    }
                                }
                                if (page.keyPoints.isNotEmpty()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = "High-Yield Exam Takeaways",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        page.keyPoints.forEach { pt ->
                                            Row(verticalAlignment = Alignment.Top) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = ApexTheme.colors.success,
                                                    modifier = Modifier
                                                        .padding(top = 2.dp)
                                                        .size(16.dp),
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = pt,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontSize = (14 * textScale).sp,
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Page stepper
                    if (pages.size > 1) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            OutlinedButton(
                                onClick = { pageIndex-- },
                                enabled = pageIndex > 0,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Previous")
                            }
                            OutlinedButton(
                                onClick = { pageIndex++ },
                                enabled = pageIndex < pages.lastIndex,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                            ) {
                                Text("Next")
                                Spacer(Modifier.width(6.dp))
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, Modifier.size(16.dp))
                            }
                        }
                    }
                }

                // Unlock Footer CTA
                Surface(color = MaterialTheme.colorScheme.surface) {
                    Column {
                        HorizontalDivider(color = ApexTheme.colors.border)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = "Full ${note.pageCount}-page PDF",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ApexTheme.colors.mutedText,
                                )
                                Text(
                                    text = formatInr(note.priceInr),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Button(
                                onClick = onUnlockClick,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("unlock_full_pdf_button"),
                            ) {
                                Text("Unlock Full PDF")
                            }
                        }
                    }
                }
            }
        }
    }
}
