package dev.h1s97x.cnbpocket.ui.components

import android.app.Application
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class MarkdownImagePolicyTest {

    @Test
    fun externalImageShowsAltAndHostOnly() {
        val text = markdownImagePlaceholder(
            label = "架构图",
            raw = "https://cdn.example.com/images/arch.png?token=secret",
            baseUrl = "https://cnb.cool/",
            documentPath = "README.md",
        )

        assertEquals("图片：架构图（外部图片，未加载：cdn.example.com）", text)
        assertFalse(text.contains("secret"))
        assertFalse(text.contains("arch.png"))
    }

    @Test
    fun protocolRelativeImageResolvesHost() {
        assertEquals(
            "图片：logo（外部图片，未加载：img.example.org）",
            markdownImagePlaceholder("logo", "//img.example.org/logo.png", null, null),
        )
    }

    @Test
    fun sameRepoImageShowsRepoPathPlaceholder() {
        assertEquals(
            "图片：界面截图（仓库内图片 docs/images/ui.png，未加载）",
            markdownImagePlaceholder(
                label = "界面截图",
                raw = "images/ui.png",
                baseUrl = "https://cnb.cool/group/repo",
                documentPath = "docs/guide.md",
            ),
        )
        assertEquals(
            "图片：根目录图（仓库内图片 assets/root.png，未加载）",
            markdownImagePlaceholder("根目录图", "/assets/root.png", null, "docs/guide.md"),
        )
    }

    @Test
    fun emptyAltGetsFallbackNameAndUnparsableTargetStaysPlaceholder() {
        assertEquals(
            "图片：未命名图片（仓库内图片 image.png，未加载）",
            markdownImagePlaceholder("   ", "image.png", null, "README.md"),
        )
        assertEquals("图片：alt（未加载）", markdownImagePlaceholder("alt", "data:image/png;base64,AAAA", null, null))
        assertEquals(
            "图片：alt（未加载）",
            markdownImagePlaceholder("alt", "javascript:alert(1)", "https://cnb.cool/", "README.md"),
        )
    }

    @Test
    fun absoluteExternalImageShowsHostEvenWithoutDocumentPath() {
        assertEquals(
            "图片：badge（外部图片，未加载：static.example.net）",
            markdownImagePlaceholder(
                label = "badge",
                raw = "https://static.example.net/badge.svg",
                baseUrl = "https://cnb.cool/group/repo",
                documentPath = null,
            ),
        )
    }
}
