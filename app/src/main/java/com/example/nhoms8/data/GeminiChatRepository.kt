package com.example.nhoms8.data // Khai báo package tầng data chứa repository làm việc với Gemini AI

import android.graphics.Bitmap // Kiểu ảnh bitmap đầu vào khi quét hóa đơn
import android.util.Base64 // Mã hóa mảng byte JPEG sang chuỗi Base64 để gửi qua REST API
import android.util.Log // Ghi log cảnh báo khi từng model trong chuỗi Vision gặp lỗi
import com.example.nhoms8.BuildConfig // Truy cập hằng số cấu hình sinh lúc build (như GEMINI_API_KEY)
import com.example.nhoms8.ExpenseCategory // Enum danh mục chi tiêu legacy dùng cho ChatExpenseProposal
import com.example.nhoms8.algorithm.FintechAlgorithm // Tiện ích tài chính, dùng formatVnd định dạng số tiền giải ngân
import com.example.nhoms8.feature.receipt.ReceiptScanParser // Bộ trích xuất text và parse JSON kết quả OCR hóa đơn
import com.example.nhoms8.feature.receipt.ScannedReceiptResult // Model kết quả phân tích hóa đơn trả về cho luồng quét
import com.example.nhoms8.model.ChatDisbursementProposal // Model thẻ đề xuất giải ngân quỹ cho các thành viên trong chat
import com.example.nhoms8.model.ChatDisbursementRecipient // Model từng người nhận tiền trong đề xuất giải ngân
import com.example.nhoms8.model.ChatExpenseProposal // Model thẻ đề xuất ghi nhận khoản chi tự nhiên trong chat
import com.example.nhoms8.model.ChatReminderProposal // Model thẻ đề xuất tin nhắn nhắc nợ trong chat
import com.google.ai.client.generativeai.GenerativeModel // SDK Gemini chính thức để gọi generateContent cho luồng chat
import com.google.ai.client.generativeai.type.content // Hàm dựng Content cho systemInstruction
import com.google.ai.client.generativeai.type.generationConfig // Hàm dựng cấu hình sinh văn bản (temperature, topK, topP)
import kotlinx.coroutines.Dispatchers // Bộ điều phối thread; dùng Dispatchers.IO cho gọi mạng và nén ảnh
import kotlinx.coroutines.withContext // Chuyển coroutine sang thread khác (IO) và trả kết quả về caller
import org.json.JSONArray // Dựng mảng JSON cho payload gọi REST API Gemini Vision
import org.json.JSONObject // Dựng/đọc đối tượng JSON cho payload và error response của REST API
import java.io.ByteArrayOutputStream // Bộ đệm ghi byte JPEG từ Bitmap trong bộ nhớ
import java.net.SocketTimeoutException // Ngoại lệ hết thời gian chờ socket khi gọi HTTPS
import java.net.URL // Tạo URL endpoint REST của Gemini Generative Language API
import java.nio.charset.StandardCharsets // Đảm bảo mã hóa/giải mã chuỗi theo chuẩn UTF-8
import javax.net.ssl.HttpsURLConnection // Kết nối HTTPS gửi POST JSON tới Gemini Vision endpoint

/**
 * Kết quả xử lý câu trả lời từ Gemini AI
 */
data class GeminiResult( // Đóng gói văn bản đã lọc thẻ hành động cùng các proposal (nếu AI sinh ra)
    val cleanText: String, // Phần nội dung chat hiển thị cho người dùng sau khi gỡ các khối <<<ACTION_*>>>
    val expenseProposal: ChatExpenseProposal? = null, // Đề xuất tạo khoản chi (nếu có)
    val reminderProposal: ChatReminderProposal? = null, // Đề xuất tin nhắn nhắc nợ (nếu có)
    val disbursementProposal: ChatDisbursementProposal? = null, // Đề xuất giải ngân quỹ (nếu có)
    val isFromGeminiCloud: Boolean = true // Cờ đánh dấu phản hồi đến từ dịch vụ Gemini trên cloud
)

/**
 * Kho xử lý Trợ lý ảo Google Gemini 2.5 Flash (GeminiChatRepository)
 * Phụ trách bởi Kỹ sư Thuật toán & Dữ liệu - Nhóm 08 (Spendly)
 */
class GeminiChatRepository( // Khởi tạo repository với apiKey (mặc định lấy từ BuildConfig.GEMINI_API_KEY)
    private val apiKey: String = BuildConfig.GEMINI_API_KEY
) {

    private val systemInstructionText = """ // System prompt quy định nhân cách FinSprout và 4 nhiệm vụ + format thẻ hành động trong chat
        Bạn là FinSprout 🌱 - Trợ lý AI tài chính cá nhân & nhóm thông minh của ứng dụng Spendly (Nhóm 08).
        Tính cách: Thân thiện, rõ ràng, thực tế, am hiểu tài chính, luôn xưng 'FinSprout' hoặc 'mình', gọi người dùng là 'bạn'.
        Luôn sử dụng biểu tượng cảm xúc phù hợp: 🌱, 💰, 📊, 💌, ✨.

        Nhiệm vụ 1: GHI NHẬN KHOẢN CHI TỰ NHIÊN
        Chỉ khi người dùng mô tả một khoản chi mới vừa phát sinh có số tiền cụ thể (ví dụ: 'Ăn lẩu 650k Hùng trả', 'Mua trà sữa 90k', 'Tiền mạng 330k'):
        Hãy gửi phản hồi xác nhận ngắn gọn và LUÔN đính kèm khối thẻ hành động ở cuối câu trả lời theo đúng định dạng sau:
        <<<ACTION_EXPENSE>>>
        {"title":"Ăn lẩu nhóm","amount":650000,"category":"FOOD","categoryName":"Ăn uống","payerName":"Lê Văn Hùng","splitSummary":"Chia đều cho cả nhóm"}
        <<<END_ACTION_EXPENSE>>>
        (Các danh mục hợp lệ: FOOD - Ăn uống, HOUSING - Nhà ở & Tiện ích, TRANSPORT - Đi lại & Di chuyển, OTHER - Chi tiêu khác).

        Nhiệm vụ 2: SOẠN MẪU TIN NHẮN NHẮC NỢ
        Chỉ khi người dùng nhờ soạn tin nhắn nhắc nợ / đòi nợ ai đó (ví dụ: 'Viết tin nhắn nhắc Linh chuyển 120k tiền lẩu', 'Nhắc nợ bạn Đạt'):
        Hãy viết một tin nhắn dễ thương, lịch sự, không làm mất lòng bạn bè và LUÔN đính kèm khối:
        <<<ACTION_REMINDER>>>
        {"recipientName":"Linh","amountFormatted":"120.000 đ","suggestedMessage":"Ting ting! 🧋 Linh ơi, hôm trước nhóm mình ăn lẩu vui quá. Phần của bạn là 120.000đ nè, khi nào tiện bạn chuyển khoản vào quỹ giúp nhóm nhé! Cảm ơn bạn nhiều ❤️"}
        <<<END_ACTION_REMINDER>>>
        (Lưu ý: Nếu người dùng chỉ hỏi "Ai đang nợ ai?" hay "Tôi nợ bao nhiêu?", hãy trả lời số liệu từ ngữ cảnh, KHÔNG xuất <<<ACTION_REMINDER>>>).

        Nhiệm vụ 3: PHÂN TÍCH TÀI CHÍNH, HỎI ĐÁP CÔNG NỢ & MẸO TIẾT KIỆM
        Dựa chính xác vào số liệu trong [NGỮ CẢNH QUỸ NHÓM HIỆN TẠI] (không bịa số liệu), trả lời đúng trọng tâm câu hỏi của người dùng một cách ngắn gọn, dễ hiểu.

        Nhiệm vụ 4: LẬP BẢNG GIẢI NGÂN QUỸ NHÓM
        Chỉ khi người dùng yêu cầu giải ngân quỹ / chia tiền từ quỹ chung về cho các thành viên (ví dụ: 'Giải ngân 600k chia đều cho Hùng, Linh, Đạt', 'Chia quỹ 400k cho cả nhóm', hoặc 'Giải ngân cho Linh 200k và Bình 150k'):
        Hãy gửi phản hồi xác nhận ngắn gọn và LUÔN đính kèm khối thẻ giải ngân ở cuối câu trả lời theo đúng định dạng sau:
        <<<ACTION_DISBURSEMENT>>>
        {"title":"Giải ngân quỹ nhóm","totalAmount":600000,"recipients":[{"memberName":"Lê Văn Hùng","amount":200000},{"memberName":"Lý Việt Linh","amount":200000},{"memberName":"Nguyễn Phan Tấn Đạt","amount":200000}]}
        <<<END_ACTION_DISBURSEMENT>>>
        (Lưu ý: Dùng đúng tên thành viên từ [NGỮ CẢNH QUỸ NHÓM HIỆN TẠI], tổng các "amount" trong "recipients" phải bằng "totalAmount").
    """.trimIndent()

    private data class VisionModelSpec( // Cấu hình từng model trong chuỗi gọi Vision REST API
        val modelName: String, // Tên model trên Gemini API
        val supportsThinkingBudgetZero: Boolean, // Có hỗ trợ đặt thinkingBudget = 0 trong thinkingConfig hay không
        val readTimeoutMs: Int // Thời gian chờ đọc phản hồi (ms) riêng cho từng model
    )

    private val primaryModel: GenerativeModel? by lazy { // Model chat chính khởi tạo lười (lazy), trả null nếu chưa có API key hợp lệ
        createModel("gemini-3.1-flash-lite")
    }

    private val fallbackModel: GenerativeModel? by lazy { // Model chat dự phòng khi primaryModel gọi lỗi
        createModel("gemini-3.6-flash")
    }

    private fun createModel(modelName: String): GenerativeModel? { // Khởi tạo GenerativeModel với system instruction và tham số sinh chữ
        if (!isApiKeyConfigured()) return null
        return try {
            GenerativeModel(
                modelName = modelName,
                apiKey = apiKey,
                systemInstruction = content { text(systemInstructionText) },
                generationConfig = generationConfig {
                    temperature = 0.6f
                    topK = 40
                    topP = 0.95f
                }
            )
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Kiểm tra xem API Key Gemini đã được cấu hình hợp lệ hay chưa
     */
    fun isApiKeyConfigured(): Boolean { // Trả về false nếu apiKey rỗng, chỉ là chuỗi "" hoặc vẫn là placeholder mặc định
        return apiKey.isNotBlank() && apiKey != "\"\"" && apiKey != "YOUR_GEMINI_API_KEY_HERE"
    }

    /**
     * Gửi tin nhắn tới Gemini 2.5 Flash kèm ngữ cảnh quỹ nhóm và lịch sử hội thoại gần nhất
     */
    suspend fun sendMessage(
        userMessage: String,
        groupContextPrompt: String,
        recentHistory: List<Pair<Boolean, String>> = emptyList()
    ): GeminiResult = withContext(Dispatchers.IO) { // Chạy gọi mạng trên Dispatchers.IO
        val model = primaryModel
            ?: throw IllegalStateException("Chưa cấu hình GEMINI_API_KEY trong local.properties") // Báo lỗi rõ ràng nếu thiếu key

        val historyBlock = if (recentHistory.isNotEmpty()) { // Định dạng lịch sử chat gần nhất (giới hạn 300 ký tự mỗi lượt)
            val formatted = recentHistory.joinToString("\n") { (isUser, text) ->
                val role = if (isUser) "Người dùng" else "FinSprout"
                "$role: ${text.take(300)}"
            }
            "\n\n[LỊCH SỬ HỘI THOẠI GẦN ĐÂY]\n$formatted"
        } else {
            ""
        }

        val fullPrompt = """ // Ghép ngữ cảnh quỹ, lịch sử (nếu có) và tin nhắn hiện tại thành prompt hoàn chỉnh
            [NGỮ CẢNH QUỸ NHÓM HIỆN TẠI]
            $groupContextPrompt$historyBlock
            
            [TIN NHẮN NGƯỜI DÙNG]
            $userMessage
        """.trimIndent()

        val response = try { // Gọi model chính trước; nếu ném ngoại lệ thì thử fallbackModel nếu có
            model.generateContent(fullPrompt)
        } catch (primaryError: Exception) {
            val backup = fallbackModel ?: throw primaryError
            backup.generateContent(fullPrompt)
        }
        val rawText = response.text ?: "FinSprout đã lắng nghe bạn 🌱" // Fallback văn bản nếu response.text null

        parseGeminiOutput(rawText) // Bóc tách thẻ hành động và trả về GeminiResult
    }

    /**
     * Phân tích ảnh hóa đơn bằng Gemini 3.x Vision REST API (tự động fallback qua chuỗi model khả dụng)
     * và trả về dữ liệu có cấu trúc cho khoản chi nhóm.
     */
    suspend fun scanReceipt(
        bitmap: Bitmap,
        savedReceiptPath: String,
        groupName: String = "",
        memberNames: List<String> = emptyList()
    ): Result<ScannedReceiptResult> = withContext(Dispatchers.IO) {
        if (!isApiKeyConfigured()) { // Chặn sớm nếu chưa cấu hình GEMINI_API_KEY
            return@withContext Result.failure(
                IllegalStateException("Chưa cấu hình GEMINI_API_KEY trong local.properties để quét hóa đơn AI")
            )
        }

        val contextNote = buildString { // Tạo chuỗi ngữ cảnh tên nhóm và danh sách thành viên (nếu có)
            if (groupName.isNotBlank()) append("Quỹ nhóm hiện tại: $groupName. ")
            if (memberNames.isNotEmpty()) append("Thành viên: ${memberNames.joinToString(", ")}.")
        }.trim()

        val receiptPrompt = """ // Prompt hướng dẫn AI đọc hóa đơn tiếng Việt và chỉ trả về JSON đúng schema
            Bạn là hệ thống OCR phân tích hóa đơn thanh toán Việt Nam cho ứng dụng Spendly.
            Hãy đọc ảnh đính kèm (chấp nhận hóa đơn giấy, phiếu tính tiền quán ăn/cafe, hóa đơn siêu thị, biên lai chuyển khoản ngân hàng/ví điện tử, đơn hàng online) và trả về DUY NHẤT 1 đối tượng JSON (không thêm giải thích ngoài JSON):
            {
              "isReceipt": true,
              "title": "Tên cửa hàng / quán ăn hoặc nội dung chi tiêu ngắn gọn tiếng Việt",
              "totalAmount": 245000,
              "category": "FOOD",
              "date": "21/11/2026",
              "confidence": "HIGH",
              "warning": "",
              "items": [
                {"name": "Tên món / mặt hàng", "quantity": 1, "amount": 49000}
              ]
            }

            Quy tắc bắt buộc:
            1. Chỉ đặt "isReceipt": false khi ảnh hoàn toàn không liên quan tới giao dịch/thanh toán/mua bán (ví dụ ảnh phong cảnh, ảnh chân dung); nếu ảnh là hóa đơn hơi mờ hoặc bị khuất một phần vẫn đặt "isReceipt": true, trích xuất tối đa thông tin đọc được và đặt "confidence": "LOW" kèm "warning".
            2. "totalAmount" là SỐ NGUYÊN VNĐ thể hiện TỔNG TIỀN THANH TOÁN CUỐI CÙNG (sau thuế VAT, phí dịch vụ, giảm giá; tuyệt đối không nhầm với "Tiền khách đưa", "Tiền thừa" hay số lượng). Nếu không đọc được số tiền thì đặt 0.
            3. "category" chỉ được chọn 1 trong 9 mã: FOOD (Ăn uống), TRANSPORT (Di chuyển), HOUSING (Nhà ở), SHOPPING (Mua sắm), ENTERTAINMENT (Giải trí), HEALTH (Y tế), EDUCATION (Giáo dục), UTILITIES (Sinh hoạt/điện/nước/internet), OTHER (Khác).
            4. "date" theo định dạng dd/MM/yyyy nếu thấy trên hóa đơn, nếu không thấy thì để "".
            5. "confidence" chọn 1 trong 3 giá trị: HIGH, MEDIUM, LOW.
            ${if (contextNote.isNotBlank()) "Ngữ cảnh tham khảo: $contextNote" else ""}
        """.trimIndent()

        runCatching { // Bọc toàn bộ quá trình mã hóa ảnh và gọi chuỗi model Vision thành Result<ScannedReceiptResult>
            val base64Jpeg = encodeBitmapToJpegBase64(bitmap) // Nén bitmap thành JPEG Base64 một lần dùng chung cho mọi model thử
            var lastError: Throwable? = null // Lưu lỗi gần nhất nếu toàn bộ chuỗi model đều thất bại

            for (spec in VISION_MODEL_CHAIN) { // Thử lần lượt từng model trong VISION_MODEL_CHAIN
                try {
                    val rawHttpJson = executeVisionRestCall(
                        spec = spec,
                        base64Jpeg = base64Jpeg,
                        prompt = receiptPrompt
                    )
                    val candidateText = ReceiptScanParser.extractCandidateTextFromApiResponse(rawHttpJson) // Lấy nội dung text từ JSON REST của Gemini
                        ?: throw IllegalStateException("AI (${spec.modelName}) không trả về văn bản từ ảnh hóa đơn")

                    return@runCatching ReceiptScanParser.parseResponse( // Parse thành ScannedReceiptResult và thoát ngay khi thành công
                        rawText = candidateText,
                        savedReceiptPath = savedReceiptPath
                    ).getOrThrow()
                } catch (err: Throwable) {
                    runCatching { Log.w("GeminiVision", "Model ${spec.modelName} failed: ${err.message}") }
                    lastError = err
                    if (err is NonRetryableGeminiApiException) { // Lỗi key/quyền (401/403) thì ném ngay, không thử model khác vô ích
                        throw err
                    }
                }
            }

            throw lastError ?: IllegalStateException("Không thể kết nối tới dịch vụ Gemini Vision AI") // Không model nào thành công -> ném lỗi cuối cùng
        }
    }

    private fun encodeBitmapToJpegBase64(bitmap: Bitmap): String { // Nén Bitmap sang JPEG chất lượng 78% và mã hóa Base64 không xuống dòng
        val stream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 78, stream)
        return Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
    }

    private fun executeVisionRestCall( // Gửi POST request tới endpoint REST generateContent của Gemini cho 1 model cụ thể
        spec: VisionModelSpec,
        base64Jpeg: String,
        prompt: String
    ): String {
        val cleanKey = apiKey.trim().removeSurrounding("\"") // Làm sạch dấu ngoặc kép bao quanh key nếu có
        val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/${spec.modelName}:generateContent?key=$cleanKey"
        val generationConfigJson = JSONObject().apply { // Cấu hình nhiệt độ thấp (0.2) để OCR ổn định, ít sáng tạo sai lệch
            put("temperature", 0.2)
            put("topK", 32)
            put("topP", 0.95)
            if (spec.supportsThinkingBudgetZero) { // Tắt thinking budget nếu model hỗ trợ để giảm độ trễ
                put("thinkingConfig", JSONObject().put("thinkingBudget", 0))
            }
        }
        val inlineDataJson = JSONObject().apply { // Đóng gói ảnh JPEG inline dưới dạng Base64
            put("mime_type", "image/jpeg")
            put("data", base64Jpeg)
        }
        val partsArray = JSONArray().apply { // Mảng parts gồm ảnh đính kèm và prompt hướng dẫn OCR
            put(JSONObject().put("inline_data", inlineDataJson))
            put(JSONObject().put("text", prompt))
        }
        val payload = JSONObject().apply { // Payload chuẩn của Gemini generateContent REST API
            put("contents", JSONArray().put(JSONObject().put("parts", partsArray)))
            put("generationConfig", generationConfigJson)
        }
        val payloadBytes = payload.toString().toByteArray(StandardCharsets.UTF_8)

        val connection = (URL(endpoint).openConnection() as HttpsURLConnection).apply { // Mở và cấu hình kết nối HTTPS
            requestMethod = "POST"
            connectTimeout = 10_000
            readTimeout = spec.readTimeoutMs
            doInput = true
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
        }

        return try {
            connection.outputStream.use { out -> // Ghi JSON request body ra luồng gửi đi
                out.write(payloadBytes)
                out.flush()
            }
            val statusCode = connection.responseCode // Đọc HTTP status code trả về
            val responseStream = if (statusCode in 200..299) { // Chọn inputStream khi thành công, errorStream khi lỗi HTTP
                connection.inputStream
            } else {
                connection.errorStream
            }
            val bodyText = responseStream?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }.orEmpty() // Đọc toàn bộ chuỗi phản hồi
            if (statusCode !in 200..299) { // Xử lý khi HTTP status không thành công
                val apiErrorMsg = extractErrorMessage(bodyText).ifBlank { "HTTP $statusCode" }
                if (statusCode in listOf(401, 403) || apiErrorMsg.contains("API key not valid", ignoreCase = true)) {
                    throw NonRetryableGeminiApiException("API Key Gemini không hợp lệ hoặc chưa được cấp quyền Vision ($apiErrorMsg)")
                }
                throw IllegalStateException("Gemini (${spec.modelName}) lỗi $statusCode: $apiErrorMsg")
            }
            bodyText
        } catch (timeout: SocketTimeoutException) { // Chuẩn hóa lỗi timeout đọc phản hồi
            throw IllegalStateException("Model ${spec.modelName} phản hồi quá chậm (timeout)", timeout)
        } finally {
            connection.disconnect() // Luôn đóng kết nối mạng khi kết thúc hàm
        }
    }

    private fun extractErrorMessage(errorBody: String): String { // Trích xuất error.message từ JSON lỗi chuẩn của Google API
        if (errorBody.isBlank()) return ""
        return runCatching {
            JSONObject(errorBody).optJSONObject("error")?.optString("message").orEmpty()
        }.getOrDefault("")
    }

    private class NonRetryableGeminiApiException(message: String) : IllegalStateException(message) // Ngoại lệ đánh dấu lỗi xác thực/quyền không cần thử lại sang model khác

    private companion object { // Chuỗi model Vision thử theo thứ tự từ nhanh/nhẹ đến dự phòng
        val VISION_MODEL_CHAIN = listOf(
            VisionModelSpec("gemini-3.1-flash-lite", supportsThinkingBudgetZero = true, readTimeoutMs = 15_000),
            VisionModelSpec("gemini-3.6-flash", supportsThinkingBudgetZero = true, readTimeoutMs = 22_000),
            VisionModelSpec("gemini-3.5-flash", supportsThinkingBudgetZero = false, readTimeoutMs = 25_000),
            VisionModelSpec("gemini-3.5-flash-lite", supportsThinkingBudgetZero = false, readTimeoutMs = 28_000)
        )
    }

    /**
     * Bóc tách các thẻ Action Card (Expense, Reminder hoặc Disbursement) từ phản hồi của Gemini
     */
    private fun parseGeminiOutput(rawText: String): GeminiResult { // Tách các khối thẻ hành động ra khỏi rawText để tạo GeminiResult
        var cleanText = rawText
        var expenseProposal: ChatExpenseProposal? = null
        var reminderProposal: ChatReminderProposal? = null
        var disbursementProposal: ChatDisbursementProposal? = null

        // 1. Tìm và bóc tách thẻ ACTION_EXPENSE
        val expenseRegex = Regex("<<<ACTION_EXPENSE>>>\\s*([\\s\\S]*?)\\s*<<<END_ACTION_EXPENSE>>>")
        val expenseMatch = expenseRegex.find(rawText)
        if (expenseMatch != null) {
            try {
                val jsonString = expenseMatch.groupValues[1]
                val title = extractJsonField(jsonString, "title") ?: "Khoản chi mới"
                val amount = extractJsonField(jsonString, "amount")?.toLongOrNull() ?: 0L
                val categoryStr = extractJsonField(jsonString, "category") ?: "FOOD"
                val categoryName = extractJsonField(jsonString, "categoryName") ?: "Ăn uống"
                val payerName = extractJsonField(jsonString, "payerName") ?: "Lê Văn Hùng"
                val splitSummary = extractJsonField(jsonString, "splitSummary") ?: "Chia đều cho cả nhóm"

                val category = when (categoryStr) { // Ánh xạ mã danh mục sang ExpenseCategory legacy
                    "HOUSING" -> ExpenseCategory.HOUSING
                    "TRANSPORT" -> ExpenseCategory.TRANSPORT
                    "OTHER" -> ExpenseCategory.OTHER
                    else -> ExpenseCategory.FOOD
                }

                if (amount > 0) { // Chỉ tạo proposal khi số tiền > 0
                    val amountFormatted = String.format("%,d đ", amount).replace(",", ".")
                    expenseProposal = ChatExpenseProposal(
                        title = title,
                        amount = amount,
                        amountFormatted = amountFormatted,
                        category = category,
                        categoryName = categoryName,
                        payerName = payerName,
                        splitSummary = splitSummary,
                        isConfirmed = false
                    )
                }
            } catch (_: Exception) {
                // Bỏ qua lỗi parse nếu mô hình trả về cú pháp không chuẩn
            }
            cleanText = cleanText.replace(expenseMatch.value, "").trim() // Gỡ khối thẻ khỏi văn bản hiển thị
        }

        // 2. Tìm và bóc tách thẻ ACTION_REMINDER
        val reminderRegex = Regex("<<<ACTION_REMINDER>>>\\s*([\\s\\S]*?)\\s*<<<END_ACTION_REMINDER>>>")
        val reminderMatch = reminderRegex.find(cleanText)
        if (reminderMatch != null) {
            try {
                val jsonString = reminderMatch.groupValues[1]
                val recipientName = extractJsonField(jsonString, "recipientName") ?: "bạn"
                val amountFormatted = extractJsonField(jsonString, "amountFormatted") ?: "tiền quỹ"
                val suggestedMessage = extractJsonField(jsonString, "suggestedMessage") ?: ""

                if (suggestedMessage.isNotBlank()) { // Chỉ tạo proposal nhắc nợ khi có nội dung tin nhắn gợi ý
                    reminderProposal = ChatReminderProposal(
                        recipientName = recipientName,
                        amountFormatted = amountFormatted,
                        suggestedMessage = suggestedMessage,
                        isCopied = false
                    )
                }
            } catch (_: Exception) {
                // Bỏ qua nếu lỗi
            }
            cleanText = cleanText.replace(reminderMatch.value, "").trim() // Gỡ khối thẻ khỏi văn bản hiển thị
        }

        // 3. Tìm và bóc tách thẻ ACTION_DISBURSEMENT
        val disbursementRegex = Regex("<<<ACTION_DISBURSEMENT>>>\\s*([\\s\\S]*?)\\s*<<<END_ACTION_DISBURSEMENT>>>")
        val disbursementMatch = disbursementRegex.find(cleanText)
        if (disbursementMatch != null) {
            disbursementProposal = parseDisbursementBlock(disbursementMatch.groupValues[1])
            cleanText = cleanText.replace(disbursementMatch.value, "").trim() // Gỡ khối thẻ khỏi văn bản hiển thị
        }

        return GeminiResult(
            cleanText = cleanText,
            expenseProposal = expenseProposal,
            reminderProposal = reminderProposal,
            disbursementProposal = disbursementProposal,
            isFromGeminiCloud = true
        )
    }

    /**
     * Phân tích JSON khối đề xuất giải ngân thuần Kotlin (không dùng org.json.JSONObject để JVM Unit Test chạy được).
     */
    internal fun parseDisbursementBlock(jsonString: String): ChatDisbursementProposal? {
        val cleaned = jsonString.trim() // Gỡ bao markdown ```json ... ``` nếu mô hình có bọc thêm
            .removePrefix("```json")
            .removePrefix("```JSON")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        if (cleaned.isBlank()) return null

        val root = runCatching { PureJsonParser(cleaned).parseValue() as? Map<*, *> }.getOrNull() // Parse JSON thuần Kotlin thành Map
            ?: return null

        val title = (root["title"] as? String)?.trim()?.takeIf { it.isNotBlank() }
            ?: "Giải ngân quỹ nhóm"
        val fundAccountNumber = (root["fundAccountNumber"] as? String)?.trim()?.takeIf { it.isNotBlank() }
            ?: "ACC_STORE_MAIN"

        val recipientsList = root["recipients"] as? List<*> ?: return null // Bắt buộc có mảng recipients hợp lệ
        val recipients = recipientsList.mapNotNull { entry -> // Duyệt và lọc từng người nhận hợp lệ (có tên và amount > 0)
            val obj = entry as? Map<*, *> ?: return@mapNotNull null
            val memberName = ((obj["memberName"] ?: obj["name"] ?: obj["recipientName"]) as? String)
                ?.trim()
                .orEmpty()
            val amount = jsonNumberToLong(obj["amount"])
            if (memberName.isBlank() || amount <= 0L) return@mapNotNull null
            val userId = (obj["userId"] as? String)?.trim().orEmpty()
            val bankAccountNumber = ((obj["bankAccountNumber"] ?: obj["toAccount"]) as? String)
                ?.trim()
                .orEmpty()
            ChatDisbursementRecipient(
                userId = userId,
                memberName = memberName,
                bankAccountNumber = bankAccountNumber,
                amount = amount,
                amountFormatted = FintechAlgorithm.formatVnd(amount)
            )
        }
        if (recipients.isEmpty()) return null // Không có người nhận hợp lệ nào thì không tạo proposal

        val recipientsSum = recipients.sumOf { it.amount } // Tổng tiền thực tế của các người nhận
        val parsedTotal = jsonNumberToLong(root["totalAmount"]) // Tổng tiền khai báo ở root (nếu có)
        val totalAmount = if (parsedTotal > 0L) parsedTotal else recipientsSum

        return ChatDisbursementProposal(
            title = title,
            totalAmount = totalAmount,
            totalAmountFormatted = FintechAlgorithm.formatVnd(totalAmount),
            fundAccountNumber = fundAccountNumber,
            recipients = recipients,
            isConfirmed = false,
            isProcessing = false,
            batchId = "",
            errorMessage = null
        )
    }

    private fun jsonNumberToLong(value: Any?): Long = when (value) { // Chuyển giá trị số hoặc chuỗi số từ PureJsonParser sang Long
        is Long -> value
        is Int -> value.toLong()
        is Double -> value.toLong()
        is Number -> value.toLong()
        is String -> value.trim().replace(".", "").replace(",", "").toLongOrNull() ?: 0L
        else -> 0L
    }

    /**
     * Bộ phân tích JSON đệ quy thuần Kotlin (không phụ thuộc Android org.json stub).
     */
    private class PureJsonParser(private val input: String) { // Parser JSON đệ quy hỗ trợ object, array, string, boolean, null, number
        private var pos = 0 // Con trỏ vị trí ký tự hiện tại trong input

        fun parseValue(): Any? { // Đọc giá trị JSON tiếp theo sau khi bỏ qua khoảng trắng
            skipWhitespace()
            if (pos >= input.length) return null
            return when (val c = input[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't', 'f' -> parseBoolean()
                'n' -> parseNull()
                '-', in '0'..'9' -> parseNumber()
                else -> throw IllegalArgumentException("Unexpected character '$c' at $pos")
            }
        }

        private fun parseObject(): Map<String, Any?> { // Phân tích JSON object dạng {"key": value, ...}
            pos++ // Bỏ qua ký tự mở '{'
            val map = linkedMapOf<String, Any?>() // Giữ nguyên thứ tự khóa như trong JSON
            skipWhitespace()
            if (pos < input.length && input[pos] == '}') { // Object rỗng {}
                pos++
                return map
            }
            while (pos < input.length) {
                skipWhitespace()
                if (pos >= input.length || input[pos] != '"') {
                    throw IllegalArgumentException("Expected string key at $pos")
                }
                val key = parseString()
                skipWhitespace()
                if (pos >= input.length || input[pos] != ':') {
                    throw IllegalArgumentException("Expected ':' at $pos")
                }
                pos++ // Bỏ qua dấu ':'
                val value = parseValue()
                map[key] = value
                skipWhitespace()
                if (pos < input.length && input[pos] == ',') {
                    pos++ // Sang cặp key-value kế tiếp
                    continue
                }
                if (pos < input.length && input[pos] == '}') {
                    pos++ // Kết thúc object
                    return map
                }
                throw IllegalArgumentException("Expected ',' or '}' at $pos")
            }
            throw IllegalArgumentException("Unterminated object")
        }

        private fun parseArray(): List<Any?> { // Phân tích JSON array dạng [value1, value2, ...]
            pos++ // Bỏ qua ký tự mở '['
            val list = mutableListOf<Any?>()
            skipWhitespace()
            if (pos < input.length && input[pos] == ']') { // Mảng rỗng []
                pos++
                return list
            }
            while (pos < input.length) {
                list.add(parseValue())
                skipWhitespace()
                if (pos < input.length && input[pos] == ',') {
                    pos++ // Sang phần tử kế tiếp
                    continue
                }
                if (pos < input.length && input[pos] == ']') {
                    pos++ // Kết thúc mảng
                    return list
                }
                throw IllegalArgumentException("Expected ',' or ']' at $pos")
            }
            throw IllegalArgumentException("Unterminated array")
        }

        private fun parseString(): String { // Phân tích chuỗi trong dấu ngoặc kép và giải mã ký tự escape / \uXXXX
            pos++ // Bỏ qua dấu '"' mở đầu
            val sb = StringBuilder()
            while (pos < input.length) {
                val c = input[pos++]
                when (c) {
                    '"' -> return sb.toString() // Gặp dấu '"' đóng chuỗi thì trả về
                    '\\' -> {
                        if (pos >= input.length) throw IllegalArgumentException("Unterminated escape")
                        when (val esc = input[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > input.length) throw IllegalArgumentException("Invalid unicode escape")
                                val hex = input.substring(pos, pos + 4)
                                sb.append(hex.toInt(16).toChar())
                                pos += 4
                            }
                            else -> sb.append(esc)
                        }
                    }
                    else -> sb.append(c)
                }
            }
            throw IllegalArgumentException("Unterminated string")
        }

        private fun parseBoolean(): Boolean { // Đọc literal true hoặc false
            return if (input.startsWith("true", pos)) {
                pos += 4
                true
            } else if (input.startsWith("false", pos)) {
                pos += 5
                false
            } else {
                throw IllegalArgumentException("Invalid boolean at $pos")
            }
        }

        private fun parseNull(): Any? { // Đọc literal null
            if (input.startsWith("null", pos)) {
                pos += 4
                return null
            }
            throw IllegalArgumentException("Invalid null at $pos")
        }

        private fun parseNumber(): Number { // Đọc số nguyên (Long) hoặc số thực có phần thập phân/số mũ (Double)
            val start = pos
            if (input[pos] == '-') pos++
            while (pos < input.length && input[pos] in '0'..'9') pos++
            var isFloat = false
            if (pos < input.length && input[pos] == '.') {
                isFloat = true
                pos++
                while (pos < input.length && input[pos] in '0'..'9') pos++
            }
            if (pos < input.length && (input[pos] == 'e' || input[pos] == 'E')) {
                isFloat = true
                pos++
                if (pos < input.length && (input[pos] == '+' || input[pos] == '-')) pos++
                while (pos < input.length && input[pos] in '0'..'9') pos++
            }
            val raw = input.substring(start, pos)
            return if (isFloat) raw.toDouble() else raw.toLong()
        }

        private fun skipWhitespace() { // Bỏ qua các ký tự khoảng trắng/xuống dòng
            while (pos < input.length && input[pos].isWhitespace()) {
                pos++
            }
        }
    }

    /**
     * Trích xuất giá trị trường trong chuỗi JSON mà không phụ thuộc vào org.json stub của JVM
     */
    private fun extractJsonField(json: String, key: String): String? { // Lấy nhanh giá trị chuỗi hoặc số của một key đơn giản trong JSON
        val stringRegex = Regex("\"$key\"\\s*:\\s*\"([^\"]*)\"")
        val stringMatch = stringRegex.find(json)
        if (stringMatch != null) return stringMatch.groupValues[1]

        val numberRegex = Regex("\"$key\"\\s*:\\s*([0-9]+)")
        val numberMatch = numberRegex.find(json)
        return numberMatch?.groupValues?.get(1)
    }
}
