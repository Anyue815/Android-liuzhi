package com.liuzhi.android.data.repo

import com.liuzhi.android.core.net.ApiException
import com.liuzhi.android.data.dto.ChatMetaDto
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

/** 成员4 4-4：SSE 解析单测，覆盖正常流、空行/多事件、error 事件、中文、中途取消。 */
class ChatSseReaderTest {

    private lateinit var server: MockWebServer
    private val client = OkHttpClient()

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun runReader(response: MockResponse): Pair<Boolean, Pair<String, ChatMetaDto?>> {
        server.enqueue(response)
        val request = Request.Builder().url(server.url("/api/ai/chat")).build()
        val deltas = StringBuilder()
        var meta: ChatMetaDto? = null
        val call = client.newCall(request)
        val finished = call.execute().use { resp ->
            assertEquals(200, resp.code)
            ChatSseReader(
                onDelta = { deltas.append(it) },
                onMeta = { meta = it }
            ).read(resp.body!!.source())
        }
        return finished to (deltas.toString() to meta)
    }

    @Test
    fun normalStream_deltaMetaDone() {
        val body = listOf(
            "data: {\"type\":\"delta\",\"text\":\"你好\"}",
            "",
            "data: {\"type\":\"delta\",\"text\":\"，榴知\"}",
            "",
            "data: {\"type\":\"meta\",\"source\":\"doubao\",\"route\":\"hybrid\",\"refs\":[{\"table\":\"faq\",\"title\":\"贮藏\",\"chunkId\":\"faq-547-1\"}]}",
            "",
            "data: {\"type\":\"done\"}",
            ""
        ).joinToString("\n")
        val (finished, payload) = runReader(MockResponse().setResponseCode(200).setBody(body))
        assertTrue(finished)
        assertEquals("你好，榴知", payload.first)
        assertEquals("doubao", payload.second?.source)
        assertEquals("hybrid", payload.second?.route)
        assertEquals("faq-547-1", payload.second?.refs?.firstOrNull()?.chunkId)
    }

    @Test
    fun blankLinesAndComments_areIgnored() {
        val body = listOf(
            ": keep-alive",
            "",
            "data: {\"type\":\"delta\",\"text\":\"A\"}",
            "",
            "",
            ": ping",
            "data: {\"type\":\"delta\",\"text\":\"B\"}",
            "",
            "data: {\"type\":\"done\"}",
            ""
        ).joinToString("\n")
        val (finished, payload) = runReader(MockResponse().setResponseCode(200).setBody(body))
        assertTrue(finished)
        assertEquals("AB", payload.first)
    }

    @Test
    fun errorEvent_throwsApiExceptionWithMessage() {
        val body = listOf(
            "data: {\"type\":\"delta\",\"text\":\"已生成\"}",
            "",
            "data: {\"type\":\"error\",\"message\":\"模型超时\"}",
            ""
        ).joinToString("\n")
        server.enqueue(MockResponse().setResponseCode(200).setBody(body))
        val request = Request.Builder().url(server.url("/api/ai/chat")).build()
        val deltas = StringBuilder()
        try {
            client.newCall(request).execute().use { resp ->
                ChatSseReader(onDelta = { deltas.append(it) }).read(resp.body!!.source())
            }
            fail("error 事件应抛 ApiException")
        } catch (e: ApiException) {
            assertEquals("模型超时", e.message)
        }
        assertEquals("已生成", deltas.toString())
    }

    @Test
    fun chineseText_utf8Intact() {
        val text = "会理石榴适栽土壤 pH 6.5—7.5，裂果要稳水。"
        val body = listOf(
            "data: {\"type\":\"delta\",\"text\":\"$text\"}",
            "",
            "data: {\"type\":\"done\"}",
            ""
        ).joinToString("\n")
        val (finished, payload) = runReader(MockResponse().setResponseCode(200).setBody(body))
        assertTrue(finished)
        assertEquals(text, payload.first)
        assertFalse(payload.first.contains('\uFFFD'))
    }

    @Test
    fun cancelMidStream_keepsPartialAndEnds() {
        val body = listOf(
            "data: {\"type\":\"delta\",\"text\":\"第一段\"}",
            "",
            "data: {\"type\":\"delta\",\"text\":\"第二段\"}",
            "",
            "data: {\"type\":\"done\"}",
            ""
        ).joinToString("\n")
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(body)
                .throttleBody(8, 200, TimeUnit.MILLISECONDS)
        )
        val request = Request.Builder().url(server.url("/api/ai/chat")).build()
        val call = client.newCall(request)
        val firstDelta = CountDownLatch(1)
        val deltas = AtomicReference("")
        val failure = AtomicReference<Throwable?>(null)
        val readerCall = OkHttpClient().newCall(request)

        val worker = Thread {
            try {
                readerCall.execute().use { resp ->
                    ChatSseReader(onDelta = {
                        deltas.set(deltas.get() + it)
                        firstDelta.countDown()
                    }).read(resp.body!!.source())
                }
            } catch (t: Throwable) {
                failure.set(t)
            }
        }
        worker.start()
        assertTrue("应收到首段增量", firstDelta.await(5, TimeUnit.SECONDS))
        readerCall.cancel()
        worker.join(5000)
        assertFalse("取消后读取线程应结束", worker.isAlive)
        assertTrue("取消后应保留已生成文本", deltas.get().contains("第一段"))
        val error = failure.get()
        assertTrue("取消应以 IOException 结束", error == null || error is IOException)
        call.cancel()
    }
}