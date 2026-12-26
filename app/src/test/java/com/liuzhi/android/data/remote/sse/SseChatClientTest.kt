package com.liuzhi.android.data.remote.sse

import com.liuzhi.android.data.remote.TokenProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.concurrent.TimeUnit

/**
 * SSE 解析单测，覆盖分工规范要求的五种情况：
 * 正常流 / 空行 / error 事件 / 中文不乱码 / 中途取消。
 * 另外补一条 401 分支，确认会话失效不清空页面内容只报错。
 */
class SseChatClientTest {

    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun normalStreamEmitsMetaDeltaDone() = runBlocking {
        enqueue(NORMAL_BODY)

        val events = newClient().chat("裂果是怎么回事").toList()

        assertEquals(4, events.size)
        val meta = events[0] as ChatEvent.Meta
        assertEquals("faq", meta.source)
        assertEquals("db-exact", meta.route)
        assertEquals("normal", meta.risk)
        assertEquals(1, meta.refs.size)
        assertEquals("裂果原因", meta.refs[0].title)

        val text = events.filterIsInstance<ChatEvent.Delta>().joinToString("") { it.text }
        assertEquals("裂果多因水分骤变引起，套袋可缓解。", text)
        assertTrue(events.last() is ChatEvent.Done)
    }

    @Test
    fun blankLinesAreIgnoredAndDoNotBreakParsing() = runBlocking {
        enqueue(BLANK_LINE_BODY)

        val events = newClient().chat("q").toList()

        // 连续空行不能产生"空事件"，只应留下两条有效事件
        assertEquals(2, events.size)
        assertEquals("A", (events[0] as ChatEvent.Delta).text)
        assertTrue(events[1] is ChatEvent.Done)
    }

    @Test
    fun errorEventIsDispatchedAsError() = runBlocking {
        enqueue(ERROR_BODY)

        val events = newClient().chat("").toList()

        assertEquals(1, events.size)
        val error = events[0] as ChatEvent.Error
        assertEquals("请输入问题", error.message)
    }

    @Test
    fun chineseTextSurvivesMultiByteDecoding() = runBlocking {
        enqueue(CHINESE_BODY)

        val events = newClient().chat("q").toList()

        val text = events.filterIsInstance<ChatEvent.Delta>().joinToString("") { it.text }
        assertEquals(CHINESE_EXPECTED, text)
        // 逐字核对关键片段，防止跨包截断导致的半个汉字
        assertTrue(text.contains("会理石榴"))
        assertTrue(text.contains("裂果"))
    }

    @Test
    fun cancelMidStreamStopsCollectingWithoutCrash() = runBlocking {
        enqueue(LONG_BODY)

        // take(1) 拿到达第一条增量后立即取消，模拟"发送中可停止"
        val first = newClient().chat("q").take(1).first()

        assertTrue(first is ChatEvent.Delta)
        assertEquals("第一段", (first as ChatEvent.Delta).text)
    }

    @Test
    fun unauthorizedClearsSessionAndReports() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(401)
                .setHeader("Content-Type", "application/json")
                .setBody("""{"code":401,"message":"请先登录","data":null}""")
        )
        val provider = RecordingTokenProvider()

        val events = newClient(provider).chat("q").toList()

        assertTrue(provider.unauthorizedCalled)
        assertEquals(1, events.size)
        assertTrue(events[0] is ChatEvent.Error)
    }

    private fun newClient(provider: TokenProvider = RecordingTokenProvider()): SseChatClient =
        SseChatClient(
            baseUrl = server.url("/").toString().trimEnd('/'),
            httpClient = OkHttpClient.Builder()
                .readTimeout(5, TimeUnit.SECONDS)
                .build(),
            tokenProvider = { provider }
        )

    private fun enqueue(body: String) {
        server.enqueue(
            MockResponse()
                .setHeader("Content-Type", "text/event-stream; charset=utf-8")
                .setBody(body)
        )
    }

    private class RecordingTokenProvider : TokenProvider {
        var unauthorizedCalled = false
        override fun currentToken(): String? = "test-token"
        override fun onUnauthorized() {
            unauthorizedCalled = true
        }
    }

    companion object {
        private const val NORMAL_BODY = "data: {\"type\":\"meta\",\"source\":\"faq\",\"route\":\"db-exact\",\"refs\":[{\"table\":\"faq\",\"title\":\"裂果原因\",\"source\":\"成员5_文章300\"}],\"risk\":\"normal\"}\n\n" +
            "data: {\"type\":\"delta\",\"text\":\"裂果多因水分骤变引起，\"}\n\n" +
            "data: {\"type\":\"delta\",\"text\":\"套袋可缓解。\"}\n\n" +
            "data: {\"type\":\"done\"}\n\n"

        private const val BLANK_LINE_BODY = "data: {\"type\":\"delta\",\"text\":\"A\"}\n\n" +
            "\n\n\n\n" +
            "data: {\"type\":\"done\"}\n\n\n"

        private const val ERROR_BODY = "data: {\"type\":\"error\",\"message\":\"请输入问题\"}\n\n"

        private const val CHINESE_EXPECTED = "会理石榴裂果多发生在雨季，果实成熟前遇连续降雨容易裂果。"

        private const val CHINESE_BODY = "data: {\"type\":\"delta\",\"text\":\"$CHINESE_EXPECTED\"}\n\n" +
            "data: {\"type\":\"done\"}\n\n"

        private const val LONG_BODY = "data: {\"type\":\"delta\",\"text\":\"第一段\"}\n\n" +
            "data: {\"type\":\"delta\",\"text\":\"第二段不该被读到\"}\n\n" +
            "data: {\"type\":\"done\"}\n\n"
    }
}
