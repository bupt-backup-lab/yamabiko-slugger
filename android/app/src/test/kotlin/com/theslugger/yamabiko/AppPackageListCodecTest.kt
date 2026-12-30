package com.theslugger.yamabiko

import com.theslugger.yamabiko.data.AppPackageListCodec
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppPackageListCodecTest {

    @Test
    fun parseClipboardPackagesSupportsAllCommonFormatsAndUninstalledApps() {
        val raw = """
            # ClashMeta / Exclave / plain text
            com.android.chrome
            org.telegram.messenger, com.twitter.android; com.whatsapp
            - com.openai.chatgpt
            - "com.anthropic.claude"
            - 'com.google.android.youtube'
            package:com.custom.not_installed_1
            package:notion.id # inline comment
            // full line comment com.ignored.commented
            {"package_name": ["me.ele", "cmb.pb", "com.custom.not_installed_2"]}
            https://example.com/com.ignored.url
            1.1.1.1
            192.168.1.100
            com.android.chrome
        """.trimIndent()

        val parsed = AppPackageListCodec.parseClipboardPackages(raw)
        assertEquals(
            listOf(
                "com.android.chrome",
                "org.telegram.messenger",
                "com.twitter.android",
                "com.whatsapp",
                "com.openai.chatgpt",
                "com.anthropic.claude",
                "com.google.android.youtube",
                "com.custom.not_installed_1",
                "notion.id",
                "me.ele",
                "cmb.pb",
                "com.custom.not_installed_2"
            ),
            parsed
        )
    }

    @Test
    fun isValidPackageNameRejectsUrlsIpsAndMalformedTokens() {
        assertTrue(AppPackageListCodec.isValidPackageName("com.theslugger.yamabiko"))
        assertTrue(AppPackageListCodec.isValidPackageName("notion.id"))
        assertTrue(AppPackageListCodec.isValidPackageName("com.example.app_v2"))

        assertFalse(AppPackageListCodec.isValidPackageName(""))
        assertFalse(AppPackageListCodec.isValidPackageName("singleword"))
        assertFalse(AppPackageListCodec.isValidPackageName("1.1.1.1"))
        assertFalse(AppPackageListCodec.isValidPackageName("com..bar"))
        assertFalse(AppPackageListCodec.isValidPackageName(".com.bar"))
        assertFalse(AppPackageListCodec.isValidPackageName("https://example.com"))
        assertFalse(AppPackageListCodec.isValidPackageName("example.com:8443"))
    }

    @Test
    fun invertSelectionOnlyTogglesVisiblePackages() {
        val visible = listOf("com.a", "com.b", "com.c")
        val current = setOf("com.a", "com.hidden_selected")

        val inverted = AppPackageListCodec.invertSelection(visible, current)
        assertEquals(
            setOf("com.hidden_selected", "com.b", "com.c"),
            inverted
        )
    }

    @Test
    fun formatPackagesSortsAndDeduplicates() {
        val formatted = AppPackageListCodec.formatPackages(
            listOf(" org.telegram.messenger ", "com.android.chrome", "com.android.chrome", "")
        )
        assertEquals("com.android.chrome\norg.telegram.messenger", formatted)
    }
}
