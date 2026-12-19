package com.example

import com.example.utils.MarkdownParser
import org.junit.Assert.*
import org.junit.Test

class MarkdownParserTest {

    @Test
    fun testParseHeadersH1ThroughH6() {
        val markdown = """
            # Header 1
            ## Header 2
            ### Header 3
            #### Header 4
            ##### Header 5
            ###### Header 6
        """.trimIndent()

        val blocks = MarkdownParser.parseBlocks(markdown)
        assertEquals(6, blocks.size)
        assertTrue(blocks[0] is MarkdownParser.MarkdownBlock.Header)
        assertEquals(1, (blocks[0] as MarkdownParser.MarkdownBlock.Header).level)
        assertEquals("Header 1", (blocks[0] as MarkdownParser.MarkdownBlock.Header).text)

        assertEquals(2, (blocks[1] as MarkdownParser.MarkdownBlock.Header).level)
        assertEquals("Header 2", (blocks[1] as MarkdownParser.MarkdownBlock.Header).text)

        assertEquals(3, (blocks[2] as MarkdownParser.MarkdownBlock.Header).level)
        assertEquals(4, (blocks[3] as MarkdownParser.MarkdownBlock.Header).level)
        assertEquals(5, (blocks[4] as MarkdownParser.MarkdownBlock.Header).level)
        assertEquals(6, (blocks[5] as MarkdownParser.MarkdownBlock.Header).level)
    }

    @Test
    fun testParseTaskListItems() {
        val markdown = """
            - [ ] Buy telescope lens
            - [x] Check crescent visibility at sunset
            * [X] Log Hijri date
        """.trimIndent()

        val blocks = MarkdownParser.parseBlocks(markdown)
        assertEquals(3, blocks.size)
        assertTrue(blocks[0] is MarkdownParser.MarkdownBlock.TaskListItem)
        assertFalse((blocks[0] as MarkdownParser.MarkdownBlock.TaskListItem).isChecked)
        assertEquals("Buy telescope lens", (blocks[0] as MarkdownParser.MarkdownBlock.TaskListItem).text)

        assertTrue(blocks[1] is MarkdownParser.MarkdownBlock.TaskListItem)
        assertTrue((blocks[1] as MarkdownParser.MarkdownBlock.TaskListItem).isChecked)
        assertEquals("Check crescent visibility at sunset", (blocks[1] as MarkdownParser.MarkdownBlock.TaskListItem).text)

        assertTrue(blocks[2] is MarkdownParser.MarkdownBlock.TaskListItem)
        assertTrue((blocks[2] as MarkdownParser.MarkdownBlock.TaskListItem).isChecked)
    }

    @Test
    fun testParseListsAndQuotes() {
        val markdown = """
            - Item 1
            * Item 2
            1. Step one
            2. Step two
            > Quote line 1
            > Quote line 2
            ---
        """.trimIndent()

        val blocks = MarkdownParser.parseBlocks(markdown)
        assertEquals(6, blocks.size)
        assertTrue(blocks[0] is MarkdownParser.MarkdownBlock.BulletListItem)
        assertTrue(blocks[1] is MarkdownParser.MarkdownBlock.BulletListItem)
        assertTrue(blocks[2] is MarkdownParser.MarkdownBlock.NumberedListItem)
        assertEquals(1, (blocks[2] as MarkdownParser.MarkdownBlock.NumberedListItem).number)
        assertTrue(blocks[3] is MarkdownParser.MarkdownBlock.NumberedListItem)
        assertEquals(2, (blocks[3] as MarkdownParser.MarkdownBlock.NumberedListItem).number)
        assertTrue(blocks[4] is MarkdownParser.MarkdownBlock.BlockQuote)
        assertEquals(2, (blocks[4] as MarkdownParser.MarkdownBlock.BlockQuote).lines.size)
        assertTrue(blocks[5] is MarkdownParser.MarkdownBlock.HorizontalRule)
    }

    @Test
    fun testParseCodeBlock() {
        val markdown = """
            ```kotlin
            val phase = "Waxing Crescent"
            println(phase)
            ```
        """.trimIndent()

        val blocks = MarkdownParser.parseBlocks(markdown)
        assertEquals(1, blocks.size)
        assertTrue(blocks[0] is MarkdownParser.MarkdownBlock.CodeBlock)
        val codeBlock = blocks[0] as MarkdownParser.MarkdownBlock.CodeBlock
        assertEquals("kotlin", codeBlock.language)
        assertTrue(codeBlock.code.contains("Waxing Crescent"))
    }

    @Test
    fun testParseToAnnotatedStringContainsStyles() {
        val markdown = "**Bold text** and *italic text* and `inline code` and [Link](https://example.com)"
        val annotatedString = MarkdownParser.parseToAnnotatedString(markdown)

        assertNotNull(annotatedString)
        assertTrue(annotatedString.text.isNotEmpty())
        assertTrue(annotatedString.text.contains("Bold text"))
        assertTrue(annotatedString.text.contains("italic text"))
        assertTrue(annotatedString.text.contains("inline code"))
        assertTrue(annotatedString.spanStyles.isNotEmpty())
    }

    @Test
    fun testExtractPlainText() {
        val markdown = "## Observations\n\n**Moon**: 4.5% illumination at *sunset*."
        val plainText = MarkdownParser.extractPlainText(markdown)
        assertFalse(plainText.contains("**"))
        assertFalse(plainText.contains("##"))
        assertTrue(plainText.contains("Moon: 4.5% illumination at sunset."))
    }
}
