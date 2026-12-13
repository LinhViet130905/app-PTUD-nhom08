package com.example.nhoms8.feature.receipt // Khai báo package thuộc module tính năng quét hóa đơn

import com.example.nhoms8.algorithm.FintechAlgorithm // Tiện ích tài chính, dùng formatVnd để định dạng tiền hiển thị trong mô tả món
import com.example.nhoms8.domain.model.SpendlyCategory // Enum các danh mục chi tiêu chuẩn của ứng dụng
import java.util.Calendar // Dùng để dựng mốc thời gian ngày/tháng/năm chính xác và kiểm tra tính hợp lệ ngày
import java.util.Locale // Quy định locale khi chuyển đổi chữ hoa/thường tránh phụ thuộc locale máy[cite: 10]

/**
 * Bộ phân tích phản hồi JSON từ Gemini Vision OCR bằng Kotlin thuần (không dùng org.json stub của JVM),
 * hỗ trợ chuẩn hóa định dạng tiền VNĐ, ngày hóa đơn, 9 danh mục Spendly và danh sách món.
 */
object ReceiptScanParser { // Singleton object chứa các hàm parse và chuẩn hóa dữ liệu hóa đơn

    fun parseResponse( // Hàm chính chuyển chuỗi JSON thô từ AI thành Result<ScannedReceiptResult>
        rawText: String, // Chuỗi văn bản/JSON phản hồi từ AI
        savedReceiptPath: String = "", // Đường dẫn file ảnh hóa đơn đã lưu cục bộ
        fallbackNowMillis: Long = System.currentTimeMillis() // Mốc thời gian dự phòng khi không đọc được ngày trên hóa đơn
    ): Result<ScannedReceiptResult> {
        val jsonObjectText = extractOuterJsonObject(rawText) // Trích xuất khối JSON object ngoài cùng từ rawText
            ?: return Result.failure(IllegalArgumentException("AI chưa trả về đúng định dạng dữ liệu hóa đơn")) // Không có JSON hợp lệ thì báo lỗi

        val isReceipt = extractBooleanField(jsonObjectText, "isReceipt") ?: true // Đọc cờ isReceipt (mặc định true nếu không khai báo)
        val warning = extractStringField(jsonObjectText, "warning") // Lấy cảnh báo từ trường "warning" hoặc dự phòng qua "reason"
            ?.takeIf { it.isNotBlank() }
            ?: extractStringField(jsonObjectText, "reason")?.takeIf { it.isNotBlank() }

        if (!isReceipt) { // Nếu AI xác định ảnh không phải là hóa đơn thanh toán
            return Result.success(
                ScannedReceiptResult(
                    isReceipt = false,
                    title = "",
                    totalAmount = 0L,
                    category = SpendlyCategory.OTHER,
                    expenseDateMillis = fallbackNowMillis,
                    items = emptyList(),
                    description = "",
                    confidence = ReceiptConfidence.LOW,
                    warningMessage = warning ?: "Ảnh này có vẻ không phải là hóa đơn thanh toán. Vui lòng chụp lại rõ hơn.",
                    savedReceiptPath = savedReceiptPath,
                    rawSummary = rawText
                )
            )
        }

        val merchant = extractStringField(jsonObjectText, "merchant").orEmpty().trim() // Lấy tên quán/cửa hàng nếu có
        val rawTitle = extractStringField(jsonObjectText, "title").orEmpty().trim() // Lấy tiêu đề gợi ý nếu có
        val resolvedTitle = when { // Xác định tên khoản chi: ưu tiên title -> merchant -> tên mặc định
            rawTitle.isNotBlank() -> rawTitle
            merchant.isNotBlank() -> merchant
            else -> "Chi tiêu từ hóa đơn"
        }

        val amountRaw = extractRawValue(jsonObjectText, "totalAmount") // Lấy giá trị tổng tiền theo thứ tự ưu tiên totalAmount -> amount -> total
            ?: extractRawValue(jsonObjectText, "amount")
            ?: extractRawValue(jsonObjectText, "total")
        val parsedAmount = parseVndAmount(amountRaw) // Chuẩn hóa chuỗi/số tiền thành Long VNĐ

        val categoryRaw = extractStringField(jsonObjectText, "category") // Lấy danh mục thô từ JSON
        val resolvedCategory = parseCategory(categoryRaw) // Ánh xạ sang SpendlyCategory

        val dateRaw = extractStringField(jsonObjectText, "date") // Lấy chuỗi ngày trên hóa đơn
        val resolvedDateMillis = parseReceiptDateMillis(dateRaw) ?: fallbackNowMillis // Đổi sang millis; không đọc được thì dùng fallbackNowMillis

        val confidence = ReceiptConfidence.fromRaw(extractStringField(jsonObjectText, "confidence")) // Đọc mức độ tin cậy AI
        val items = extractItemsArray(jsonObjectText) // Trích xuất danh sách các món/mặt hàng
        val noteRaw = extractStringField(jsonObjectText, "note").orEmpty().trim() // Lấy ghi chú bổ sung từ JSON
        val description = formatItemsDescription(items = items, note = noteRaw) // Ghép ghi chú + danh sách món thành chuỗi mô tả

        val effectiveAmount = if (parsedAmount > 0L) { // Nếu có tổng tiền hợp lệ > 0 thì dùng; nếu không thì cộng tổng tiền các món
            parsedAmount
        } else {
            items.sumOf { it.amount.coerceAtLeast(0L) }
        }

        val finalWarning = when { // Xác định thông báo cảnh báo cuối cùng cho người dùng
            warning != null -> warning
            effectiveAmount <= 0L ->
                "Chưa nhìn rõ tổng tiền trên ảnh, bạn hãy nhập hoặc chỉnh lại số tiền bên dưới nhé."
            else -> null
        }

        return Result.success( // Trả về kết quả hóa đơn hoàn chỉnh
            ScannedReceiptResult(
                isReceipt = true,
                title = resolvedTitle,
                totalAmount = effectiveAmount,
                category = resolvedCategory,
                expenseDateMillis = resolvedDateMillis,
                items = items,
                description = description,
                confidence = if (effectiveAmount <= 0L) ReceiptConfidence.LOW else confidence, // Không đọc được số tiền thì hạ độ tin cậy xuống LOW
                warningMessage = finalWarning,
                savedReceiptPath = savedReceiptPath,
                rawSummary = rawText
            )
        )
    }

    /**
     * Ghép danh sách món đọc được từ hóa đơn thành ghi chú gọn gàng cho khoản chi.
     */
    fun formatItemsDescription(
        items: List<ReceiptLineItem>,
        note: String = ""
    ): String {
        val parts = mutableListOf<String>() // Danh sách các đoạn văn bản sẽ ghép xuống dòng
        if (note.isNotBlank()) { // Thêm ghi chú nếu có
            parts.add(note.trim())
        }
        if (items.isNotEmpty()) { // Định dạng tối đa 12 món đầu để ghi chú không quá dài
            val formattedItems = items.take(12).joinToString(", ") { item ->
                val qtyPrefix = if (item.quantity > 1) "${item.quantity}x " else "" // Hiện số lượng nếu lớn hơn 1
                val priceSuffix = if (item.amount > 0L) " (${FintechAlgorithm.formatVnd(item.amount)})" else "" // Hiện giá món nếu > 0
                "$qtyPrefix${item.name}$priceSuffix"
            }
            val overflowNote = if (items.size > 12) " (+${items.size - 12} món khác)" else "" // Báo số món dư nếu vượt quá 12 món
            parts.add("Chi tiết hóa đơn: $formattedItems$overflowNote")
        }
        return parts.joinToString("\n").trim()
    }

    /**
     * Chuẩn hóa số tiền VNĐ từ số nguyên hoặc chuỗi ("245.000 đ", "1,250,000", "180k", "1.5tr").
     */
    fun parseVndAmount(raw: String?): Long {
        if (raw.isNullOrBlank()) return 0L // Rỗng hoặc null thì trả về 0L
        val cleaned = raw.trim() // Làm sạch đơn vị tiền tệ, chữ 'd' và khoảng trắng
            .removeSurrounding("\"")
            .lowercase(Locale.ROOT)
            .replace("vnđ", "")
            .replace("vnd", "")
            .replace("đ", "")
            .replace("d", "")
            .replace(" ", "")

        if (cleaned.isEmpty()) return 0L

        // Kiểm tra dạng viết tắt kèm đơn vị nghìn (k/nghin/ngan) hoặc triệu (tr/trieu/m)
        val multiplierMatch = Regex("^([0-9]+(?:[.,][0-9]+)?)(k|nghin|ngan|tr|trieu|m)$").find(cleaned)
        if (multiplierMatch != null) {
            val numStr = multiplierMatch.groupValues[1].replace(',', '.') // Đổi dấu phẩy thập phân sang dấu chấm
            val unit = multiplierMatch.groupValues[2]
            val value = numStr.toDoubleOrNull() ?: return 0L
            val multiplier = when (unit) {
                "k", "nghin", "ngan" -> 1_000.0
                else -> 1_000_000.0
            }
            return (value * multiplier).toLong().coerceAtLeast(0L)
        }

        // Xóa đuôi thập phân .0 hoặc .00 nếu có rồi lọc chỉ giữ chữ số để parse Long
        val withoutTrailingCents = cleaned.replace(Regex("\\.0{1,2}$"), "")
        val digitsOnly = withoutTrailingCents.replace(Regex("[^0-9]"), "")
        return digitsOnly.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
    }

    /**
     * Ánh xạ chuỗi danh mục từ AI về đúng 9 danh mục SpendlyCategory.
     */
    fun parseCategory(raw: String?): SpendlyCategory {
        if (raw.isNullOrBlank()) return SpendlyCategory.OTHER // Không có danh mục thì về OTHER
        val trimmed = raw.trim()
        SpendlyCategory.entries.firstOrNull { // Khớp trực tiếp theo tên enum hoặc nhãn tiếng Việt của SpendlyCategory
            it.name.equals(trimmed, ignoreCase = true) ||
                    it.label.equals(trimmed, ignoreCase = true)
        }?.let { return it }

        val lower = trimmed.lowercase(Locale.ROOT) // Đối chiếu theo từ khóa phổ biến nếu AI trả về mô tả tự do
        return when {
            lower.contains("food") || lower.contains("ăn") || lower.contains("uống") ||
                    lower.contains("cafe") || lower.contains("coffee") -> SpendlyCategory.FOOD
            lower.contains("transport") || lower.contains("di chuyển") || lower.contains("xe") ||
                    lower.contains("xăng") || lower.contains("grab") -> SpendlyCategory.TRANSPORT
            lower.contains("housing") || lower.contains("nhà") || lower.contains("thuê") -> SpendlyCategory.HOUSING
            lower.contains("shopping") || lower.contains("mua sắm") || lower.contains("siêu thị") -> SpendlyCategory.SHOPPING
            lower.contains("entertainment") || lower.contains("giải trí") || lower.contains("vé") -> SpendlyCategory.ENTERTAINMENT
            lower.contains("health") || lower.contains("y tế") || lower.contains("thuốc") -> SpendlyCategory.HEALTH
            lower.contains("education") || lower.contains("giáo dục") || lower.contains("học") -> SpendlyCategory.EDUCATION
            lower.contains("utilities") || lower.contains("sinh hoạt") || lower.contains("điện") ||
                    lower.contains("nước") || lower.contains("mạng") -> SpendlyCategory.UTILITIES
            else -> SpendlyCategory.OTHER
        }
    }

    /**
     * Phân tích ngày trên hóa đơn ("21/11/2026", "2026-11-21", "21-11-2026") về 12:00 trưa local time.
     */
    fun parseReceiptDateMillis(raw: String?): Long? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.trim().split(" ", "T").firstOrNull().orEmpty() // Lấy phần ngày trước dấu cách hoặc chữ 'T' (ISO datetime)
        if (cleaned.isBlank()) return null

        val ymdMatch = Regex("^(\\d{4})[-/.](\\d{1,2})[-/.](\\d{1,2})$").find(cleaned) // Khớp dạng Năm-Tháng-Ngày
        if (ymdMatch != null) {
            val year = ymdMatch.groupValues[1].toIntOrNull() ?: return null
            val month = ymdMatch.groupValues[2].toIntOrNull() ?: return null
            val day = ymdMatch.groupValues[3].toIntOrNull() ?: return null
            return buildLocalNoonMillis(year, month, day)
        }

        val dmyMatch = Regex("^(\\d{1,2})[-/.](\\d{1,2})[-/.](\\d{2,4})$").find(cleaned) // Khớp dạng Ngày-Tháng-Năm (2 hoặc 4 chữ số)
        if (dmyMatch != null) {
            val day = dmyMatch.groupValues[1].toIntOrNull() ?: return null
            val month = dmyMatch.groupValues[2].toIntOrNull() ?: return null
            val rawYear = dmyMatch.groupValues[3].toIntOrNull() ?: return null
            val year = if (rawYear < 100) 2000 + rawYear else rawYear // Đổi năm 2 chữ số (ví dụ 26) thành 2026
            return buildLocalNoonMillis(year, month, day)
        }

        return null
    }

    private fun buildLocalNoonMillis(year: Int, month: Int, day: Int): Long? { // Dựng timestamp 12:00:00.000 giờ địa phương và kiểm tra ngày hợp lệ
        if (year !in 2000..2100 || month !in 1..12 || day !in 1..31) return null
        val cal = Calendar.getInstance().apply {
            isLenient = false // Không tự đẩy ngày như 31/02 sang tháng sau
            set(year, month - 1, day, 12, 0, 0) // Calendar dùng tháng 0-based (0..11)
            set(Calendar.MILLISECOND, 0)
        }
        return runCatching { cal.timeInMillis }.getOrNull()
    }

    /**
     * Trích xuất nội dung văn bản từ phản hồi JSON REST của Google Gemini (`candidates[0].content.parts[*].text`)
     * bằng Kotlin thuần (không phụ thuộc `org.json` stub trên JVM test).
     */
    fun extractCandidateTextFromApiResponse(rawHttpJson: String): String? {
        if (rawHttpJson.isBlank()) return null
        val candidatesIndex = rawHttpJson.indexOf("\"candidates\"") // Tìm vị trí khóa "candidates" trong JSON phản hồi API
        if (candidatesIndex < 0) return null

        val searchScope = rawHttpJson.substring(candidatesIndex) // Cắt từ "candidates" trở đi để giới hạn phạm vi tìm kiếm
        val arrayStart = searchScope.indexOf('[') // Tìm dấu mở ngoặc vuông '[' của mảng candidates
        if (arrayStart < 0) return null
        val arrayEnd = findMatchingBrace(searchScope, arrayStart, '[', ']') // Tìm dấu ']' đóng tương ứng
        val candidatesBlock = if (arrayEnd > arrayStart) {
            searchScope.substring(arrayStart, arrayEnd + 1)
        } else {
            searchScope
        }

        // Khoanh vùng đúng candidate đầu tiên (candidates[0]) để không lấy nhầm phần tử khác nếu có
        val firstCandidateStart = candidatesBlock.indexOf('{')
        if (firstCandidateStart < 0) return null
        val firstCandidateEnd = findMatchingBrace(candidatesBlock, firstCandidateStart, '{', '}')
        val firstCandidateBlock = if (firstCandidateEnd > firstCandidateStart) {
            candidatesBlock.substring(firstCandidateStart, firstCandidateEnd + 1)
        } else {
            candidatesBlock
        }

        val textRegex = Regex("\"text\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"") // Tìm tất cả trường "text": "..." trong candidate[0]
        val collectedParts = textRegex.findAll(firstCandidateBlock)
            .mapNotNull { match ->
                match.groupValues.getOrNull(1)?.let(::unescapeJsonString)?.takeIf { it.isNotBlank() }
            }
            .toList()

        return if (collectedParts.isEmpty()) null else collectedParts.joinToString("\n") // Gộp các đoạn text (nếu có nhiều part) thành 1 chuỗi
    }

    internal fun extractOuterJsonObject(rawText: String): String? { // Lấy JSON object {...} ngoài cùng, hỗ trợ cả khối markdown ```json ... ```
        val fenced = Regex("```(?:json)?\\s*([\\s\\S]*?)```", RegexOption.IGNORE_CASE)
            .find(rawText)
            ?.groupValues
            ?.getOrNull(1)
            ?.trim()
        val candidate = if (!fenced.isNullOrBlank()) fenced else rawText // Ưu tiên nội dung bên trong code block nếu có
        val start = candidate.indexOf('{') // Tìm dấu '{' mở đầu object
        if (start < 0) return null
        val end = findMatchingBrace(candidate, start, '{', '}') // Tìm dấu '}' đóng tương ứng
        return if (end > start) candidate.substring(start, end + 1) else null
    }

    private fun findMatchingBrace(text: String, startIndex: Int, openChar: Char, closeChar: Char): Int { // Tìm chỉ số ký tự đóng ngoặc khớp với startIndex
        var depth = 0 // Độ sâu lồng ngoặc hiện tại
        var inString = false // Đang nằm bên trong chuỗi "..." hay không
        var escaped = false // Ký tự ngay trước có phải dấu '\' thoát ký tự hay không
        for (i in startIndex until text.length) {
            val c = text[i]
            if (escaped) { // Bỏ qua ký tự được escape (ví dụ \" hoặc \\)
                escaped = false
                continue
            }
            if (c == '\\' && inString) { // Gặp dấu '\' trong chuỗi thì bật cờ escaped cho ký tự kế tiếp
                escaped = true
                continue
            }
            if (c == '"') { // Gặp dấu '"' không escape thì bật/tắt trạng thái đang ở trong chuỗi
                inString = !inString
                continue
            }
            if (!inString) { // Chỉ đếm ngoặc khi đang ở ngoài chuỗi ký tự
                if (c == openChar) {
                    depth++
                } else if (c == closeChar) {
                    depth--
                    if (depth == 0) return i // Đã đóng hết ngoặc lồng nhau -> trả về vị trí kết thúc
                }
            }
        }
        return -1 // Không tìm thấy dấu đóng ngoặc khớp
    }

    private fun extractStringField(json: String, key: String): String? { // Trích xuất giá trị chuỗi của khóa `key` trong JSON và unescape
        val regex = Regex("\"$key\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"")
        val raw = regex.find(json)?.groupValues?.getOrNull(1) ?: return null
        return unescapeJsonString(raw).trim()
    }

    internal fun unescapeJsonString(raw: String): String { // Giải mã các chuỗi thoát chuẩn JSON (\n, \t, \", \\, \uXXXX...)
        val sb = StringBuilder(raw.length)
        var i = 0
        while (i < raw.length) {
            val c = raw[i]
            if (c == '\\' && i + 1 < raw.length) {
                when (val next = raw[i + 1]) {
                    '"' -> sb.append('"')
                    '\\' -> sb.append('\\')
                    '/' -> sb.append('/')
                    'b' -> sb.append('\b')
                    'f' -> sb.append('\u000C')
                    'n' -> sb.append('\n')
                    'r' -> sb.append('\r')
                    't' -> sb.append('\t')
                    'u' -> { // Giải mã ký tự Unicode 4 chữ số hex (\uXXXX)
                        if (i + 5 < raw.length) {
                            val hex = raw.substring(i + 2, i + 6)
                            val codePoint = hex.toIntOrNull(16)
                            if (codePoint != null) {
                                sb.append(codePoint.toChar())
                                i += 4 // Nhảy qua 4 ký tự hex đã đọc
                            } else {
                                sb.append("\\u")
                            }
                        } else {
                            sb.append("\\u")
                        }
                    }
                    else -> sb.append(next)
                }
                i += 2 // Đã xử lý cặp '\' và ký tự theo sau
            } else {
                sb.append(c)
                i++
            }
        }
        return sb.toString()
    }

    private fun extractBooleanField(json: String, key: String): Boolean? { // Đọc giá trị boolean (hỗ trợ cả true/false và "true"/"false")
        val regex = Regex("\"$key\"\\s*:\\s*(true|false|\"true\"|\"false\")", RegexOption.IGNORE_CASE)
        val raw = regex.find(json)?.groupValues?.getOrNull(1)
            ?.removeSurrounding("\"")
            ?.lowercase(Locale.ROOT)
            ?: return null
        return when (raw) {
            "true" -> true
            "false" -> false
            else -> null
        }
    }

    private fun extractRawValue(json: String, key: String): String? { // Lấy giá trị thô của `key` dù được viết dạng chuỗi hay số
        val strVal = extractStringField(json, key)
        if (strVal != null) return strVal
        val numRegex = Regex("\"$key\"\\s*:\\s*([0-9]+(?:\\.[0-9]+)?)")
        return numRegex.find(json)?.groupValues?.getOrNull(1)
    }

    private fun extractItemsArray(json: String): List<ReceiptLineItem> { // Trích xuất mảng "items": [ { ... }, ... ] thành List<ReceiptLineItem>
        val keyRegex = Regex("\"items\"\\s*:\\s*\\[") // Tìm vị trí bắt đầu mảng "items": [
        val match = keyRegex.find(json) ?: return emptyList()
        val arrayStart = match.range.last // Chỉ số ký tự '[' mở mảng
        val arrayEnd = findMatchingBrace(json, arrayStart, '[', ']') // Chỉ số ký tự ']' đóng mảng
        if (arrayEnd <= arrayStart) return emptyList()

        val arrayBody = json.substring(arrayStart + 1, arrayEnd) // Phần nội dung bên trong [...]
        val result = mutableListOf<ReceiptLineItem>()
        var cursor = 0
        while (cursor < arrayBody.length) { // Duyệt từng object món {...} trong mảng
            val objStart = arrayBody.indexOf('{', cursor)
            if (objStart < 0) break
            val objEnd = findMatchingBrace(arrayBody, objStart, '{', '}')
            if (objEnd <= objStart) break
            val objText = arrayBody.substring(objStart, objEnd + 1)
            val name = extractStringField(objText, "name").orEmpty().trim() // Đọc tên món; bỏ qua nếu tên rỗng
            if (name.isNotBlank()) {
                val qty = extractRawValue(objText, "quantity") // Đọc số lượng (mặc định tối thiểu 1)
                    ?.toDoubleOrNull()
                    ?.toInt()
                    ?.coerceAtLeast(1)
                    ?: 1
                val amt = parseVndAmount(extractRawValue(objText, "amount") ?: extractRawValue(objText, "price")) // Đọc thành tiền (hỗ trợ cả khóa "amount" và "price")
                result.add(ReceiptLineItem(name = name, quantity = qty, amount = amt))
            }
            cursor = objEnd + 1 // Tiếp tục tìm object kế tiếp sau '}'
        }
        return result
    }
}