package com.example.nhoms8.data.bank

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.math.BigDecimal
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.round

data class MockBankAccount(
    val accountNumber: String,
    val ownerName: String,
    val phoneNumber: String = "",
    val idCardNumber: String = "",
    val tokenBalance: Double = 0.0,
    val vndBalance: Long = 0L,
    val isActive: Boolean = true
)

data class MockBankTransaction(
    val transactionId: String,
    val type: String,
    val orderId: String = "",
    val fromAccount: String = "",
    val toAccount: String = "",
    val amountTokens: Double = 0.0,
    val vndAmount: Long = 0L,
    val createdAt: String = ""
)

data class MockBankOrderStatus(
    val paid: Boolean,
    val orderId: String,
    val transaction: MockBankTransaction? = null
)

data class DisburseRecipientInput(
    val toAccount: String,
    val recipientName: String,
    val amountVnd: Long
)

data class DisburseTransferItem(
    val transactionId: String,
    val toAccount: String,
    val recipientName: String,
    val amountTokens: Double,
    val vndAmount: Long
)

data class MockBankDisbursementResult(
    val batchId: String,
    val fromAccount: String,
    val totalDisbursedTokens: Double,
    val totalDisbursedVnd: Long,
    val remainingBalanceTokens: Double,
    val transferCount: Int,
    val transfers: List<DisburseTransferItem> = emptyList()
)

/**
 * Repository kết nối trực tiếp MockBank Server qua đường hầm Ngrok HTTPS.
 *
 * Sử dụng thuần [HttpURLConnection] trên [Dispatchers.IO] và bộ phân tích JSON thuần Kotlin
 * để đảm bảo hoạt động ổn định cả trên Android runtime lẫn JVM Unit Test.
 */
class MockBankRepository(
    defaultBaseUrl: String = defaultBuildConfigBaseUrl()
) {

    @Volatile
    private var baseUrl: String = normalizeBaseUrl(
        defaultBaseUrl.ifBlank { FALLBACK_NGROK_BASE_URL }
    )

    fun init(context: Context) {
        runCatching {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val saved = prefs.getString(KEY_BASE_URL, null)?.trim().orEmpty()
            if (saved.isNotBlank()) {
                baseUrl = normalizeBaseUrl(saved)
            }
        }
    }

    fun getBaseUrl(): String = baseUrl

    fun setBaseUrl(newUrl: String) {
        val cleaned = newUrl.trim()
        baseUrl = if (cleaned.isBlank()) {
            defaultBuildConfigBaseUrl()
        } else {
            normalizeBaseUrl(cleaned)
        }
    }

    fun updateBaseUrl(context: Context, newUrl: String) {
        setBaseUrl(newUrl)
        runCatching {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putString(KEY_BASE_URL, baseUrl).apply()
        }
    }

    suspend fun checkHealth(): Result<Boolean> {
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

    suspend fun login(phoneNumber: String, pin: String): Result<MockBankAccount> {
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

    suspend fun getAccount(accountNumber: String): Result<MockBankAccount> {
        val cleanAccount = accountNumber.trim()
        if (cleanAccount.isBlank()) {
            return Result.failure(IllegalArgumentException("Số tài khoản không được để trống"))
        }
        val encoded = URLEncoder.encode(cleanAccount, "UTF-8").replace("+", "%20")
        return executeRequest(
            method = "GET",
            path = "api/bank/accounts/$encoded"
        ).mapCatching { body ->
            parseAccountResponse(body)
                ?: throw IllegalStateException(parseErrorMessage(body, "Không tìm thấy tài khoản $cleanAccount"))
        }
    }

    suspend fun faucet(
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

    suspend fun checkOrderStatus(orderId: String): Result<MockBankOrderStatus> {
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

    suspend fun disburse(
        batchId: String,
        fromAccount: String = DEFAULT_FUND_ACCOUNT,
        pin: String = DEFAULT_FUND_PIN,
        note: String = "",
        recipients: List<DisburseRecipientInput>
    ): Result<MockBankDisbursementResult> {
        val cleanBatchId = batchId.trim()
        val cleanFrom = fromAccount.trim()
        val cleanPin = pin.trim()
        if (cleanBatchId.isBlank()) {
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

        val recipientsJson = recipients.joinToString(prefix = "[", postfix = "]", separator = ",") { item ->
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

    private suspend fun executeRequest(
        method: String,
        path: String,
        jsonBody: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val targetUrl = normalizeBaseUrl(baseUrl) + path.trimStart('/')
            val connection = (URL(targetUrl).openConnection() as HttpURLConnection)
            try {
                connection.requestMethod = method
                connection.connectTimeout = TIMEOUT_MILLIS
                connection.readTimeout = TIMEOUT_MILLIS
                connection.useCaches = false
                connection.setRequestProperty("ngrok-skip-browser-warning", "true")
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                connection.setRequestProperty("Accept", "application/json")
                connection.setRequestProperty("User-Agent", "SpendlyApp/1.0")

                if (jsonBody != null) {
                    connection.doOutput = true
                    connection.outputStream.use { out ->
                        out.write(jsonBody.toByteArray(Charsets.UTF_8))
                        out.flush()
                    }
                }

                val statusCode = connection.responseCode
                val stream = if (statusCode in 200..299) {
                    connection.inputStream
                } else {
                    connection.errorStream ?: connection.inputStream
                }
                val responseBody = stream?.use { input ->
                    BufferedReader(InputStreamReader(input, Charsets.UTF_8)).readText()
                }.orEmpty()

                val trimmed = responseBody.trim()
                if (trimmed.startsWith("<")) {
                    throw IllegalStateException(
                        "Đường hầm Ngrok trả về HTML thay vì JSON (HTTP $statusCode). Vui lòng kiểm tra lại link Ngrok."
                    )
                }

                if (statusCode !in 200..299) {
                    throw IllegalStateException(
                        parseErrorMessage(responseBody, "MockBank trả về lỗi HTTP $statusCode")
                    )
                }

                responseBody
            } finally {
                connection.disconnect()
            }
        }
    }

    companion object {
        const val VND_PER_TOKEN = 10L
        const val DEFAULT_FUND_ACCOUNT = "ACC_STORE_MAIN"
        const val DEFAULT_FUND_PIN = "000000"

        private const val FALLBACK_NGROK_BASE_URL = "https://reflex-swipe-placidly.ngrok-free.dev/"
        private const val PREFS_NAME = "spendly_mock_bank_prefs"
        private const val KEY_BASE_URL = "mock_bank_base_url"
        private const val TIMEOUT_MILLIS = 15_000

        fun defaultBuildConfigBaseUrl(): String {
            val fromBuildConfig = try {
                val buildConfigClass = Class.forName("com.example.nhoms8.BuildConfig")
                val field = buildConfigClass.getField("MOCK_BANK_BASE_URL")
                (field.get(null) as? String)?.trim().orEmpty()
            } catch (_: Throwable) {
                ""
            }
            return normalizeBaseUrl(fromBuildConfig.ifBlank { FALLBACK_NGROK_BASE_URL })
        }

        fun normalizeBaseUrl(rawUrl: String): String {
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

        fun vndToTokens(amountVnd: Long): Double = amountVnd / 10.0

        fun tokensToVnd(tokens: Double): Long = round(tokens * 10.0).toLong()

        fun buildFundQrJson(
            orderId: String,
            amountVnd: Long,
            toAccount: String = DEFAULT_FUND_ACCOUNT,
            storeName: String = "Quỹ Chi Tiêu Nhóm 08"
        ): String {
            val amountStr = formatTokensFromVnd(amountVnd)
            return """{"orderId":${jsonString(orderId.trim())},"amount":$amountStr,"toAccount":${jsonString(toAccount.trim())},"storeName":${jsonString(storeName.trim())}}"""
        }

        fun parseAccountResponse(json: String): MockBankAccount? {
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

        fun parseTransactionsResponse(json: String): List<MockBankTransaction> {
            val root = parseJsonObjectOrNull(json) ?: return emptyList()
            if (root.booleanOrNull("success") == false) return emptyList()
            val items = root.arrayOrNull("data") ?: return emptyList()
            return items.mapNotNull { entry ->
                @Suppress("UNCHECKED_CAST")
                val obj = entry as? Map<String, Any?> ?: return@mapNotNull null
                obj.toMockBankTransaction()
            }
        }

        fun parseOrderStatusResponse(json: String): MockBankOrderStatus? {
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

        fun parseDisburseResponse(json: String): MockBankDisbursementResult? {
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

        fun parseFaucetResponse(json: String): Double? {
            val root = parseJsonObjectOrNull(json) ?: return null
            if (root.booleanOrNull("success") == false) return null
            return root.doubleOrNull("tokenBalance")
                ?: root.objectOrNull("data")?.doubleOrNull("tokenBalance")
        }

        fun parseErrorMessage(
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

        private fun Map<String, Any?>.toMockBankTransaction(): MockBankTransaction {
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

        private fun formatTokensFromVnd(amountVnd: Long): String {
            return BigDecimal.valueOf(amountVnd)
                .divide(BigDecimal.valueOf(VND_PER_TOKEN))
                .stripTrailingZeros()
                .toPlainString()
        }

        private fun formatNumber(value: Double): String {
            val bd = BigDecimal.valueOf(value).stripTrailingZeros()
            return bd.toPlainString()
        }

        private fun jsonString(value: String): String {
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
        private fun parseJsonObjectOrNull(json: String): Map<String, Any?>? {
            if (json.isBlank()) return null
            return try {
                SimpleJsonParser(json).parseValue() as? Map<String, Any?>
            } catch (_: Throwable) {
                null
            }
        }

        private fun Map<String, Any?>.stringOrEmpty(key: String): String {
            val raw = this[key] ?: return ""
            return when (raw) {
                is String -> raw
                is Number, is Boolean -> raw.toString()
                else -> ""
            }
        }

        private fun Map<String, Any?>.booleanOrNull(key: String): Boolean? {
            val raw = this[key] ?: return null
            return when (raw) {
                is Boolean -> raw
                is String -> raw.toBooleanStrictOrNull()
                else -> null
            }
        }

        private fun Map<String, Any?>.doubleOrNull(key: String): Double? {
            val raw = this[key] ?: return null
            return when (raw) {
                is Number -> raw.toDouble()
                is String -> raw.toDoubleOrNull()
                else -> null
            }
        }

        private fun Map<String, Any?>.longOrNull(key: String): Long? {
            val raw = this[key] ?: return null
            return when (raw) {
                is Long -> raw
                is Int -> raw.toLong()
                is Number -> round(raw.toDouble()).toLong()
                is String -> raw.toDoubleOrNull()?.let { round(it).toLong() }
                else -> null
            }
        }

        private fun Map<String, Any?>.intOrNull(key: String): Int? {
            return longOrNull(key)?.toInt()
        }

        @Suppress("UNCHECKED_CAST")
        private fun Map<String, Any?>.objectOrNull(key: String): Map<String, Any?>? {
            return this[key] as? Map<String, Any?>
        }

        @Suppress("UNCHECKED_CAST")
        private fun Map<String, Any?>.arrayOrNull(key: String): List<Any?>? {
            return this[key] as? List<Any?>
        }
    }

    /**
     * Bộ phân tích JSON RFC 8259 thuần Kotlin (không phụ thuộc org.json hay Gson).
     */
    private class SimpleJsonParser(private val input: String) {
        private var pos = 0

        fun parseValue(): Any? {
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

        private fun parseObject(): Map<String, Any?> {
            expect('{')
            val map = LinkedHashMap<String, Any?>()
            skipWhitespace()
            if (peek('}')) {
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

        private fun parseArray(): List<Any?> {
            expect('[')
            val list = ArrayList<Any?>()
            skipWhitespace()
            if (peek(']')) {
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

        private fun parseString(): String {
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
                    else -> sb.append(ch)
                }
            }
            error("Unterminated string")
        }

        private fun parseBoolean(): Boolean {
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

        private fun parseNull(): Any? {
            if (input.startsWith("null", pos)) {
                pos += 4
                return null
            }
            error("Invalid null at $pos")
        }

        private fun parseNumber(): Number {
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

        private fun skipWhitespace() {
            while (pos < input.length && input[pos].isWhitespace()) {
                pos++
            }
        }

        private fun peek(expected: Char): Boolean = pos < input.length && input[pos] == expected

        private fun expect(expected: Char) {
            if (pos >= input.length || input[pos] != expected) {
                error("Expected '$expected' at $pos")
            }
            pos++
        }
    }
}
