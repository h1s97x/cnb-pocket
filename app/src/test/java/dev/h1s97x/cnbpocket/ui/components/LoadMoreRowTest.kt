package dev.h1s97x.cnbpocket.ui.components

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.h1s97x.cnbpocket.ui.theme.CnbPocketTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class, qualifiers = "w360dp-h640dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LoadMoreRowTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun errorDetailIsShownWithRetryAction() {
        var retries = 0
        var loads = 0
        compose.setContent {
            CnbPocketTheme(dynamicColor = false) {
                LoadMoreRow(
                    loading = false,
                    hasMore = true,
                    error = " 请求太频繁，60 秒后再试。 ",
                    onLoadMore = { loads++ },
                    onRetry = { retries++ },
                )
            }
        }

        compose.onNodeWithText("请求太频繁，60 秒后再试。").assertIsDisplayed()
        compose.onNodeWithText("点此重试").assertIsDisplayed().performClick()
        compose.onNodeWithText("加载失败，点此重试").assertDoesNotExist()
        compose.onNodeWithText("加载更多").assertDoesNotExist()
        assertEquals(1, retries)
        assertEquals(0, loads)
    }

    @Test
    fun blankErrorFallsBackToGenericRetryLabel() {
        var retries = 0
        compose.setContent {
            CnbPocketTheme(dynamicColor = false) {
                LoadMoreRow(
                    loading = false,
                    hasMore = true,
                    error = "   ",
                    onLoadMore = {},
                    onRetry = { retries++ },
                )
            }
        }

        compose.onNodeWithText("加载失败，点此重试").assertIsDisplayed().performClick()
        assertEquals(1, retries)
    }

    @Test
    fun nullErrorWithoutMoreContentDoesNotRender() {
        compose.setContent {
            CnbPocketTheme(dynamicColor = false) {
                LoadMoreRow(loading = false, hasMore = false, error = null, onLoadMore = {})
            }
        }

        compose.onNodeWithText("加载失败，点此重试").assertDoesNotExist()
        compose.onNodeWithText("加载更多").assertDoesNotExist()
        compose.onNodeWithText("加载中…").assertDoesNotExist()
    }

    @Test
    fun nullErrorWithMoreContentInvokesLoadMore() {
        var loads = 0
        var retries = 0
        compose.setContent {
            CnbPocketTheme(dynamicColor = false) {
                LoadMoreRow(
                    loading = false,
                    hasMore = true,
                    error = null,
                    onLoadMore = { loads++ },
                    onRetry = { retries++ },
                )
            }
        }

        compose.onNodeWithText("加载更多").assertIsDisplayed().performClick()
        assertEquals(1, loads)
        assertEquals(0, retries)
    }
}
