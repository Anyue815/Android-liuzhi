package com.liuzhi.android.ui.chat

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.liuzhi.android.R
import com.liuzhi.android.core.SessionStore
import com.liuzhi.android.core.net.ApiException
import com.liuzhi.android.core.ui.UiKit
import com.liuzhi.android.core.util.ImageTools
import com.liuzhi.android.core.util.TtsSpeaker
import com.liuzhi.android.core.util.VoiceRecorder
import com.liuzhi.android.data.dto.ChatImageDto
import com.liuzhi.android.data.dto.ChatMetaDto
import com.liuzhi.android.data.dto.ChatTurnDto
import com.liuzhi.android.data.dto.RecognitionImageDto
import com.liuzhi.android.data.repo.ChatRepo
import com.liuzhi.android.data.repo.CommonRepo
import com.liuzhi.android.databinding.ActivityChatBinding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * AI 问答：SSE 逐段上屏 + 来源标注 + 拍照/相册随问 + 语音提问 + 语音播报。
 * 与小程序 pages/ai/chat 的交互口径一致；网络层沿用成员1 的 ApiClient。
 */
class ChatActivity : AppCompatActivity() {

    private companion object {
        const val DEFAULT_PHOTO_QUESTION = "这棵石榴怎么了？"
        const val GREETING = "你好！我是榴知，可以问我石榴品种、病虫害、施肥、天气问题，点下方麦克风说话、点相机拍叶子或果子识别。"
        const val PREFS = "liuzhi_chat"
        const val KEY_HISTORY = "history"
        const val KEY_SPEAK = "speak_enabled"
        const val VISION_MAX_BASE64 = 2 * 1024 * 1024
    }

    private data class ChatMessage(
        val role: String,
        val text: String,
        val label: String? = null,
        val imagePath: String? = null
    )

    private lateinit var binding: ActivityChatBinding
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var chatRepo: ChatRepo
    private lateinit var commonRepo: CommonRepo
    private lateinit var tts: TtsSpeaker
    private val recorder by lazy { VoiceRecorder(this) }
    private val gson = Gson()
    private val mainHandler = Handler(Looper.getMainLooper())

    private val messages = mutableListOf<ChatMessage>()
    private var pendingImage: File? = null
    private var pendingRecognition: RecognitionImageDto? = null
    private var streaming = false
    private var finished = false
    private var streamingText = StringBuilder()
    private var streamingTextView: TextView? = null
    private var streamingLabelView: TextView? = null
    private var streamMeta: ChatMetaDto? = null
    private var pendingFlush = false
    private var speakEnabled = true
    private var cameraFile: File? = null
    private var recording = false

    private val flushTask = Runnable {
        pendingFlush = false
        streamingTextView?.text = streamingSnapshot()
        scrollToBottom()
    }

    private val timeoutTask = Runnable {
        if (streaming) {
            chatRepo.cancel()
            finishStreaming("回答超时，已保留生成内容，可重试")
        }
    }

    private val takePicture = registerForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        val file = cameraFile
        if (saved && file != null && file.exists()) {
            confirmPickedImage(file)
        }
    }

    private val pickImage = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            copyToCache(uri)?.let { confirmPickedImage(it) }
        }
    }

    private val recordPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startRecording() else UiKit.toast(this, "没有麦克风权限，无法语音提问")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityChatBinding.inflate(layoutInflater)
        setContentView(binding.root)
        UiKit.applySystemBars(binding.root)
        if (!SessionStore.isLoggedIn(this)) {
            UiKit.toast(this, "请先登录")
            finish()
            return
        }
        chatRepo = ChatRepo(this)
        commonRepo = CommonRepo(this)
        tts = TtsSpeaker(this).also { it.init() }
        speakEnabled = getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean(KEY_SPEAK, true)

        binding.btnBack.setOnClickListener { finish() }
        binding.btnClear.setOnClickListener { confirmClear() }
        binding.btnSpeakToggle.setOnClickListener { toggleSpeak() }
        binding.btnSend.setOnClickListener { send() }
        binding.btnStop.setOnClickListener { stopStreaming() }
        binding.btnCamera.setOnClickListener { openCamera() }
        binding.btnAlbum.setOnClickListener { pickFromAlbum() }
        binding.btnVoice.setOnClickListener { toggleVoice() }
        binding.btnRemovePending.setOnClickListener { clearPending() }
        updateSpeakLabel()
        restoreHistory()
    }

    override fun onDestroy() {
        preserveStreamingOnLeave()
        super.onDestroy()
        mainHandler.removeCallbacksAndMessages(null)
        chatRepo.cancel()
        tts.release()
        if (recording) recorder.cancel()
        scope.cancel()
    }

    // ---------- 历史与渲染 ----------

    private fun restoreHistory() {
        val raw = getSharedPreferences(PREFS, MODE_PRIVATE).getString(KEY_HISTORY, null)
        val type = object : TypeToken<List<ChatMessage>>() {}.type
        val saved = runCatching { gson.fromJson<List<ChatMessage>>(raw, type) }.getOrNull()
        messages.clear()
        if (saved.isNullOrEmpty()) {
            messages.add(ChatMessage("ai", GREETING))
        } else {
            messages.addAll(saved)
        }
        binding.llMessages.removeAllViews()
        messages.forEach { appendBubble(it) }
        scrollToBottom()
    }

    private fun persistHistory(sync: Boolean = false) {
        val trimmed = messages.takeLast(30)
        val editor = getSharedPreferences(PREFS, MODE_PRIVATE).edit()
            .putString(KEY_HISTORY, gson.toJson(trimmed))
        if (sync) editor.commit() else editor.apply()
    }

    /** 离开页面时若仍在流式回答：取消请求，保留已生成部分并落盘，返回后可长按重试。 */
    private fun preserveStreamingOnLeave() {
        if (!streaming) return
        streaming = false
        finished = true
        mainHandler.removeCallbacks(timeoutTask)
        mainHandler.removeCallbacks(flushTask)
        chatRepo.cancel()
        val partial = streamingSnapshot()
        if (messages.isNotEmpty() && messages.last().role == "ai") {
            messages[messages.size - 1] = messages.last().copy(
                text = partial.ifBlank { "回答中断，可重试" },
                label = streamingLabelView?.text?.toString()?.takeIf { it.isNotBlank() }
            )
        }
        persistHistory(sync = true)
    }

    private fun appendBubble(message: ChatMessage): Pair<TextView?, TextView> {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = if (message.role == "user") Gravity.END else Gravity.START
            setPadding(0, UiKit.dp(this@ChatActivity, 5f), 0, UiKit.dp(this@ChatActivity, 5f))
        }
        val column = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        message.imagePath?.let { path ->
            val file = File(path)
            if (file.exists()) {
                val image = ImageView(this).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        UiKit.dp(this@ChatActivity, 132f),
                        UiKit.dp(this@ChatActivity, 132f)
                    ).apply { bottomMargin = UiKit.dp(this@ChatActivity, 4f) }
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    setImageBitmap(BitmapFactory.decodeFile(path))
                }
                column.addView(image)
            }
        }

        var textView: TextView? = null
        if (message.text.isNotEmpty() || message.role == "ai") {
            textView = UiKit.text(
                this,
                message.text,
                14.5f,
                if (message.role == "user") R.color.card_white else R.color.text_primary
            ).apply {
                maxWidth = (resources.displayMetrics.widthPixels * 0.74f).toInt()
                setPadding(
                    UiKit.dp(this@ChatActivity, 12f),
                    UiKit.dp(this@ChatActivity, 9f),
                    UiKit.dp(this@ChatActivity, 12f),
                    UiKit.dp(this@ChatActivity, 9f)
                )
                background = bubbleBackground(message.role == "user")
            }
            column.addView(textView)
        }

        val labelView = UiKit.text(this, message.label.orEmpty(), 11f, R.color.muted).apply {
            setPadding(UiKit.dp(this@ChatActivity, 4f), UiKit.dp(this@ChatActivity, 3f), 0, 0)
            visibility = if (message.label.isNullOrBlank()) View.GONE else View.VISIBLE
        }
        column.addView(labelView)

        if (message.role == "ai" && message.text.isNotEmpty()) {
            column.setOnLongClickListener {
                val actions = mutableListOf("朗读这条回答", "复制文字")
                val canRetry = message === messages.lastOrNull() && messages.any { it.role == "user" }
                if (canRetry) actions.add("重试这次回答")
                AlertDialog.Builder(this)
                    .setItems(actions.toTypedArray()) { _, which ->
                        when (which) {
                            0 -> tts.speak(message.text)
                            1 -> copyText(message.text)
                            2 -> retryLast()
                        }
                    }
                    .show()
                true
            }
        }

        row.addView(column)
        binding.llMessages.addView(row)
        return textView to labelView
    }

    private fun bubbleBackground(user: Boolean): GradientDrawable {
        val background = UiKit.rounded(
            this,
            UiKit.color(this, if (user) R.color.olive_green else R.color.card_white),
            13f
        )
        if (!user) {
            background.setStroke(UiKit.dp(this, 1f), UiKit.color(this, R.color.card_stroke))
        }
        return background
    }

    private fun scrollToBottom() {
        binding.svChat.post { binding.svChat.fullScroll(View.FOCUS_DOWN) }
    }

    private fun copyText(text: String) {
        val clipboard = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
        clipboard.setPrimaryClip(android.content.ClipData.newPlainText("榴知回答", text))
        UiKit.toast(this, "已复制")
    }

    // ---------- 发送与流式 ----------

    private fun send() {
        if (streaming) {
            UiKit.toast(this, "上一条还在回答，可先停止")
            return
        }
        val text = binding.etInput.text.toString().trim()
        val imageFile = pendingImage
        if (text.isEmpty() && imageFile == null) return

        val userText = text.ifEmpty { DEFAULT_PHOTO_QUESTION }
        val history = messages.takeLast(10).map { ChatTurnDto(it.role, it.text) }
        val recognition = pendingRecognition

        messages.add(ChatMessage("user", userText, imagePath = imageFile?.absolutePath))
        appendBubble(messages.last())
        binding.etInput.setText("")
        clearPending()
        startAssistantStream(userText, imageFile, history, recognition)
    }

    private fun startAssistantStream(
        userText: String,
        imageFile: File?,
        history: List<ChatTurnDto>,
        recognition: RecognitionImageDto?
    ) {
        messages.add(ChatMessage("ai", ""))
        val (textView, labelView) = appendBubble(messages.last())
        streaming = true
        finished = false
        streamingText = StringBuilder()
        streamingTextView = textView
        streamingLabelView = labelView
        streamMeta = null
        binding.rowThinking.visibility = View.VISIBLE
        binding.tvThinking.text = if (imageFile != null) "正在识别照片并回答…" else "正在回答…"
        scrollToBottom()
        mainHandler.postDelayed(timeoutTask, 40_000)

        scope.launch {
            try {
                val image = imageFile?.let { buildImage(it, recognition) }
                if (image != null) binding.tvThinking.text = "正在回答…"
                chatRepo.stream(
                    message = userText,
                    history = history,
                    image = image,
                    onDelta = { delta -> appendDelta(delta) },
                    onMeta = { meta -> mainHandler.post { applyMeta(meta) } }
                )
                finishStreaming(null)
            } catch (e: ApiException) {
                finishStreaming(e.message)
            } catch (e: Exception) {
                val cancelled = e.message?.contains("Canceled", ignoreCase = true) == true ||
                    e.message?.contains("closed", ignoreCase = true) == true
                finishStreaming(if (cancelled) null else (e.message ?: "回答失败，请稍后重试"))
            }
        }
    }

    private fun retryLast() {
        if (streaming) {
            UiKit.toast(this, "上一条还在回答，可先停止")
            return
        }
        val userIndex = messages.indexOfLast { it.role == "user" }
        if (userIndex < 0) return
        val user = messages[userIndex]
        val lastAiIndex = messages.indexOfLast { it.role == "ai" }
        if (lastAiIndex > userIndex) messages.removeAt(lastAiIndex)
        val history = messages.subList(0, userIndex).takeLast(10).map { ChatTurnDto(it.role, it.text) }
        binding.llMessages.removeAllViews()
        messages.forEach { appendBubble(it) }
        startAssistantStream(user.text, user.imagePath?.let { File(it) }, history, null)
    }

    private suspend fun buildImage(file: File, recognized: RecognitionImageDto?): ChatImageDto {
        var dto = ChatImageDto(recognized = true)
        val result = recognized ?: runCatching { commonRepo.recognizeImage(file) }.getOrNull()
        result?.let {
            val top = it.alternatives?.firstOrNull()
            dto = dto.copy(
                name = it.fields?.cropName ?: top?.name,
                score = top?.score,
                recognized = it.recognized,
                variety = it.matchedVariety?.name
            )
        }
        val compressed = withContext(Dispatchers.IO) {
            val target = ImageTools.newCacheFile(this@ChatActivity, "chat-send")
            runCatching { ImageTools.compress(file, target, 78) }.getOrDefault(file)
        }
        var base64 = withContext(Dispatchers.IO) { ImageTools.base64(compressed) }
        if (base64.length > VISION_MAX_BASE64) {
            val smaller = withContext(Dispatchers.IO) {
                val target = ImageTools.newCacheFile(this@ChatActivity, "chat-send-small")
                runCatching { ImageTools.compress(compressed, target, 50) }.getOrDefault(compressed)
            }
            base64 = withContext(Dispatchers.IO) { ImageTools.base64(smaller) }
        }
        return dto.copy(base64 = base64, mime = "image/jpeg")
    }

    private fun streamingSnapshot(): String = synchronized(streamingText) { streamingText.toString() }

    private fun appendDelta(delta: String) {
        synchronized(streamingText) { streamingText.append(delta) }
        mainHandler.post {
            if (!pendingFlush) {
                pendingFlush = true
                mainHandler.postDelayed(flushTask, 80)
            }
        }
    }

    private fun applyMeta(meta: ChatMetaDto) {
        streamMeta = meta
        val base = sourceLabel(meta.source, meta.route)
        val refs = meta.refs.orEmpty()
            .mapNotNull { it.title?.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(3)
        val label = buildString {
            if (base.isNotBlank()) append(base)
            if (refs.isNotEmpty()) {
                if (isNotEmpty()) append('\n')
                append("参考来源：").append(refs.joinToString("；"))
            }
        }
        streamingLabelView?.apply {
            text = label
            visibility = if (label.isBlank()) View.GONE else View.VISIBLE
        }
    }

    private fun sourceLabel(source: String?, route: String?): String {
        if (source.isNullOrBlank()) return ""
        val byModel = source == "doubao" || source == "qianfan" || source == "openai" || source == "custom"
        return when {
            byModel && route == "db-exact" -> "知识库·AI 整理"
            byModel -> "AI 生成"
            source == "db-exact" || source == "faq" || source == "pests" || source == "variety" || source == "calendar" -> "知识库直引"
            source == "template-direct" -> "知识库原文"
            source == "local" || source == "template-fallback" || source == "template" -> "本地兜底"
            else -> source
        }
    }

    private fun finishStreaming(error: String?) {
        if (finished) return
        finished = true
        streaming = false
        mainHandler.removeCallbacks(timeoutTask)
        mainHandler.removeCallbacks(flushTask)
        val raw = streamingSnapshot()
        val content = raw.ifBlank {
            when {
                error != null -> "抱歉，$error"
                else -> "抱歉，我暂时回答不了，请稍后再试"
            }
        }
        streamingTextView?.text = content
        binding.rowThinking.visibility = View.GONE
        if (messages.isNotEmpty() && messages.last().role == "ai") {
            messages[messages.size - 1] = messages.last().copy(
                text = content,
                label = streamingLabelView?.text?.toString()?.takeIf { it.isNotBlank() }
            )
        }
        persistHistory()
        scrollToBottom()
        if (error != null && raw.isEmpty()) UiKit.toast(this, error)
        if (speakEnabled && !content.startsWith("抱歉")) tts.speak(content)
    }

    private fun stopStreaming() {
        if (!streaming) return
        chatRepo.cancel()
        finishStreaming(null)
        UiKit.toast(this, "已停止，已保留生成内容")
    }

    private fun confirmClear() {
        UiKit.confirm(this, "清空对话", "确定清空所有聊天记录吗？") {
            if (streaming) {
                chatRepo.cancel()
                finishStreaming(null)
            }
            getSharedPreferences(PREFS, MODE_PRIVATE).edit().remove(KEY_HISTORY).apply()
            messages.clear()
            messages.add(ChatMessage("ai", "已清空。有什么可以帮你的？"))
            binding.llMessages.removeAllViews()
            messages.forEach { appendBubble(it) }
        }
    }

    private fun toggleSpeak() {
        speakEnabled = !speakEnabled
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean(KEY_SPEAK, speakEnabled).apply()
        if (!speakEnabled) tts.stop()
        updateSpeakLabel()
    }

    private fun updateSpeakLabel() {
        binding.btnSpeakToggle.text = if (speakEnabled) "朗读 开" else "朗读 关"
    }

    // ---------- 拍照 / 相册 / 语音 ----------

    private fun openCamera() {
        val file = ImageTools.newCacheFile(this, "chat-camera")
        cameraFile = file
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
        runCatching { takePicture.launch(uri) }.onFailure {
            UiKit.toast(this, "没有可用的相机应用")
        }
    }

    private fun pickFromAlbum() {
        runCatching {
            pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }.onFailure { UiKit.toast(this, "相册不可用") }
    }

    private fun copyToCache(uri: Uri): File? = runCatching {
        val target = ImageTools.newCacheFile(this, "chat-album")
        contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        }
        target.takeIf { it.exists() && it.length() > 0 }
    }.getOrNull()

    /** 选图后先识别，并把识别结果交给用户确认，确认后才带入问答。 */
    private fun confirmPickedImage(file: File) {
        scope.launch {
            val dialog = UiKit.loading(this@ChatActivity, "识别中…")
            dialog.show()
            val result = runCatching { commonRepo.recognizeImage(file) }.getOrNull()
            dialog.dismiss()
            val top = result?.alternatives?.firstOrNull()
            val crop = result?.fields?.cropName ?: top?.name
            val variety = result?.matchedVariety?.name
            val score = top?.score
            val summary = buildString {
                if (!crop.isNullOrBlank()) {
                    append("识别到：").append(crop)
                    if (!variety.isNullOrBlank()) append("（品种：").append(variety).append("）")
                    if (score != null) append("，置信度 ").append("%.1f%%".format(score * 100)).append("")
                } else {
                    append("未能识别出明确的作物或品种")
                }
                append("\n\n是否将这张照片带入问答？")
            }
            AlertDialog.Builder(this@ChatActivity)
                .setTitle("识别结果确认")
                .setMessage(summary)
                .setPositiveButton("带入问答") { _, _ ->
                    applyPendingImage(file, result, crop, variety, score)
                }
                .setNegativeButton("取消") { _, _ -> runCatching { file.delete() } }
                .setOnCancelListener { runCatching { file.delete() } }
                .show()
        }
    }

    private fun applyPendingImage(
        file: File,
        recognition: RecognitionImageDto?,
        crop: String?,
        variety: String?,
        score: Double?
    ) {
        pendingImage = file
        pendingRecognition = recognition
        binding.rowPending.visibility = View.VISIBLE
        binding.ivPending.setImageBitmap(BitmapFactory.decodeFile(file.absolutePath))
        val hint = listOfNotNull(
            crop?.takeIf { it.isNotBlank() }?.let { "识别为 $it${variety?.takeIf { v -> v.isNotBlank() }?.let { v -> "（$v）" } ?: ""}" },
            score?.let { "置信度 %.0f%%".format(it * 100) }
        ).joinToString(" · ").ifBlank { "照片会随这条问题一起发送" }
        binding.tvPendingHint.text = "$hint；可修改下方问题后发送"
        if (binding.etInput.text.isNullOrBlank()) binding.etInput.setText(DEFAULT_PHOTO_QUESTION)
    }

    private fun clearPending() {
        pendingImage = null
        pendingRecognition = null
        binding.rowPending.visibility = View.GONE
        binding.ivPending.setImageDrawable(null)
        binding.tvPendingHint.text = "照片会随这条问题一起发送"
    }

    private fun toggleVoice() {
        if (recording) {
            stopRecording()
            return
        }
        val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) startRecording() else recordPermission.launch(Manifest.permission.RECORD_AUDIO)
    }

    private fun startRecording() {
        if (streaming) {
            UiKit.toast(this, "等这条回答结束再录音")
            return
        }
        tts.stop()
        runCatching { recorder.start() }.onSuccess {
            recording = true
            binding.btnVoice.text = "停止"
            binding.rowThinking.visibility = View.VISIBLE
            binding.tvThinking.text = "正在听…再点一下“停止”结束"
            UiKit.toast(this, "开始录音，再点一下结束")
        }.onFailure {
            UiKit.toast(this, "录音启动失败：${it.message}")
        }
    }

    private fun stopRecording() {
        val file = recorder.stop()
        recording = false
        binding.btnVoice.text = "语音"
        binding.rowThinking.visibility = View.GONE
        if (file == null) {
            UiKit.toast(this, "没有录到声音")
            return
        }
        scope.launch {
            val dialog = UiKit.loading(this@ChatActivity, "识别中…")
            dialog.show()
            try {
                val result = commonRepo.recognizeVoice(file)
                val text = (result.transcript ?: result.text).orEmpty().trim()
                if (text.isEmpty()) {
                    UiKit.toast(this@ChatActivity, "没听清，再点一次说一遍")
                } else {
                    binding.etInput.setText(text)
                    binding.etInput.setSelection(text.length)
                    send()
                }
            } catch (e: Exception) {
                UiKit.handleError(this@ChatActivity, e)
            } finally {
                dialog.dismiss()
            }
        }
    }
}
