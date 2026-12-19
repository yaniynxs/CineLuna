package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.utils.MarkdownParser

/**
 * MarkdownContentView:
 * Full-featured Material 3 Composable that renders rich structured Markdown:
 * - H1, H2, H3, H4 Headers with distinct hierarchy
 * - Styled Paragraphs with inline Bold, Italics, Code, Highlights, Links
 * - Blockquotes with vertical accent bar
 * - Syntax-styled Code Blocks with Copy button
 * - Task checklists with checkboxes
 * - Bullet and numbered lists
 * - Horizontal dividers
 */
@Composable
fun MarkdownContentView(
    markdown: String,
    modifier: Modifier = Modifier,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    primaryAccent: Color = Color(0xFF38BDF8),
    codeBgColor: Color = Color(0xFF0F172A),
    quoteBarColor: Color = Color(0xFF818CF8)
) {
    val blocks = remember(markdown) {
        MarkdownParser.parseBlocks(markdown)
    }

    if (blocks.isEmpty()) {
        Text(
            text = "No content to preview.",
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            style = MaterialTheme.typography.bodyMedium,
            modifier = modifier.padding(8.dp)
        )
        return
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("markdown_content_view"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        blocks.forEach { block ->
            when (block) {
                is MarkdownParser.MarkdownBlock.Header -> {
                    HeaderBlockView(block = block, primaryAccent = primaryAccent, textColor = textColor)
                }

                is MarkdownParser.MarkdownBlock.Paragraph -> {
                    ParagraphBlockView(text = block.text, primaryAccent = primaryAccent, textColor = textColor)
                }

                is MarkdownParser.MarkdownBlock.BlockQuote -> {
                    BlockQuoteView(
                        lines = block.lines,
                        quoteBarColor = quoteBarColor,
                        primaryAccent = primaryAccent,
                        textColor = textColor
                    )
                }

                is MarkdownParser.MarkdownBlock.CodeBlock -> {
                    CodeBlockView(
                        code = block.code,
                        language = block.language,
                        codeBgColor = codeBgColor
                    )
                }

                is MarkdownParser.MarkdownBlock.BulletListItem -> {
                    BulletListItemView(
                        block = block,
                        primaryAccent = primaryAccent,
                        textColor = textColor
                    )
                }

                is MarkdownParser.MarkdownBlock.NumberedListItem -> {
                    NumberedListItemView(
                        block = block,
                        primaryAccent = primaryAccent,
                        textColor = textColor
                    )
                }

                is MarkdownParser.MarkdownBlock.TaskListItem -> {
                    TaskListItemView(
                        block = block,
                        primaryAccent = primaryAccent,
                        textColor = textColor
                    )
                }

                is MarkdownParser.MarkdownBlock.HorizontalRule -> {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                        thickness = 1.dp,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
            }
        }
    }
}

/**
 * Compact inline Markdown Text for cards and snippets.
 */
@Composable
fun MarkdownText(
    markdown: String,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    textColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    primaryAccent: Color = Color(0xFF38BDF8)
) {
    val annotatedString = remember(markdown, primaryAccent) {
        MarkdownParser.parseToAnnotatedString(
            markdown = markdown,
            primaryColor = primaryAccent
        )
    }

    Text(
        text = annotatedString,
        color = textColor,
        maxLines = maxLines,
        overflow = overflow,
        style = style,
        modifier = modifier
    )
}

@Composable
private fun HeaderBlockView(
    block: MarkdownParser.MarkdownBlock.Header,
    primaryAccent: Color,
    textColor: Color
) {
    val (fontSize, fontWeight, showDivider) = when (block.level) {
        1 -> Triple(22.sp, FontWeight.Black, true)
        2 -> Triple(18.sp, FontWeight.ExtraBold, true)
        3 -> Triple(16.sp, FontWeight.Bold, false)
        4 -> Triple(15.sp, FontWeight.Bold, false)
        5 -> Triple(14.sp, FontWeight.SemiBold, false)
        else -> Triple(13.sp, FontWeight.SemiBold, false)
    }

    val annotatedTitle = remember(block.text, primaryAccent) {
        MarkdownParser.parseToAnnotatedString(
            markdown = block.text,
            primaryColor = primaryAccent
        )
    }

    Column(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
        Text(
            text = annotatedTitle,
            fontSize = fontSize,
            fontWeight = fontWeight,
            color = if (block.level <= 2) primaryAccent else textColor,
            lineHeight = (fontSize.value + 6).sp
        )
        if (showDivider) {
            Spacer(modifier = Modifier.height(4.dp))
            HorizontalDivider(
                color = primaryAccent.copy(alpha = if (block.level == 1) 0.35f else 0.2f),
                thickness = if (block.level == 1) 1.5.dp else 1.dp
            )
        }
    }
}

@Composable
private fun ParagraphBlockView(
    text: String,
    primaryAccent: Color,
    textColor: Color
) {
    val annotatedText = remember(text, primaryAccent) {
        MarkdownParser.parseToAnnotatedString(
            markdown = text,
            primaryColor = primaryAccent
        )
    }

    Text(
        text = annotatedText,
        color = textColor,
        fontSize = 14.5.sp,
        lineHeight = 22.sp
    )
}

@Composable
private fun BlockQuoteView(
    lines: List<String>,
    quoteBarColor: Color,
    primaryAccent: Color,
    textColor: Color
) {
    Surface(
        shape = RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .defaultMinSize(minHeight = 24.dp)
                    .background(quoteBarColor, RoundedCornerShape(2.dp))
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                lines.forEach { line ->
                    val annotatedLine = remember(line, primaryAccent) {
                        MarkdownParser.parseToAnnotatedString(
                            markdown = line,
                            primaryColor = primaryAccent
                        )
                    }
                    Text(
                        text = annotatedLine,
                        color = textColor.copy(alpha = 0.9f),
                        fontSize = 13.5.sp,
                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                        lineHeight = 20.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun CodeBlockView(
    code: String,
    language: String?,
    codeBgColor: Color
) {
    val context = LocalContext.current
    var isCopied by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = codeBgColor,
        border = BorderStroke(1.dp, Color(0xFF334155)),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Code block header bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1E293B).copy(alpha = 0.7f))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = language?.uppercase() ?: "CODE",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF94A3B8)
                )

                IconButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = ClipData.newPlainText("code", code)
                        clipboard.setPrimaryClip(clip)
                        isCopied = true
                        Toast.makeText(context, "Code copied to clipboard", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = if (isCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                        contentDescription = "Copy code",
                        tint = if (isCopied) Color(0xFF34D399) else Color(0xFF94A3B8),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            // Code content
            Box(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                Text(
                    text = code,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.5.sp,
                    color = Color(0xFFE2E8F0),
                    lineHeight = 18.sp
                )
            }
        }
    }
}

@Composable
private fun BulletListItemView(
    block: MarkdownParser.MarkdownBlock.BulletListItem,
    primaryAccent: Color,
    textColor: Color
) {
    val indentPadding = (block.level * 16).dp
    val annotatedItem = remember(block.text, primaryAccent) {
        MarkdownParser.parseToAnnotatedString(
            markdown = block.text,
            primaryColor = primaryAccent
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = indentPadding, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = "•",
            color = primaryAccent,
            fontWeight = FontWeight.Black,
            fontSize = 15.sp,
            modifier = Modifier.padding(end = 8.dp)
        )
        Text(
            text = annotatedItem,
            color = textColor,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun NumberedListItemView(
    block: MarkdownParser.MarkdownBlock.NumberedListItem,
    primaryAccent: Color,
    textColor: Color
) {
    val annotatedItem = remember(block.text, primaryAccent) {
        MarkdownParser.parseToAnnotatedString(
            markdown = block.text,
            primaryColor = primaryAccent
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = "${block.number}.",
            color = primaryAccent,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            modifier = Modifier.padding(end = 8.dp).widthIn(min = 20.dp)
        )
        Text(
            text = annotatedItem,
            color = textColor,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun TaskListItemView(
    block: MarkdownParser.MarkdownBlock.TaskListItem,
    primaryAccent: Color,
    textColor: Color
) {
    val annotatedItem = remember(block.text, primaryAccent) {
        MarkdownParser.parseToAnnotatedString(
            markdown = block.text,
            primaryColor = primaryAccent
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(4.dp),
            color = if (block.isChecked) primaryAccent else Color.Transparent,
            border = BorderStroke(1.5.dp, if (block.isChecked) primaryAccent else MaterialTheme.colorScheme.outline),
            modifier = Modifier.size(16.dp)
        ) {
            if (block.isChecked) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Checked",
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Text(
            text = annotatedItem,
            color = if (block.isChecked) textColor.copy(alpha = 0.6f) else textColor,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            modifier = Modifier.weight(1f)
        )
    }
}
