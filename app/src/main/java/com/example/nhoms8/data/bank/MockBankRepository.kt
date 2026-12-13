package com.example.nhoms8.data.bank // Khai báo package tầng data cho tích hợp MockBank

import android.content.Context // Ngữ cảnh Android để truy cập SharedPreferences lưu URL máy chủ
import kotlinx.coroutines.Dispatchers // Bộ điều phối thread; dùng Dispatchers.IO cho gọi mạng HTTP
import kotlinx.coroutines.withContext // Chuyển coroutine sang Dispatchers.IO và trả kết quả về
import java.io.BufferedReader // Đọc luồng phản hồi theo dòng/văn bản hiệu quả
import java.io.InputStreamReader // Chuyển InputStream byte sang Reader theo charset chỉ định
import java.math.BigDecimal // Tính toán chia/định dạng số thập phân chính xác, tránh sai số số thực nhị phân
import java.net.HttpURLConnection // Kết nối HTTP/HTTPS chuẩn của Java/Android
import java.net.URL // Khởi tạo đối tượng URL từ chuỗi địa chỉ endpoint
import java.net.URLEncoder // Mã hóa tham số đường dẫn/query theo chuẩn URL UTF-8
import kotlin.math.round // Làm tròn số thực khi quy đổi token sang VNĐ hoặc kiểu số nguyên

data class MockBankAccount( // Model thông tin tài khoản trên MockBank
    val accountNumber: String, // Số tài khoản
    val ownerName: String, // Tên chủ tài khoản
    val phoneNumber: String = "", // Số điện thoại liên kết
    val idCardNumber: String = "", // Số căn cước/CMND (nếu có)
    val tokenBalance: Double = 0.0, // Số dư Token
    val vndBalance: Long = 0L, // Số dư quy đổi VNĐ
    val isActive: Boolean = true // Trạng thái hoạt động của tài khoản
)

data class MockBankTransaction( // Model một giao dịch trên MockBank
    val transactionId: String, // Mã giao dịch
    val type: String, // Loại giao dịch
    val orderId: String = "", // Mã đơn hàng gắn với giao dịch (nếu có)
    val fromAccount: String = "", // Tài khoản nguồn
    val toAccount: String = "", // Tài khoản đích
    val amountTokens: Double = 0.0, // Số lượng Token giao dịch
    val vndAmount: Long = 0L, // Giá trị quy đổi VNĐ
    val createdAt: String = "" // Thời điểm tạo giao dịch
)

data class MockBankOrderStatus( // Model trạng thái thanh toán của một mã đơn hàng (orderId)
    val paid: Boolean, // Đã thanh toán hay chưa
    val orderId: String, // Mã đơn hàng
    val transaction: MockBankTransaction? = null // Chi tiết giao dịch nếu đã thanh toán
)

data class DisburseRecipientInput( // Dữ liệu đầu vào của từng người nhận khi giải ngân quỹ
    val toAccount: String, // Số tài khoản nhận tiền
    val recipientName: String, // Tên người nhận
    val amountVnd: Long // Số tiền giải ngân tính theo VNĐ
)

data class DisburseTransferItem( // Kết quả từng lệnh chuyển tiền thành công trong một đợt giải ngân
    val transactionId: String, // Mã giao dịch chuyển tiền
    val toAccount: String, // Tài khoản nhận
    val recipientName: String, // Tên người nhận
    val amountTokens: Double, // Số Token đã chuyển
    val vndAmount: Long // Số tiền VNĐ tương ứng
)

data class MockBankDisbursementResult( // Tổng hợp kết quả một đợt giải ngân theo batchId
    val batchId: String, // Mã đợt giải ngân
    val fromAccount: String, // Tài khoản quỹ nguồn
    val totalDisbursedTokens: Double, // Tổng Token đã giải ngân
    val totalDisbursedVnd: Long, // Tổng VNĐ đã giải ngân
    val remainingBalanceTokens: Double, // Số dư Token còn lại của tài khoản nguồn
    val transferCount: Int, // Số lượng lệnh chuyển thành công
    val transfers: List<DisburseTransferItem> = emptyList() // Danh sách chi tiết các lệnh chuyển
)

/**
 * Repository kết nối trực tiếp MockBank Server qua đường hầm Ngrok HTTPS.
 *
 * Sử dụng thuần [HttpURLConnection] trên [Dispatchers.IO] và bộ phân tích JSON thuần Kotlin
 * để đảm bảo hoạt động ổn định cả trên Android runtime lẫn JVM Unit Test.
 */
class MockBankRepository( // Khởi tạo repository với baseUrl mặc định (ưu tiên từ BuildConfig)
    defaultBaseUrl: String = defaultBuildConfigBaseUrl()
) {

    @Volatile // Đảm bảo đọc/ghi baseUrl an toàn giữa các luồng (ví dụ UI thread và Dispatchers.IO)
    private var baseUrl: String = normalizeBaseUrl(
        defaultBaseUrl.ifBlank { FALLBACK_NGROK_BASE_URL }
    )

    fun init(context: Context) { // Nạp URL đã lưu trong SharedPreferences nếu có
        runCatching {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val saved = prefs.getString(KEY_BASE_URL, null)?.trim().orEmpty()
            if (saved.isNotBlank()) {
                baseUrl = normalizeBaseUrl(saved)
            }
        }
    }

    fun getBaseUrl(): String = baseUrl // Lấy baseUrl hiện tại đã chuẩn hóa

    fun setBaseUrl(newUrl: String) { // Cập nhật baseUrl trong bộ nhớ (nếu rỗng thì quay về mặc định từ BuildConfig)
        val cleaned = newUrl.trim()
        baseUrl = if (cleaned.isBlank()) {
            defaultBuildConfigBaseUrl()
        } else {
            normalizeBaseUrl(cleaned)
        }
    }

    fun updateBaseUrl(context: Context, newUrl: String) { // Cập nhật baseUrl và lưu持久化 vào SharedPreferences
        setBaseUrl(newUrl)
        runCatching {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putString(KEY_BASE_URL, baseUrl).apply()
        }
    }

    suspend fun checkHealth(): Result<Boolean> { // Kiểm tra máy chủ MockBank có hoạt động không qua GET /health
        return executeRequest(method = "GET", path = "health").mapCatching { body ->
            val root = parseJsonObjectOrNull(body)
                ?: throw IllegalStateException("Phản hồi /health không hợp lệ")
            val success = root.booleanOrNull("success")
            val status = root.stringOrEmpty("status")
            if (success == false) {
                throw IllegalStateException(parseErrorMessage(body, "MockBank không sẵn sàng"))
            }
            success == true || status.equals("ok", ignoreCase = true)
        }
    }

    suspend fun login(phoneNumber: String, pin: String): Result<MockBankAccount> { // Đăng nhập tài khoản MockBank bằng SĐT và PIN
        val cleanPhone = phoneNumber.trim()
        val cleanPin = pin.trim()
        if (cleanPhone.isBlank() || cleanPin.isBlank()) {
            return Result.failure(IllegalArgumentException("Số điện thoại và mã PIN không được để trống"))
        }
        val payload = """{"phoneNumber":${jsonString(cleanPhone)},"pin":${jsonString(cleanPin)}}"""
        return executeRequest(
            method = "POST",
            path = "api/bank/auth/login",
            jsonBody = payload
        ).mapCatching { body ->
            parseAccountResponse(body)
                ?: throw IllegalStateException(parseErrorMessage(body, "Không thể đọc thông tin tài khoản MockBank"))
        }
    }

    // Truy vấn thông tin và số dư tài khoản theo accountNumber
    suspend fun getAccount(accountNumber: String): Result<MockBankAccount> {
        val cleanAccount = accountNumber.trim()
        if (cleanAccount.isBlank()) {
            return Result.failure(IllegalArgumentException("Số tài khoản không được để trống"))
        }
        // Mã hóa an toàn cho path segment (dùng %20 thay vì +)
        val encoded = URLEncoder.encode(cleanAccount, "UTF-8").replace("+", "%20")
        return executeRequest(
            method = "GET",
            path = "api/bank/accounts/$encoded"
        ).mapCatching { body ->
            parseAccountResponse(body)
                ?: throw IllegalStateException(parseErrorMessage(body, "Không tìm thấy tài khoản $cleanAccount"))
        }
    }

    suspend fun faucet( // Nạp Token thử nghiệm (faucet) vào tài khoản và trả về tokenBalance mới
        accountNumber: String,
        amountTokens: Double = 50000.0
    ): Result<Double> {
        val cleanAccount = accountNumber.trim()
        if (cleanAccount.isBlank()) {
            return Result.failure(IllegalArgumentException("Số tài khoản nhận Token không được để trống"))
        }
        if (!amountTokens.isFinite() || amountTokens <= 0.0) {
            return Result.failure(IllegalArgumentException("Số Token nạp thử phải lớn hơn 0"))
        }
        val payload = """{"accountNumber":${jsonString(cleanAccount)},"amount":${formatNumber(amountTokens)}}"""
        return executeRequest(
            method = "POST",
            path = "api/bank/faucet",
            jsonBody = payload
        ).mapCatching { body ->
            parseFaucetResponse(body)
                ?: throw IllegalStateException(parseErrorMessage(body, "Không thể nạp Token thử nghiệm"))
        }
    }

    // Lấy danh sách giao dịch (toàn bộ hoặc lọc theo accountNumber)
    suspend fun getTransactions(accountNumber: String): Result<List<MockBankTransaction>> {
        val cleanAccount = accountNumber.trim()
        val path = if (cleanAccount.isBlank()) {
            "api/bank/transactions"
        } else {
            val encoded = URLEncoder.encode(cleanAccount, "UTF-8").replace("+", "%20")
            "api/bank/transactions?accountNumber=$encoded"
        }
        return executeRequest(method = "GET", path = path).mapCatching { body ->
            val root = parseJsonObjectOrNull(body)
                ?: throw IllegalStateException("Phản hồi lịch sử giao dịch không hợp lệ")
            if (root.booleanOrNull("success") == false) {
                throw IllegalStateException(parseErrorMessage(body, "Không thể tải lịch sử giao dịch"))
            }
            parseTransactionsResponse(body)
        }
    }

    suspend fun checkOrderStatus(orderId: String): Result<MockBankOrderStatus> { // Kiểm tra xem đơn hàng orderId đã được thanh toán chưa
        val cleanOrderId = orderId.trim()
        if (cleanOrderId.isBlank()) {
            return Result.failure(IllegalArgumentException("Mã đơn hàng không được để trống"))
        }
        val encoded = URLEncoder.encode(cleanOrderId, "UTF-8").replace("+", "%20")
        return executeRequest(
            method = "GET",
            path = "api/bank/orders/$encoded"
        ).mapCatching { body ->
            parseOrderStatusResponse(body)
                ?: throw IllegalStateException(parseErrorMessage(body, "Không thể kiểm tra trạng thái đơn $cleanOrderId"))
        }
    }

    suspend fun disburse( // Thực hiện giải ngân từ tài khoản quỹ nguồn tới danh sách người nhận theo batchId
        batchId: String,
        fromAccount: String = DEFAULT_FUND_ACCOUNT,
        pin: String = DEFAULT_FUND_PIN,
        note: String = "",
        recipients: List<DisburseRecipientInput>
    ): Result<MockBankDisbursementResult> {
        val cleanBatchId = batchId.trim()
        val cleanFrom = fromAccount.trim()
        val cleanPin = pin.trim()
        if (cleanBatchId.isBlank()) { // Validate các tham số bắt buộc trước khi gửi request
            return Result.failure(IllegalArgumentException("Mã đợt giải ngân (batchId) không được để trống"))
        }
        if (cleanFrom.isBlank()) {
            return Result.failure(IllegalArgumentException("Tài khoản quỹ nguồn không được để trống"))
        }
        if (cleanPin.isBlank()) {
            return Result.failure(IllegalArgumentException("Mã PIN quỹ nguồn không được để trống"))
        }
        if (recipients.isEmpty()) {
            return Result.failure(IllegalArgumentException("Danh sách người nhận giải ngân không được để trống"))
        }
        if (recipients.any { it.toAccount.isBlank() || it.amountVnd <= 0L }) {
            return Result.failure(IllegalArgumentException("Tài khoản nhận và số tiền giải ngân của từng thành viên phải hợp lệ"))
        }

        val recipientsJson = recipients.joinToString(prefix = "[", postfix = "]", separator = ",") { item -> // Chuyển từng người nhận sang JSON object với amount tính theo Token
            val tokenAmount = formatTokensFromVnd(item.amountVnd)
            """{"toAccount":${jsonString(item.toAccount.trim())},"recipientName":${jsonString(item.recipientName.trim())},"amount":$tokenAmount}"""
        }
        val payload = """{"batchId":${jsonString(cleanBatchId)},"fromAccount":${jsonString(cleanFrom)},"pin":${jsonString(cleanPin)},"note":${jsonString(note.trim())},"recipients":$recipientsJson}"""

        return executeRequest(
            method = "POST",
            path = "api/bank/disburse",
            jsonBody = payload
        ).mapCatching { body ->
            parseDisburseResponse(body)
                ?: throw IllegalStateException(parseErrorMessage(body, "Giải ngân thất bại"))
        }
    }

    private suspend fun executeRequest( // Hàm lõi thực thi HTTP request trên Dispatchers.IO và kiểm tra lỗi/HTML/HTTP status
        method: String,
        path: String,
        jsonBody: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val targetUrl = normalizeBaseUrl(baseUrl) + path.trimStart('/') // Ghép baseUrl và path sạch không dư/thiếu dấu '/'
            val connection = (URL(targetUrl).openConnection() as HttpURLConnection)
            try {
                connection.requestMethod = method // Thiết lập phương thức GET / POST
                connection.connectTimeout = TIMEOUT_MILLIS // Timeout kết nối (15s)
                connection.readTimeout = TIMEOUT_MILLIS // Timeout đọc dữ liệu (15s)
                connection.useCaches = false // Không dùng cache cũ
                connection.setRequestProperty("ngrok-skip-browser-warning", "true") // Bỏ qua trang cảnh báo trình duyệt của Ngrok free
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8") // Khai báo body JSON UTF-8
                connection.setRequestProperty("Accept", "application/json") // Ưu tiên nhận JSON
                connection.setRequestProperty("User-Agent", "SpendlyApp/1.0") // Định danh client ứng dụng

                if (jsonBody != null) { // Nếu có body (như POST) thì bật doOutput và ghi payload UTF-8
                    connection.doOutput = true
                    connection.outputStream.use { out ->
                        out.write(jsonBody.toByteArray(Charsets.UTF_8))
                        out.flush()
                    }
                }

                val statusCode = connection.responseCode // Đọc HTTP status code
                val stream = if (statusCode in 200..299) { // Chọn inputStream khi thành công, errorStream khi lỗi
                    connection.inputStream
                } else {
                    connection.errorStream ?: connection.inputStream
                }
                val responseBody = stream?.use { input -> // Đọc toàn bộ nội dung phản hồi theo UTF-8
                    BufferedReader(InputStreamReader(input, Charsets.UTF_8)).readText()
                }.orEmpty()

                val trimmed = responseBody.trim()
                if (trimmed.startsWith("<")) { // Phát hiện trường hợp tunnel Ngrok trả về trang HTML thay vì JSON
                    throw IllegalStateException(
                        "Đường hầm Ngrok trả về HTML thay vì JSON (HTTP $statusCode). Vui lòng kiểm tra lại link Ngrok."
                    )
                }

                if (statusCode !in 200..299) { // Ném lỗi kèm thông điệp bóc tách từ JSON phản hồi nếu status code không thành công
                    throw IllegalStateException(
                        parseErrorMessage(responseBody, "MockBank trả về lỗi HTTP $statusCode")
                    )
                }

                responseBody
            } finally {
                connection.disconnect() // Giải phóng kết nối mạng sau mỗi request
            }
        }
    }

    companion object { // Hằng số quy đổi, tài khoản quỹ mặc định và các hàm parse/định dạng dữ liệu MockBank
        const val VND_PER_TOKEN = 10L // Tỷ giá quy đổi: 1 Token = 10 VNĐ
        const val DEFAULT_FUND_ACCOUNT = "ACC_STORE_MAIN" // Số tài khoản quỹ chung mặc định
        const val DEFAULT_FUND_PIN = "000000" // Mã PIN mặc định của tài khoản quỹ chung

        private const val FALLBACK_NGROK_BASE_URL = "https://reflex-swipe-placidly.ngrok-free.dev/" // URL dự phòng khi chưa cấu hình BuildConfig
        private const val PREFS_NAME = "spendly_mock_bank_prefs" // Tên file SharedPreferences lưu cấu hình bank
        private const val KEY_BASE_URL = "mock_bank_base_url" // Key lưu baseUrl trong SharedPreferences
        private const val TIMEOUT_MILLIS = 15_000 // Thời gian timeout mặc định (15.000 ms)

        fun defaultBuildConfigBaseUrl(): String { // Đọc MOCK_BANK_BASE_URL từ BuildConfig bằng reflection để an toàn cho cả JVM test
            val fromBuildConfig = try {
                val buildConfigClass = Class.forName("com.example.nhoms8.BuildConfig")
                val field = buildConfigClass.getField("MOCK_BANK_BASE_URL")
                (field.get(null) as? String)?.trim().orEmpty()
            } catch (_: Throwable) {
                ""
            }
            return normalizeBaseUrl(fromBuildConfig.ifBlank { FALLBACK_NGROK_BASE_URL })
        }

        fun normalizeBaseUrl(rawUrl: String): String { // Chuẩn hóa URL: thêm https:// nếu thiếu scheme và đảm bảo kết thúc bằng '/'
            val trimmed = rawUrl.trim()
            if (trimmed.isBlank()) return FALLBACK_NGROK_BASE_URL
            val withScheme = if (
                trimmed.startsWith("https://", ignoreCase = true) ||
                trimmed.startsWith("http://", ignoreCase = true)
            ) {
                trimmed
            } else {
                "https://$trimmed"
            }
            return if (withScheme.endsWith("/")) withScheme else "$withScheme/"
        }

        fun vndToTokens(amountVnd: Long): Double = amountVnd / 10.0 // Quy đổi VNĐ sang Token (chia 10)

        fun tokensToVnd(tokens: Double): Long = round(tokens * 10.0).toLong() // Quy đổi Token sang VNĐ (nhân 10 và làm tròn)

        fun buildFundQrJson( // Tạo chuỗi JSON nội dung mã QR nộp quỹ cho MockBank
            orderId: String,
            amountVnd: Long,
            toAccount: String = DEFAULT_FUND_ACCOUNT,
            storeName: String = "Quỹ Chi Tiêu Nhóm 08"
        ): String {
            val amountStr = formatTokensFromVnd(amountVnd)
            return """{"orderId":${jsonString(orderId.trim())},"amount":$amountStr,"toAccount":${jsonString(toAccount.trim())},"storeName":${jsonString(storeName.trim())}}"""
        }

        fun parseAccountResponse(json: String): MockBankAccount? { // Parse JSON phản hồi thông tin tài khoản (hỗ trợ cả bọc trong "data" hoặc object trực tiếp)
            val root = parseJsonObjectOrNull(json) ?: return null
            if (root.booleanOrNull("success") == false) return null
            val data = root.objectOrNull("data")
                ?: root.takeIf { it.stringOrEmpty("accountNumber").isNotBlank() }
                ?: return null
            val accountNumber = data.stringOrEmpty("accountNumber")
            if (accountNumber.isBlank()) return null
            val tokenBalance = data.doubleOrNull("tokenBalance") ?: 0.0
            val vndBalance = data.longOrNull("vndBalance") ?: tokensToVnd(tokenBalance)
            return MockBankAccount(
                accountNumber = accountNumber,
                ownerName = data.stringOrEmpty("ownerName"),
                phoneNumber = data.stringOrEmpty("phoneNumber"),
                idCardNumber = data.stringOrEmpty("idCardNumber"),
                tokenBalance = tokenBalance,
                vndBalance = vndBalance,
                isActive = data.booleanOrNull("isActive") ?: true
            )
        }

        fun parseTransactionsResponse(json: String): List<MockBankTransaction> { // Parse mảng giao dịch từ trường "data"
            val root = parseJsonObjectOrNull(json) ?: return emptyList()
            if (root.booleanOrNull("success") == false) return emptyList()
            val items = root.arrayOrNull("data") ?: return emptyList()
            return items.mapNotNull { entry ->
                @Suppress("UNCHECKED_CAST")
                val obj = entry as? Map<String, Any?> ?: return@mapNotNull null
                obj.toMockBankTransaction()
            }
        }

        fun parseOrderStatusResponse(json: String): MockBankOrderStatus? { // Parse trạng thái đơn hàng từ JSON phản hồi
            val root = parseJsonObjectOrNull(json) ?: return null
            if (root.booleanOrNull("success") == false) return null
            val paid = root.booleanOrNull("paid") ?: return null
            val orderId = root.stringOrEmpty("orderId")
            val txObj = root.objectOrNull("data") ?: root.objectOrNull("transaction")
            return MockBankOrderStatus(
                paid = paid,
                orderId = orderId,
                transaction = txObj?.toMockBankTransaction()
            )
        }

        fun parseDisburseResponse(json: String): MockBankDisbursementResult? { // Parse kết quả đợt giải ngân và danh sách transfers từ trường "data"
            val root = parseJsonObjectOrNull(json) ?: return null
            if (root.booleanOrNull("success") == false) return null
            val data = root.objectOrNull("data") ?: return null
            val batchId = data.stringOrEmpty("batchId")
            if (batchId.isBlank()) return null

            val transfers = data.arrayOrNull("transfers").orEmpty().mapNotNull { entry ->
                @Suppress("UNCHECKED_CAST")
                val obj = entry as? Map<String, Any?> ?: return@mapNotNull null
                val amountTokens = obj.doubleOrNull("amountTokens") ?: obj.doubleOrNull("amount") ?: 0.0
                val vndAmount = obj.longOrNull("vndAmount") ?: tokensToVnd(amountTokens)
                DisburseTransferItem(
                    transactionId = obj.stringOrEmpty("transactionId"),
                    toAccount = obj.stringOrEmpty("toAccount"),
                    recipientName = obj.stringOrEmpty("recipientName"),
                    amountTokens = amountTokens,
                    vndAmount = vndAmount
                )
            }

            val totalTokens = data.doubleOrNull("totalDisbursedTokens")
                ?: data.doubleOrNull("totalDisbursed")
                ?: transfers.sumOf { it.amountTokens }
            val totalVnd = data.longOrNull("totalDisbursedVnd")
                ?: tokensToVnd(totalTokens)
            val remainingTokens = data.doubleOrNull("remainingBalanceTokens")
                ?: data.doubleOrNull("remainingBalance")
                ?: 0.0
            val transferCount = data.intOrNull("transferCount") ?: transfers.size

            return MockBankDisbursementResult(
                batchId = batchId,
                fromAccount = data.stringOrEmpty("fromAccount"),
                totalDisbursedTokens = totalTokens,
                totalDisbursedVnd = totalVnd,
                remainingBalanceTokens = remainingTokens,
                transferCount = transferCount,
                transfers = transfers
            )
        }

        fun parseFaucetResponse(json: String): Double? { // Trích xuất tokenBalance sau khi nạp faucet (ở root hoặc trong data)
            val root = parseJsonObjectOrNull(json) ?: return null
            if (root.booleanOrNull("success") == false) return null
            return root.doubleOrNull("tokenBalance")
                ?: root.objectOrNull("data")?.doubleOrNull("tokenBalance")
        }

        fun parseErrorMessage( // Lấy thông điệp lỗi từ trường "message" hoặc "error", nếu không có thì trả về fallback
            json: String,
            fallback: String = "Lỗi kết nối MockBank"
        ): String {
            val root = parseJsonObjectOrNull(json) ?: return fallback
            val msg = root.stringOrEmpty("message")
            if (msg.isNotBlank()) return msg
            val err = root.stringOrEmpty("error")
            if (err.isNotBlank()) return err
            return fallback
        }

        private fun Map<String, Any?>.toMockBankTransaction(): MockBankTransaction { // Chuyển Map JSON thành MockBankTransaction
            val amountTokens = doubleOrNull("amountTokens") ?: doubleOrNull("amount") ?: 0.0
            val vndAmount = longOrNull("vndAmount") ?: tokensToVnd(amountTokens)
            return MockBankTransaction(
                transactionId = stringOrEmpty("transactionId"),
                type = stringOrEmpty("type"),
                orderId = stringOrEmpty("orderId"),
                fromAccount = stringOrEmpty("fromAccount"),
                toAccount = stringOrEmpty("toAccount"),
                amountTokens = amountTokens,
                vndAmount = vndAmount,
                createdAt = stringOrEmpty("createdAt")
            )
        }

        private fun formatTokensFromVnd(amountVnd: Long): String { // Chia amountVnd cho VND_PER_TOKEN (10) bằng BigDecimal và bỏ số 0 dư thừa sau dấu thập phân
            return BigDecimal.valueOf(amountVnd)
                .divide(BigDecimal.valueOf(VND_PER_TOKEN))
                .stripTrailingZeros()
                .toPlainString()
        }

        private fun formatNumber(value: Double): String { // Định dạng số Double sang chuỗi plain không dùng ký hiệu khoa học (1E+4)
            val bd = BigDecimal.valueOf(value).stripTrailingZeros()
            return bd.toPlainString()
        }

        private fun jsonString(value: String): String { // Escape chuỗi Kotlin thành chuỗi JSON hợp lệ có dấu ngoặc kép bao quanh
            val sb = StringBuilder(value.length + 2)
            sb.append('"')
            for (ch in value) {
                when (ch) {
                    '"' -> sb.append("\\\"")
                    '\\' -> sb.append("\\\\")
                    '\b' -> sb.append("\\b")
                    '\u000C' -> sb.append("\\f")
                    '\n' -> sb.append("\\n")
                    '\r' -> sb.append("\\r")
                    '\t' -> sb.append("\\t")
                    else -> {
                        if (ch.code < 0x20) {
                            sb.append("\\u%04x".format(ch.code))
                        } else {
                            sb.append(ch)
                        }
                    }
                }
            }
            sb.append('"')
            return sb.toString()
        }

        @Suppress("UNCHECKED_CAST")
        private fun parseJsonObjectOrNull(json: String): Map<String, Any?>? { // Parse chuỗi JSON thành Map gốc; trả null nếu rỗng hoặc lỗi cú pháp
            if (json.isBlank()) return null
            return try {
                SimpleJsonParser(json).parseValue() as? Map<String, Any?>
            } catch (_: Throwable) {
                null
            }
        }

        private fun Map<String, Any?>.stringOrEmpty(key: String): String { // Đọc giá trị theo key thành String (hoặc "" nếu null/không phải kiểu phù hợp)
            val raw = this[key] ?: return ""
            return when (raw) {
                is String -> raw
                is Number, is Boolean -> raw.toString()
                else -> ""
            }
        }

        private fun Map<String, Any?>.booleanOrNull(key: String): Boolean? { // Đọc giá trị theo key thành Boolean?
            val raw = this[key] ?: return null
            return when (raw) {
                is Boolean -> raw
                is String -> raw.toBooleanStrictOrNull()
                else -> null
            }
        }

        private fun Map<String, Any?>.doubleOrNull(key: String): Double? { // Đọc giá trị theo key thành Double?
            val raw = this[key] ?: return null
            return when (raw) {
                is Number -> raw.toDouble()
                is String -> raw.toDoubleOrNull()
                else -> null
            }
        }

        private fun Map<String, Any?>.longOrNull(key: String): Long? { // Đọc giá trị theo key thành Long? (hỗ trợ làm tròn nếu là số thực/chuỗi số)
            val raw = this[key] ?: return null
            return when (raw) {
                is Long -> raw
                is Int -> raw.toLong()
                is Number -> round(raw.toDouble()).toLong()
                is String -> raw.toDoubleOrNull()?.let { round(it).toLong() }
                else -> null
            }
        }

        private fun Map<String, Any?>.intOrNull(key: String): Int? { // Đọc giá trị theo key thành Int? thông qua longOrNull
            return longOrNull(key)?.toInt()
        }

        @Suppress("UNCHECKED_CAST")
        private fun Map<String, Any?>.objectOrNull(key: String): Map<String, Any?>? { // Lấy JSON object con theo key
            return this[key] as? Map<String, Any?>
        }

        @Suppress("UNCHECKED_CAST")
        private fun Map<String, Any?>.arrayOrNull(key: String): List<Any?>? { // Lấy JSON array con theo key
            return this[key] as? List<Any?>
        }
    }

    /**
     * Bộ phân tích JSON RFC 8259 thuần Kotlin (không phụ thuộc org.json hay Gson).
     */
    private class SimpleJsonParser(private val input: String) { // Parser JSON đệ quy hỗ trợ object, array, string, boolean, null, number
        private var pos = 0 // Vị trí ký tự đang đọc trong chuỗi input

        fun parseValue(): Any? { // Phân tích giá trị JSON kế tiếp
            skipWhitespace()
            if (pos >= input.length) error("Unexpected end of JSON")
            return when (val ch = input[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't', 'f' -> parseBoolean()
                'n' -> parseNull()
                '-', in '0'..'9' -> parseNumber()
                else -> error("Unexpected character '$ch' at $pos")
            }
        }

        private fun parseObject(): Map<String, Any?> { // Phân tích JSON object {...}
            expect('{')
            val map = LinkedHashMap<String, Any?>()
            skipWhitespace()
            if (peek('}')) { // Trường hợp object rỗng {}
                pos++
                return map
            }
            while (true) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                expect(':')
                val value = parseValue()
                map[key] = value
                skipWhitespace()
                if (peek(',')) {
                    pos++
                } else if (peek('}')) {
                    pos++
                    break
                } else {
                    error("Expected ',' or '}' at $pos")
                }
            }
            return map
        }

        private fun parseArray(): List<Any?> { // Phân tích JSON array [...]
            expect('[')
            val list = ArrayList<Any?>()
            skipWhitespace()
            if (peek(']')) { // Trường hợp mảng rỗng []
                pos++
                return list
            }
            while (true) {
                list.add(parseValue())
                skipWhitespace()
                if (peek(',')) {
                    pos++
                } else if (peek(']')) {
                    pos++
                    break
                } else {
                    error("Expected ',' or ']' at $pos")
                }
            }
            return list
        }

        private fun parseString(): String { // Phân tích chuỗi JSON và xử lý escape sequence / \uXXXX
            expect('"')
            val sb = StringBuilder()
            while (pos < input.length) {
                val ch = input[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= input.length) error("Unterminated escape at $pos")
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
                                if (pos + 4 > input.length) error("Invalid unicode escape at $pos")
                                val hex = input.substring(pos, pos + 4)
                                sb.append(hex.toInt(16).toChar())
                                pos += 4
                            }
                            else -> error("Invalid escape '\\$esc' at $pos")
                        }
                    }
                    else -> sb.append(c)
                }
            }
            error("Unterminated string")
        }

        private fun parseBoolean(): Boolean { // Phân tích giá trị boolean true/false
            return if (input.startsWith("true", pos)) {
                pos += 4
                true
            } else if (input.startsWith("false", pos)) {
                pos += 5
                false
            } else {
                error("Invalid boolean at $pos")
            }
        }

        private fun parseNull(): Any? { // Phân tích giá trị null
            if (input.startsWith("null", pos)) {
                pos += 4
                return null
            }
            error("Invalid null at $pos")
        }

        private fun parseNumber(): Number { // Phân tích số nguyên (Long) hoặc số thực/số mũ (Double)
            val start = pos
            if (peek('-')) pos++
            var isFloat = false
            while (pos < input.length && input[pos] in '0'..'9') pos++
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
            val token = input.substring(start, pos)
            return if (isFloat) {
                token.toDouble()
            } else {
                token.toLongOrNull() ?: token.toDouble()
            }
        }

        private fun skipWhitespace() { // Bỏ qua ký tự trắng (space, tab, newline, CR)
            while (pos < input.length && input[pos].isWhitespace()) {
                pos++
            }
        }

        private fun peek(expected: Char): Boolean = pos < input.length && input[pos] == expected // Kiểm tra ký tự hiện tại có khớp expected không

        private fun expect(expected: Char) { // Yêu cầu ký tự hiện tại khớp expected, nếu sai thì báo lỗi kèm vị trí pos
            if (pos >= input.length || input[pos] != expected) {
                error("Expected '$expected' at $pos")
            }
            pos++
        }
    }
}