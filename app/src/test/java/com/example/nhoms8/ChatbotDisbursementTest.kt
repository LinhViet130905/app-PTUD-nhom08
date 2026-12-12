package com.example.nhoms8

import com.example.nhoms8.data.GeminiChatRepository
import com.example.nhoms8.data.GeminiResult
import com.example.nhoms8.data.bank.MockBankRepository
import com.example.nhoms8.data.firestore.FirestoreSpendlyRepository
import com.example.nhoms8.domain.model.RecordStatus
import com.example.nhoms8.domain.model.SpendlyCategory
import com.example.nhoms8.domain.model.SpendlyUser
import com.example.nhoms8.domain.model.SplitMethod
import com.example.nhoms8.viewmodel.SpendTogetherViewModel
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.net.InetSocketAddress
import java.nio.charset.StandardCharsets

@OptIn(ExperimentalCoroutinesApi::class)
class ChatbotDisbursementTest {

    private val testDispatcher = StandardTestDispatcher()

    private val userHung = SpendlyUser(
        uid = "uid_hung",
        fullName = "Lê Văn Hùng",
        email = "hung@spendly.vn",
        bankAccountNumber = "ACC_CUSTOMER_01",
        bankOwnerName = "LE VAN HUNG"
    )
    private val userLinh = SpendlyUser(
        uid = "uid_linh",
        fullName = "Lý Việt Linh",
        email = "linh@spendly.vn",
        bankAccountNumber = "ACC_CUSTOMER_02",
        bankOwnerName = "LY VIET LINH"
    )
    private val userDat = SpendlyUser(
        uid = "uid_dat",
        fullName = "Nguyễn Phan Tấn Đạt",
        email = "dat@spendly.vn",
        bankAccountNumber = "ACC_CUSTOMER_03",
        bankOwnerName = "NGUYEN PHAN TAN DAT"
    )
    private val userBinhUnlinked = SpendlyUser(
        uid = "uid_binh",
        fullName = "Lê Trung Bình",
        email = "binh@spendly.vn",
        bankAccountNumber = "",
        bankOwnerName = ""
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun newInMemorySpendlyRepo(): FirestoreSpendlyRepository {
        var tick = 1_700_000_000_000L
        return FirestoreSpendlyRepository(
            firestore = null,
            clock = {
                tick += 100L
                tick
            }
        )
    }

    @Test
    fun parseDisbursementBlock_pureKotlin_parsesRecipientsAndTotal() {
        val repo = GeminiChatRepository(apiKey = "")
        val json = """
            {
              "title": "Giải ngân quỹ nhóm",
              "totalAmount": 600000,
              "recipients": [
                {"memberName": "Lê Văn Hùng", "amount": 200000},
                {"memberName": "Lý Việt Linh", "amount": 200000},
                {"memberName": "Nguyễn Phan Tấn Đạt", "amount": 200000}
              ]
            }
        """.trimIndent()

        val proposal = repo.parseDisbursementBlock(json)
        assertNotNull(proposal)
        assertEquals("Giải ngân quỹ nhóm", proposal!!.title)
        assertEquals(600_000L, proposal.totalAmount)
        assertEquals("600.000 đ", proposal.totalAmountFormatted)
        assertEquals("ACC_STORE_MAIN", proposal.fundAccountNumber)
        assertEquals(3, proposal.recipients.size)
        assertEquals("Lê Văn Hùng", proposal.recipients[0].memberName)
        assertEquals(200_000L, proposal.recipients[0].amount)
        assertEquals("200.000 đ", proposal.recipients[0].amountFormatted)
    }

    @Test
    fun parseGeminiOutput_extractsDisbursementTagAndCleansText() {
        val repo = GeminiChatRepository(apiKey = "")
        val raw = """
            Mình đã tạo bảng giải ngân quỹ cho nhóm nhé! 💸
            <<<ACTION_DISBURSEMENT>>>
            {"title":"Giải ngân đồ án","totalAmount":350000,"recipients":[{"memberName":"Lý Việt Linh","amount":200000},{"memberName":"Lê Trung Bình","amount":150000}]}
            <<<END_ACTION_DISBURSEMENT>>>
        """.trimIndent()

        val method = GeminiChatRepository::class.java.getDeclaredMethod("parseGeminiOutput", String::class.java)
        method.isAccessible = true
        val result = method.invoke(repo, raw) as GeminiResult

        assertNotNull(result.disbursementProposal)
        val parsed = result.disbursementProposal!!
        assertEquals("Giải ngân đồ án", parsed.title)
        assertEquals(350_000L, parsed.totalAmount)
        assertEquals(2, parsed.recipients.size)
        assertFalse(result.cleanText.contains("<<<ACTION_DISBURSEMENT>>>"))
        assertTrue(result.cleanText.contains("Mình đã tạo bảng giải ngân"))
    }

    @Test
    fun contextPrompt_andLocalSmartChat_handleEqualAndCustomDisbursements() = runTest {
        val spendlyRepo = newInMemorySpendlyRepo()
        val group = spendlyRepo.createGroup(
            owner = userHung,
            name = "Quỹ Nhóm 08",
            monthlyBudgetLimit = 5_000_000L
        ).getOrThrow()
        spendlyRepo.joinGroupByInviteCode(userLinh, group.inviteCode).getOrThrow()
        spendlyRepo.joinGroupByInviteCode(userDat, group.inviteCode).getOrThrow()
        spendlyRepo.joinGroupByInviteCode(userBinhUnlinked, group.inviteCode).getOrThrow()

        val viewModel = SpendTogetherViewModel(
            geminiChatRepository = GeminiChatRepository(apiKey = ""),
            spendlyRepository = spendlyRepo
        )
        viewModel.syncFirebaseUser(userHung.uid, userHung.fullName, userHung.email)
        viewModel.setActiveGroupId(group.groupId)
        advanceUntilIdle()

        val contextPrompt = viewModel.buildChatbotContextPrompt()
        assertTrue(contextPrompt.contains("ACC_STORE_MAIN"))
        assertTrue(contextPrompt.contains("[TK: ACC_CUSTOMER_01]"))
        assertTrue(contextPrompt.contains("[TK: ACC_CUSTOMER_02]"))

        // 1. Chia đều cho nhóm người được nêu tên
        viewModel.sendMessageToChatbot("Giải ngân 600k chia đều cho Hùng, Linh, Đạt")
        advanceUntilIdle()

        val equalMsg = viewModel.uiState.value.chatMessages.last()
        assertNull(equalMsg.expenseProposal)
        assertNotNull(equalMsg.disbursementProposal)
        val equalProposal = equalMsg.disbursementProposal!!
        assertEquals(600_000L, equalProposal.totalAmount)
        assertEquals(3, equalProposal.recipients.size)
        assertTrue(equalProposal.recipients.all { it.amount == 200_000L })
        assertEquals("ACC_CUSTOMER_01", equalProposal.recipients[0].bankAccountNumber)
        assertEquals("uid_hung", equalProposal.recipients[0].userId)

        // 2. Chia số tiền cụ thể từng người
        viewModel.sendMessageToChatbot("Giải ngân cho Linh 200k và Bình 150k")
        advanceUntilIdle()

        val customMsg = viewModel.uiState.value.chatMessages.last()
        assertNotNull(customMsg.disbursementProposal)
        val customProposal = customMsg.disbursementProposal!!
        assertEquals(350_000L, customProposal.totalAmount)
        assertEquals(2, customProposal.recipients.size)
        assertEquals(200_000L, customProposal.recipients[0].amount)
        assertEquals("ACC_CUSTOMER_02", customProposal.recipients[0].bankAccountNumber)
        assertEquals(150_000L, customProposal.recipients[1].amount)
        assertEquals("", customProposal.recipients[1].bankAccountNumber)

        // 3. Pending draft flow
        viewModel.setPendingDisbursementDraft(customProposal)
        assertEquals(customProposal, viewModel.pendingDisbursementDraft.value)
        viewModel.clearPendingDisbursementDraft()
        assertNull(viewModel.pendingDisbursementDraft.value)
    }

    @Test
    fun confirmChatDisbursement_blocksUnlinkedMember_andExecutesMockBankAndFirestoreWhenLinked() = runTest {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        var disburseRequestCount = 0
        server.createContext("/api/bank/disburse") { exchange ->
            disburseRequestCount++
            val body = """
                {
                  "success": true,
                  "data": {
                    "batchId": "BATCH_TEST_123",
                    "fromAccount": "ACC_STORE_MAIN",
                    "totalDisbursedTokens": 40000.0,
                    "totalDisbursedVnd": 400000,
                    "remainingBalanceTokens": 460000.0,
                    "transferCount": 2,
                    "transfers": [
                      {"transactionId": "TX_1", "toAccount": "ACC_CUSTOMER_02", "recipientName": "Lý Việt Linh", "amountTokens": 20000.0, "vndAmount": 200000},
                      {"transactionId": "TX_2", "toAccount": "ACC_CUSTOMER_03", "recipientName": "Nguyễn Phan Tấn Đạt", "amountTokens": 20000.0, "vndAmount": 200000}
                    ]
                  }
                }
            """.trimIndent().toByteArray(StandardCharsets.UTF_8)
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.start()

        try {
            val mockBankRepo = MockBankRepository("http://127.0.0.1:${server.address.port}/")
            val spendlyRepo = newInMemorySpendlyRepo()
            val group = spendlyRepo.createGroup(
                owner = userHung,
                name = "Quỹ Nhóm 08",
                monthlyBudgetLimit = 5_000_000L
            ).getOrThrow()
            spendlyRepo.joinGroupByInviteCode(userLinh, group.inviteCode).getOrThrow()
            spendlyRepo.joinGroupByInviteCode(userDat, group.inviteCode).getOrThrow()
            spendlyRepo.joinGroupByInviteCode(userBinhUnlinked, group.inviteCode).getOrThrow()

            val viewModel = SpendTogetherViewModel(
                geminiChatRepository = GeminiChatRepository(apiKey = ""),
                spendlyRepository = spendlyRepo,
                mockBankRepository = mockBankRepo
            )
            viewModel.syncFirebaseUser(userHung.uid, userHung.fullName, userHung.email)
            viewModel.setActiveGroupId(group.groupId)
            advanceUntilIdle()

            // Ca lỗi: Bình chưa liên kết MockBank -> báo lỗi trên card và không gọi server / không trừ quỹ
            viewModel.sendMessageToChatbot("Giải ngân cho Linh 200k và Bình 150k")
            advanceUntilIdle()
            val unlinkedMsg = viewModel.uiState.value.chatMessages.last { it.disbursementProposal != null }
            viewModel.confirmChatDisbursement(unlinkedMsg.id)
            advanceUntilIdle()

            val updatedUnlinked = viewModel.uiState.value.chatMessages.first { it.id == unlinkedMsg.id }.disbursementProposal!!
            assertFalse(updatedUnlinked.isConfirmed)
            assertFalse(updatedUnlinked.isProcessing)
            assertTrue(updatedUnlinked.errorMessage.orEmpty().contains("chưa liên kết tài khoản MockBank"))
            assertEquals(0, disburseRequestCount)
            assertEquals(0, spendlyRepo.observeExpenses(group.groupId).first().size)

            // Ca thành công: Linh và Đạt đều đã liên kết MockBank
            viewModel.sendMessageToChatbot("Giải ngân 400k chia đều cho Linh, Đạt")
            advanceUntilIdle()
            val validMsg = viewModel.uiState.value.chatMessages.last { it.disbursementProposal != null }
            viewModel.confirmChatDisbursement(validMsg.id)

            var attempts = 0
            while (attempts < 100) {
                advanceUntilIdle()
                val current = viewModel.uiState.value.chatMessages
                    .first { it.id == validMsg.id }
                    .disbursementProposal!!
                if (!current.isProcessing) break
                withContext(Dispatchers.Default) { delay(20) }
                attempts++
            }

            val confirmedProposal = viewModel.uiState.value.chatMessages.first { it.id == validMsg.id }.disbursementProposal!!
            assertNull("Expected no error but got: ${confirmedProposal.errorMessage}", confirmedProposal.errorMessage)
            assertTrue(confirmedProposal.isConfirmed)
            assertFalse(confirmedProposal.isProcessing)
            assertEquals("BATCH_TEST_123", confirmedProposal.batchId)
            assertEquals(1, disburseRequestCount)

            val expenses = spendlyRepo.observeExpenses(group.groupId).first()
            assertEquals(1, expenses.size)
            assertEquals(400_000L, expenses.first().amount)
            assertEquals(SpendlyCategory.OTHER, expenses.first().category)
            assertEquals(SplitMethod.CUSTOM, expenses.first().splitType)
            assertEquals(RecordStatus.ACTIVE, expenses.first().status)

            val lastBotMsg = viewModel.uiState.value.chatMessages.last()
            assertTrue(lastBotMsg.text.contains("BATCH_TEST_123"))
            assertTrue(lastBotMsg.text.contains("4.600.000 đ"))
        } finally {
            server.stop(0)
        }
    }
}
