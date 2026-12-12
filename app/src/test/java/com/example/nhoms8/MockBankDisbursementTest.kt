package com.example.nhoms8

import com.example.nhoms8.data.bank.DisburseRecipientInput
import com.example.nhoms8.data.bank.MockBankRepository
import com.example.nhoms8.data.firestore.FirestoreSpendlyRepository
import com.example.nhoms8.domain.model.GroupRole
import com.example.nhoms8.domain.model.RecordStatus
import com.example.nhoms8.domain.model.SpendlyCategory
import com.example.nhoms8.domain.model.SpendlyGroupMember
import com.example.nhoms8.domain.model.SpendlyUser
import com.example.nhoms8.domain.model.SplitMethod
import com.example.nhoms8.feature.groups.GroupViewModel
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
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
class MockBankDisbursementTest {

    private val testDispatcher = StandardTestDispatcher()

    private val userHung = SpendlyUser(
        uid = "uid_hung",
        fullName = "Lê Văn Hùng",
        email = "hung@spendly.vn",
        phone = "0912345678",
        bankAccountNumber = "ACC_CUSTOMER_01",
        bankOwnerName = "LE VAN HUNG"
    )

    private val userLinh = SpendlyUser(
        uid = "uid_linh",
        fullName = "Lý Việt Linh",
        email = "linh@spendly.vn",
        phone = "0908224510",
        bankAccountNumber = "ACC_CUSTOMER_02",
        bankOwnerName = "LY VIET LINH"
    )

    private val userDat = SpendlyUser(
        uid = "uid_dat",
        fullName = "Nguyễn Phan Tấn Đạt",
        email = "dat@spendly.vn",
        phone = "0986420115"
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun newInMemoryRepo(startMillis: Long = 1_700_000_000_000L): FirestoreSpendlyRepository {
        var tick = startMillis
        return FirestoreSpendlyRepository(
            firestore = null,
            clock = {
                tick += 100L
                tick
            }
        )
    }

    @Test
    fun vndAndTokenConversion_andNormalizeBaseUrl_workAccurately() {
        assertEquals(0.0, MockBankRepository.vndToTokens(0L), 0.0001)
        assertEquals(1.0, MockBankRepository.vndToTokens(10L), 0.0001)
        assertEquals(25_000.0, MockBankRepository.vndToTokens(250_000L), 0.0001)
        assertEquals(1.5, MockBankRepository.vndToTokens(15L), 0.0001)

        assertEquals(0L, MockBankRepository.tokensToVnd(0.0))
        assertEquals(250_000L, MockBankRepository.tokensToVnd(25_000.0))
        assertEquals(15L, MockBankRepository.tokensToVnd(1.5))

        assertEquals(
            "https://example.ngrok-free.dev/",
            MockBankRepository.normalizeBaseUrl("example.ngrok-free.dev")
        )
        assertEquals(
            "https://example.ngrok-free.dev/",
            MockBankRepository.normalizeBaseUrl("  https://example.ngrok-free.dev/  ")
        )
        assertEquals(
            "http://127.0.0.1:3001/",
            MockBankRepository.normalizeBaseUrl("http://127.0.0.1:3001")
        )
        assertTrue(MockBankRepository.normalizeBaseUrl("   ").startsWith("https://"))
    }

    @Test
    fun buildFundQrJson_matchesQrPayloadSchema_andEscapesSpecialChars() {
        val qrJson = MockBankRepository.buildFundQrJson(
            orderId = "FUND_1796001",
            amountVnd = 200_000L,
            toAccount = "ACC_STORE_MAIN",
            storeName = "Quỹ \"Nhóm 08\" \\ Chi tiêu"
        )

        assertTrue(qrJson.contains("\"orderId\":\"FUND_1796001\""))
        assertTrue(qrJson.contains("\"amount\":20000"))
        assertTrue(qrJson.contains("\"toAccount\":\"ACC_STORE_MAIN\""))
        assertTrue(qrJson.contains("\"storeName\":\"Quỹ \\\"Nhóm 08\\\" \\\\ Chi tiêu\""))

        // Kiem tra decimal token khi so tien khong chia het cho 10
        val fractionalQr = MockBankRepository.buildFundQrJson(
            orderId = "FUND_15",
            amountVnd = 15L
        )
        assertTrue(fractionalQr.contains("\"amount\":1.5"))
        assertTrue(fractionalQr.contains("\"toAccount\":\"ACC_STORE_MAIN\""))
    }

    @Test
    fun parseAccountResponse_andParseFaucetResponse_pureJvm() {
        val nestedJson = """
            {
              "success": true,
              "data": {
                "accountNumber": "ACC_CUSTOMER_01",
                "ownerName": "LE VAN HUNG",
                "phoneNumber": "0987654321",
                "idCardNumber": "079203001122",
                "tokenBalance": 12500.5,
                "isActive": true
              }
            }
        """.trimIndent()

        val parsedNested = MockBankRepository.parseAccountResponse(nestedJson)
        assertNotNull(parsedNested)
        assertEquals("ACC_CUSTOMER_01", parsedNested!!.accountNumber)
        assertEquals("LE VAN HUNG", parsedNested.ownerName)
        assertEquals("0987654321", parsedNested.phoneNumber)
        assertEquals("079203001122", parsedNested.idCardNumber)
        assertEquals(12500.5, parsedNested.tokenBalance, 0.0001)
        assertEquals(125_005L, parsedNested.vndBalance)
        assertTrue(parsedNested.isActive)

        val flatJson = """
            {
              "accountNumber": "ACC_STORE_MAIN",
              "ownerName": "QUY NHOM 08",
              "tokenBalance": 500000,
              "vndBalance": 5000000,
              "isActive": false
            }
        """.trimIndent()
        val parsedFlat = MockBankRepository.parseAccountResponse(flatJson)
        assertNotNull(parsedFlat)
        assertEquals("ACC_STORE_MAIN", parsedFlat!!.accountNumber)
        assertEquals(5_000_000L, parsedFlat.vndBalance)
        assertFalse(parsedFlat.isActive)

        assertNull(MockBankRepository.parseAccountResponse("""{"success":false,"message":"Not found"}"""))
        assertNull(MockBankRepository.parseAccountResponse("not json"))

        assertEquals(
            75000.0,
            MockBankRepository.parseFaucetResponse("""{"success":true,"tokenBalance":75000}""")!!,
            0.0001
        )
        assertEquals(
            62500.5,
            MockBankRepository.parseFaucetResponse("""{"success":true,"data":{"tokenBalance":62500.5}}""")!!,
            0.0001
        )
        assertNull(MockBankRepository.parseFaucetResponse("""{"success":false,"tokenBalance":50000}"""))
    }

    @Test
    fun parseTransactionsResponse_andParseOrderStatusResponse_pureJvm() {
        val txJson = """
            {
              "success": true,
              "data": [
                {
                  "transactionId": "TX_PAY_01",
                  "type": "PAY_QR",
                  "orderId": "FUND_101",
                  "fromAccount": "ACC_CUSTOMER_01",
                  "toAccount": "ACC_STORE_MAIN",
                  "amountTokens": 20000,
                  "createdAt": "2026-12-11T10:00:00Z"
                },
                {
                  "transactionId": "TX_DISB_01",
                  "type": "DISBURSEMENT",
                  "orderId": "BATCH_01",
                  "fromAccount": "ACC_STORE_MAIN",
                  "toAccount": "ACC_CUSTOMER_02",
                  "amount": 15000,
                  "vndAmount": 150000
                }
              ]
            }
        """.trimIndent()

        val transactions = MockBankRepository.parseTransactionsResponse(txJson)
        assertEquals(2, transactions.size)
        assertEquals("TX_PAY_01", transactions[0].transactionId)
        assertEquals(20_000.0, transactions[0].amountTokens, 0.0001)
        assertEquals(200_000L, transactions[0].vndAmount)
        assertEquals("TX_DISB_01", transactions[1].transactionId)
        assertEquals(15_000.0, transactions[1].amountTokens, 0.0001)
        assertEquals(150_000L, transactions[1].vndAmount)

        assertTrue(MockBankRepository.parseTransactionsResponse("""{"success":false,"data":[]}""").isEmpty())

        val paidJson = """
            {
              "success": true,
              "paid": true,
              "orderId": "FUND_101",
              "transaction": {
                "transactionId": "TX_PAY_01",
                "type": "PAY_QR",
                "orderId": "FUND_101",
                "fromAccount": "ACC_CUSTOMER_01",
                "toAccount": "ACC_STORE_MAIN",
                "amount": 20000
              }
            }
        """.trimIndent()
        val paidStatus = MockBankRepository.parseOrderStatusResponse(paidJson)
        assertNotNull(paidStatus)
        assertTrue(paidStatus!!.paid)
        assertEquals("FUND_101", paidStatus.orderId)
        assertNotNull(paidStatus.transaction)
        val tx = paidStatus.transaction!!
        assertEquals("TX_PAY_01", tx.transactionId)
        assertEquals(200_000L, tx.vndAmount)

        val unpaidStatus = MockBankRepository.parseOrderStatusResponse(
            """{"success":true,"paid":false,"orderId":"FUND_999"}"""
        )
        assertNotNull(unpaidStatus)
        assertFalse(unpaidStatus!!.paid)
        assertNull(unpaidStatus.transaction)
    }

    @Test
    fun parseDisburseResponse_andParseErrorMessage_pureJvm() {
        val disburseJson = """
            {
              "success": true,
              "data": {
                "batchId": "BATCH_777",
                "fromAccount": "ACC_STORE_MAIN",
                "totalDisbursedTokens": 35000,
                "totalDisbursedVnd": 350000,
                "remainingBalanceTokens": 465000,
                "transferCount": 2,
                "transfers": [
                  {
                    "transactionId": "TX_D_1",
                    "toAccount": "ACC_CUSTOMER_01",
                    "recipientName": "LE VAN HUNG",
                    "amountTokens": 20000,
                    "vndAmount": 200000
                  },
                  {
                    "transactionId": "TX_D_2",
                    "toAccount": "ACC_CUSTOMER_02",
                    "recipientName": "LY VIET LINH",
                    "amount": 15000
                  }
                ]
              }
            }
        """.trimIndent()

        val result = MockBankRepository.parseDisburseResponse(disburseJson)
        assertNotNull(result)
        assertEquals("BATCH_777", result!!.batchId)
        assertEquals("ACC_STORE_MAIN", result.fromAccount)
        assertEquals(35_000.0, result.totalDisbursedTokens, 0.0001)
        assertEquals(350_000L, result.totalDisbursedVnd)
        assertEquals(465_000.0, result.remainingBalanceTokens, 0.0001)
        assertEquals(2, result.transferCount)
        assertEquals(2, result.transfers.size)
        assertEquals(200_000L, result.transfers[0].vndAmount)
        assertEquals(15_000.0, result.transfers[1].amountTokens, 0.0001)
        assertEquals(150_000L, result.transfers[1].vndAmount)

        assertNull(MockBankRepository.parseDisburseResponse("""{"success":false,"message":"Insufficient balance"}"""))

        assertEquals(
            "Batch đã tồn tại",
            MockBankRepository.parseErrorMessage("""{"success":false,"message":"Batch đã tồn tại"}""")
        )
        assertEquals(
            "Bad Gateway",
            MockBankRepository.parseErrorMessage("""{"error":"Bad Gateway"}""")
        )
        assertEquals(
            "Fallback",
            MockBankRepository.parseErrorMessage("invalid", fallback = "Fallback")
        )
    }

    @Test
    fun mockBankRepository_httpCalls_sendNgrokSkipHeader_andHandleHtmlOrErrorResponses() = runTest {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val seenHeaders = mutableListOf<String>()

        server.createContext("/health") { exchange ->
            seenHeaders += exchange.requestHeaders.getFirst("ngrok-skip-browser-warning").orEmpty()
            val body = """{"success":true,"status":"ok","accountsCount":5}""".toByteArray(StandardCharsets.UTF_8)
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.createContext("/api/bank/orders/ORD_HTML") { exchange ->
            val html = "<html><body>Ngrok Interstitial</body></html>".toByteArray(StandardCharsets.UTF_8)
            exchange.sendResponseHeaders(200, html.size.toLong())
            exchange.responseBody.use { it.write(html) }
        }
        server.createContext("/api/bank/disburse") { exchange ->
            seenHeaders += exchange.requestHeaders.getFirst("ngrok-skip-browser-warning").orEmpty()
            val err = """{"success":false,"message":"Số dư quỹ không đủ"}""".toByteArray(StandardCharsets.UTF_8)
            exchange.sendResponseHeaders(400, err.size.toLong())
            exchange.responseBody.use { it.write(err) }
        }
        server.start()

        try {
            val repo = MockBankRepository("http://127.0.0.1:${server.address.port}")
            val health = repo.checkHealth()
            assertTrue(health.isSuccess)
            assertTrue(health.getOrThrow())

            val htmlOrder = repo.checkOrderStatus("ORD_HTML")
            assertTrue(htmlOrder.isFailure)
            assertTrue(htmlOrder.exceptionOrNull()?.message.orEmpty().contains("HTML"))

            val failedDisburse = repo.disburse(
                batchId = "BATCH_ERR",
                recipients = listOf(DisburseRecipientInput("ACC_CUSTOMER_01", "Hùng", 100_000L))
            )
            assertTrue(failedDisburse.isFailure)
            assertEquals("Số dư quỹ không đủ", failedDisburse.exceptionOrNull()?.message)
            assertTrue(seenHeaders.isNotEmpty() && seenHeaders.all { it == "true" })
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun firestoreRepository_updateLinkedBankAccount_syncsUsersAndGroups_andCarriesOnCreateAndJoin() = runTest(testDispatcher) {
        val repo = newInMemoryRepo()

        // 1. Tao user Dat chua co TK ngan hang, tham gia nhom cua Hung
        repo.ensureUserProfile(userDat.uid, userDat.fullName, userDat.email, userDat.phone).getOrThrow()
        val group1 = repo.createGroup(userHung, "Quỹ Ăn Trưa").getOrThrow()
        assertEquals("ACC_STORE_MAIN", group1.fundBankAccountNumber)

        val hungMemberInG1 = repo.observeGroupMembers(group1.groupId).first().first { it.userId == userHung.uid }
        assertEquals("ACC_CUSTOMER_01", hungMemberInG1.bankAccountNumber)
        assertEquals("LE VAN HUNG", hungMemberInG1.bankOwnerName)

        repo.joinGroupByInviteCode(userDat, group1.inviteCode).getOrThrow()
        val datBeforeLink = repo.observeGroupMembers(group1.groupId).first().first { it.userId == userDat.uid }
        assertEquals("", datBeforeLink.bankAccountNumber)

        // 2. Dat lien ket TK MockBank -> phai luu vao users/{uid} va dong bo vao nhom dang tham gia
        val linkResult = repo.updateLinkedBankAccount(
            uid = userDat.uid,
            bankAccountNumber = " ACC_CUSTOMER_03 ",
            bankOwnerName = " NGUYEN PHAN TAN DAT "
        )
        assertTrue(linkResult.isSuccess)

        val datProfile = repo.observeUserProfile(userDat.uid).first()
        assertNotNull(datProfile)
        assertEquals("ACC_CUSTOMER_03", datProfile!!.bankAccountNumber)
        assertEquals("NGUYEN PHAN TAN DAT", datProfile.bankOwnerName)

        val datInG1AfterLink = repo.observeGroupMembers(group1.groupId).first().first { it.userId == userDat.uid }
        assertEquals("ACC_CUSTOMER_03", datInG1AfterLink.bankAccountNumber)
        assertEquals("NGUYEN PHAN TAN DAT", datInG1AfterLink.bankOwnerName)

        // 3. Dat tao nhom moi hoac join nhom moi ngay ca khi object SpendlyUser truyen vao chua dien field bank
        val groupByDat = repo.createGroup(userDat, "Quỹ Du Lịch").getOrThrow()
        val datOwnerInG2 = repo.observeGroupMembers(groupByDat.groupId).first().first { it.userId == userDat.uid }
        assertEquals("ACC_CUSTOMER_03", datOwnerInG2.bankAccountNumber)
        assertEquals("NGUYEN PHAN TAN DAT", datOwnerInG2.bankOwnerName)

        val groupByLinh = repo.createGroup(userLinh, "Quỹ Cafe").getOrThrow()
        repo.joinGroupByInviteCode(userDat, groupByLinh.inviteCode).getOrThrow()
        val datJoinedG3 = repo.observeGroupMembers(groupByLinh.groupId).first().first { it.userId == userDat.uid }
        assertEquals("ACC_CUSTOMER_03", datJoinedG3.bankAccountNumber)
        assertEquals("NGUYEN PHAN TAN DAT", datJoinedG3.bankOwnerName)
    }

    @Test
    fun groupViewModel_updateAndUnlinkBankAccount_updatesUserAndGroupMembers() = runTest(testDispatcher) {
        val repo = newInMemoryRepo()
        val viewModel = GroupViewModel(
            userRepository = repo,
            groupRepository = repo,
            transactionRepository = repo,
            autoBindDefaultUser = false
        )

        val baseHung = userHung.copy(bankAccountNumber = "", bankOwnerName = "")
        viewModel.bindUser(baseHung)
        advanceUntilIdle()

        val group = repo.createGroup(baseHung, "Quỹ Đá Bóng").getOrThrow()

        var linkedUser: SpendlyUser? = null
        var linkError: String? = null
        viewModel.updateLinkedBankAccount(
            bankAccountNumber = "ACC_CUSTOMER_01",
            bankOwnerName = "LE VAN HUNG",
            onSuccess = { linkedUser = it },
            onError = { linkError = it }
        )
        advanceUntilIdle()

        assertNull(linkError)
        assertNotNull(linkedUser)
        assertEquals("ACC_CUSTOMER_01", viewModel.currentUser.value.bankAccountNumber)
        assertEquals("LE VAN HUNG", viewModel.currentUser.value.bankOwnerName)
        assertEquals("ACC_CUSTOMER_01", repo.observeUserProfile(baseHung.uid).first()?.bankAccountNumber)
        val memberAfterLink = repo.observeGroupMembers(group.groupId).first().first { it.userId == baseHung.uid }
        assertEquals("ACC_CUSTOMER_01", memberAfterLink.bankAccountNumber)

        var unlinkedUser: SpendlyUser? = null
        var unlinkError: String? = null
        viewModel.unlinkBankAccount(
            onSuccess = { unlinkedUser = it },
            onError = { unlinkError = it }
        )
        advanceUntilIdle()

        assertNull(unlinkError)
        assertNotNull(unlinkedUser)
        assertEquals("", viewModel.currentUser.value.bankAccountNumber)
        assertEquals("", viewModel.currentUser.value.bankOwnerName)
        assertEquals("", repo.observeUserProfile(baseHung.uid).first()?.bankAccountNumber)
        val memberAfterUnlink = repo.observeGroupMembers(group.groupId).first().first { it.userId == baseHung.uid }
        assertEquals("", memberAfterUnlink.bankAccountNumber)
    }

    @Test
    fun groupViewModel_recordFundQrIncome_increasesGroupBalanceAndStoresTxId() = runTest(testDispatcher) {
        val repo = newInMemoryRepo()
        val viewModel = GroupViewModel(
            userRepository = repo,
            groupRepository = repo,
            transactionRepository = repo,
            autoBindDefaultUser = false
        )
        viewModel.bindUser(userHung)
        advanceUntilIdle()

        val group = repo.createGroup(userHung, "Quỹ Lớp").getOrThrow()
        val detailFlow = viewModel.observeGroupDetail(group.groupId)
        val detailJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            detailFlow.collect {}
        }
        advanceUntilIdle()
        assertEquals(0L, detailFlow.value.groupBalance)

        var incomeId: String? = null
        var incomeError: String? = null
        viewModel.recordFundQrIncome(
            groupId = group.groupId,
            amountVnd = 500_000L,
            note = "Đóng quỹ tháng 12",
            transactionId = "TX_QR_888",
            onSuccess = { incomeId = it.incomeId },
            onError = { incomeError = it }
        )
        advanceUntilIdle()

        assertNull(incomeError)
        assertNotNull(incomeId)

        val incomes = repo.observeIncomes(group.groupId).first()
        assertEquals(1, incomes.size)
        val savedIncome = incomes.first()
        assertEquals(500_000L, savedIncome.amount)
        assertTrue(savedIncome.isFundContribution)
        assertEquals(RecordStatus.ACTIVE, savedIncome.status)
        assertTrue(savedIncome.description.contains("TX_QR_888"))
        assertTrue(savedIncome.description.contains("Đóng quỹ tháng 12"))

        assertEquals(500_000L, detailFlow.value.totalIncome)
        assertEquals(500_000L, detailFlow.value.groupBalance)
        detailJob.cancel()
    }

    @Test
    fun groupViewModel_recordFundDisbursement_createsCustomExpenseWithBatchIdAndReducesBalance() = runTest(testDispatcher) {
        val repo = newInMemoryRepo()
        val viewModel = GroupViewModel(
            userRepository = repo,
            groupRepository = repo,
            transactionRepository = repo,
            autoBindDefaultUser = false
        )
        viewModel.bindUser(userHung)
        advanceUntilIdle()

        val group = repo.createGroup(userHung, "Quỹ Dự Án").getOrThrow()
        repo.joinGroupByInviteCode(userLinh, group.inviteCode).getOrThrow()
        val members = repo.observeGroupMembers(group.groupId).first()
        val hungMember = members.first { it.userId == userHung.uid }
        val linhMember = members.first { it.userId == userLinh.uid }

        val detailFlow = viewModel.observeGroupDetail(group.groupId)
        val detailJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            detailFlow.collect {}
        }

        // Nap quy 1.000.000 d
        viewModel.recordFundQrIncome(
            groupId = group.groupId,
            amountVnd = 1_000_000L,
            transactionId = "TX_QR_INIT"
        )
        advanceUntilIdle()
        assertEquals(1_000_000L, detailFlow.value.groupBalance)

        // Giai ngan 600.000 d (Hung 350k, Linh 250k)
        var savedExpenseId: String? = null
        var disburseError: String? = null
        viewModel.recordFundDisbursement(
            groupId = group.groupId,
            title = "Hoàn tiền mua thiết bị",
            totalAmountVnd = 600_000L,
            recipientSplits = listOf(
                hungMember to 350_000L,
                linhMember to 250_000L
            ),
            batchId = "BATCH_2026_01",
            onSuccess = { savedExpenseId = it.expenseId },
            onError = { disburseError = it }
        )
        advanceUntilIdle()

        assertNull(disburseError)
        assertNotNull(savedExpenseId)

        val expenses = repo.observeExpenses(group.groupId).first()
        assertEquals(1, expenses.size)
        val expense = expenses.first()
        assertEquals("Hoàn tiền mua thiết bị", expense.title)
        assertEquals(600_000L, expense.amount)
        assertEquals(SplitMethod.CUSTOM, expense.splitType)
        assertEquals(SpendlyCategory.OTHER, expense.category)
        assertEquals(RecordStatus.ACTIVE, expense.status)
        assertTrue(expense.description.contains("BATCH_2026_01"))
        assertTrue(expense.description.contains("ACC_CUSTOMER_01"))
        assertTrue(expense.description.contains("ACC_CUSTOMER_02"))

        val participants = repo.observeExpenseDetail(group.groupId, expense.expenseId).first()?.second.orEmpty()
        assertEquals(2, participants.size)
        assertEquals(350_000L, participants.first { it.userId == userHung.uid }.shareAmount)
        assertEquals(250_000L, participants.first { it.userId == userLinh.uid }.shareAmount)

        assertEquals(1_000_000L, detailFlow.value.totalIncome)
        assertEquals(600_000L, detailFlow.value.totalExpense)
        assertEquals(400_000L, detailFlow.value.groupBalance)
        detailJob.cancel()
    }

    @Test
    fun groupViewModel_guardRails_blockUnauthenticatedAndInvalidBankOrDisbursementInputs() = runTest(testDispatcher) {
        val repo = newInMemoryRepo()
        val viewModel = GroupViewModel(
            userRepository = repo,
            groupRepository = repo,
            transactionRepository = repo,
            autoBindDefaultUser = false
        )

        // 1. Chua dang nhap (uid trong)
        var unauthLinkError: String? = null
        viewModel.updateLinkedBankAccount(
            bankAccountNumber = "ACC_CUSTOMER_01",
            bankOwnerName = "LE VAN HUNG",
            onError = { unauthLinkError = it }
        )
        assertNotNull(unauthLinkError)

        var unauthUnlinkError: String? = null
        viewModel.unlinkBankAccount(onError = { unauthUnlinkError = it })
        assertNotNull(unauthUnlinkError)

        // Dang nhap & tao nhom
        viewModel.bindUser(userHung)
        advanceUntilIdle()
        val group = repo.createGroup(userHung, "Quỹ Kiểm Thử").getOrThrow()
        val member = SpendlyGroupMember(
            userId = userHung.uid,
            displayName = userHung.fullName,
            role = GroupRole.OWNER,
            bankAccountNumber = userHung.bankAccountNumber
        )

        // 2. Rong so tai khoan / chu tai khoan
        var blankAccError: String? = null
        viewModel.updateLinkedBankAccount("   ", "LE VAN HUNG", onError = { blankAccError = it })
        assertNotNull(blankAccError)

        var blankOwnerError: String? = null
        viewModel.updateLinkedBankAccount("ACC_CUSTOMER_01", "   ", onError = { blankOwnerError = it })
        assertNotNull(blankOwnerError)

        // 3. QR income loi: groupId trong hoac amount <= 0
        var qrBlankGroupErr: String? = null
        viewModel.recordFundQrIncome(groupId = "", amountVnd = 100_000L, onError = { qrBlankGroupErr = it })
        assertNotNull(qrBlankGroupErr)

        var qrZeroAmountErr: String? = null
        viewModel.recordFundQrIncome(groupId = group.groupId, amountVnd = 0L, onError = { qrZeroAmountErr = it })
        assertNotNull(qrZeroAmountErr)
        assertTrue(repo.observeIncomes(group.groupId).first().isEmpty())

        // 4. Disbursement loi: rong nguoi nhan / so tien <= 0 / batchId trong / lech tong
        var emptyRecipientsErr: String? = null
        viewModel.recordFundDisbursement(
            groupId = group.groupId,
            title = "Test",
            totalAmountVnd = 100_000L,
            recipientSplits = emptyList(),
            batchId = "BATCH_1",
            onError = { emptyRecipientsErr = it }
        )
        assertNotNull(emptyRecipientsErr)

        var nonPositiveTotalErr: String? = null
        viewModel.recordFundDisbursement(
            groupId = group.groupId,
            title = "Test",
            totalAmountVnd = 0L,
            recipientSplits = listOf(member to 0L),
            batchId = "BATCH_1",
            onError = { nonPositiveTotalErr = it }
        )
        assertNotNull(nonPositiveTotalErr)

        var negativeSplitErr: String? = null
        viewModel.recordFundDisbursement(
            groupId = group.groupId,
            title = "Test",
            totalAmountVnd = 100_000L,
            recipientSplits = listOf(member to -50_000L),
            batchId = "BATCH_1",
            onError = { negativeSplitErr = it }
        )
        assertNotNull(negativeSplitErr)

        var blankBatchErr: String? = null
        viewModel.recordFundDisbursement(
            groupId = group.groupId,
            title = "Test",
            totalAmountVnd = 100_000L,
            recipientSplits = listOf(member to 100_000L),
            batchId = "   ",
            onError = { blankBatchErr = it }
        )
        assertNotNull(blankBatchErr)

        var mismatchSumErr: String? = null
        viewModel.recordFundDisbursement(
            groupId = group.groupId,
            title = "Test",
            totalAmountVnd = 200_000L,
            recipientSplits = listOf(member to 100_000L),
            batchId = "BATCH_1",
            onError = { mismatchSumErr = it }
        )
        assertNotNull(mismatchSumErr)

        advanceUntilIdle()
        assertTrue(repo.observeExpenses(group.groupId).first().isEmpty())
    }
}
