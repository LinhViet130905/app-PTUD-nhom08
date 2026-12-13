package com.example.nhoms8.feature.bank // Khai báo package thuộc tính năng ngân hàng / quỹ trên MockBank

import android.content.ContentValues // Dùng để đóng gói metadata (tên file, MIME, thư mục, IS_PENDING) khi ghi vào MediaStore
import android.content.Context // Ngữ cảnh Android để truy cập ContentResolver, thư mục cache/file và khởi chạy Intent
import android.content.Intent // Dùng để tạo Intent chia sẻ ảnh QR sang ứng dụng khác
import android.graphics.Bitmap // Kiểu ảnh bitmap chuẩn của Android
import android.net.Uri // Đại diện đường dẫn URI của file ảnh QR lưu hoặc chia sẻ
import android.os.Build // Kiểm tra phiên bản Android SDK hiện tại
import android.os.Environment // Truy cập các thư mục chuẩn như DIRECTORY_PICTURES
import android.provider.MediaStore // API quản lý tệp đa phương tiện (ảnh, video...) trên Android
import android.widget.Toast // Hiển thị thông báo ngắn dạng popup trên màn hình
import androidx.compose.foundation.Image // Composable hiển thị ảnh (Bitmap / ImageBitmap)
import androidx.compose.foundation.background // Tô màu nền cho composable
import androidx.compose.foundation.border // Vẽ đường viền bao quanh composable
import androidx.compose.foundation.clickable // Bắt sự kiện chạm/bấm vào composable
import androidx.compose.foundation.horizontalScroll // Cho phép cuộn ngang một Row/composable
import androidx.compose.foundation.layout.Arrangement // Quy định cách sắp xếp và khoảng cách giữa các phần tử con
import androidx.compose.foundation.layout.Box // Khung chứa xếp chồng các phần tử
import androidx.compose.foundation.layout.Column // Khung chứa các phần tử theo chiều dọc
import androidx.compose.foundation.layout.PaddingValues // Quy định khoảng cách đệm bên trong 4 hướng
import androidx.compose.foundation.layout.Row // Khung chứa các phần tử theo chiều ngang
import androidx.compose.foundation.layout.Spacer // Tạo khoảng trống giãn cách giữa các phần tử
import androidx.compose.foundation.layout.fillMaxSize // Kéo rộng hết cả chiều ngang lẫn chiều dọc
import androidx.compose.foundation.layout.fillMaxWidth // Kéo rộng hết chiều ngang
import androidx.compose.foundation.layout.height // Đặt chiều cao cố định
import androidx.compose.foundation.layout.imePadding // Đẩy nội dung lên khi bàn phím ảo (IME) bật lên
import androidx.compose.foundation.layout.navigationBarsPadding // Chừa khoảng trống tránh thanh điều hướng hệ thống che
import androidx.compose.foundation.layout.padding // Tạo khoảng cách đệm bên ngoài composable
import androidx.compose.foundation.layout.size // Đặt kích thước vuông (rộng = cao)
import androidx.compose.foundation.layout.statusBarsPadding // Chừa khoảng trống tránh thanh trạng thái che
import androidx.compose.foundation.rememberScrollState // Nhớ trạng thái cuộn (dọc hoặc ngang) qua các lần recompose
import androidx.compose.foundation.shape.RoundedCornerShape // Định nghĩa hình dạng bo góc tròn
import androidx.compose.foundation.text.KeyboardOptions // Cấu hình kiểu bàn phím và phím hành động (ImeAction)
import androidx.compose.foundation.verticalScroll // Cho phép cuộn dọc nội dung khi vượt quá chiều cao khung
import androidx.compose.material.icons.Icons // Kho biểu tượng Material mặc định
import androidx.compose.material.icons.automirrored.rounded.Notes // Biểu tượng ghi chú tự động đảo chiều theo ngôn ngữ RTL/LTR
import androidx.compose.material.icons.rounded.AccountBalanceWallet // Biểu tượng ví / tài khoản quỹ
import androidx.compose.material.icons.rounded.CheckCircle // Biểu tượng dấu tích xác nhận thành công
import androidx.compose.material.icons.rounded.Download // Biểu tượng tải/lưu xuống
import androidx.compose.material.icons.rounded.Payments // Biểu tượng tiền tệ / thanh toán
import androidx.compose.material.icons.rounded.QrCode2 // Biểu tượng mã QR
import androidx.compose.material.icons.rounded.Refresh // Biểu tượng làm mới / tạo lại
import androidx.compose.material.icons.rounded.Share // Biểu tượng chia sẻ
import androidx.compose.material3.CircularProgressIndicator // Vòng xoay báo trạng thái đang xử lý
import androidx.compose.material3.Icon // Vẽ biểu tượng vector
import androidx.compose.material3.IconButton // Nút bấm chứa biểu tượng
import androidx.compose.material3.MaterialTheme // Truy cập theme hiện tại của ứng dụng
import androidx.compose.material3.OutlinedTextField // Ô nhập liệu có viền bao quanh
import androidx.compose.material3.Text // Hiển thị văn bản
import androidx.compose.runtime.Composable // Đánh dấu hàm giao diện Jetpack Compose
import androidx.compose.runtime.LaunchedEffect // Chạy side-effect coroutine gắn với vòng đời composable hoặc key thay đổi
import androidx.compose.runtime.getValue // Đọc giá trị State thông qua delegate `by`
import androidx.compose.runtime.mutableStateOf // Tạo biến trạng thái thay đổi được trong Compose
import androidx.compose.runtime.remember // Nhớ giá trị hoặc kết quả tính toán qua các lần recompose
import androidx.compose.runtime.rememberCoroutineScope // Tạo CoroutineScope gắn với vòng đời composable để xử lý sự kiện bấm nút
import androidx.compose.runtime.saveable.rememberSaveable // Nhớ trạng thái và tự lưu/khôi phục qua cấu hình/tiến trình (như xoay màn hình)
import androidx.compose.runtime.setValue // Cập nhật giá trị cho State thông qua delegate `by`
import androidx.compose.ui.Alignment // Quy định cách căn chỉnh phần tử bên trong khung chứa
import androidx.compose.ui.Modifier // Gắn modifier (kích thước, padding, sự kiện, clip...) cho composable
import androidx.compose.ui.draw.clip // Cắt giao diện theo hình dạng chỉ định
import androidx.compose.ui.graphics.Color // Đại diện màu sắc
import androidx.compose.ui.graphics.asImageBitmap // Chuyển Android Bitmap sang Compose ImageBitmap để vẽ bằng composable Image
import androidx.compose.ui.platform.LocalContext // Lấy Context hiện tại trong cây Compose
import androidx.compose.ui.text.font.FontWeight // Độ đậm của phông chữ
import androidx.compose.ui.text.input.ImeAction // Hành động trên phím Enter của bàn phím ảo (Next, Done...)
import androidx.compose.ui.text.input.KeyboardType // Loại bàn phím ảo (Number, Text...)
import androidx.compose.ui.text.style.TextAlign // Căn lề văn bản
import androidx.compose.ui.text.style.TextOverflow // Cách cắt chữ khi tràn dòng (như dấu "...")
import androidx.compose.ui.unit.dp // Đơn vị mật độ điểm ảnh độc lập
import androidx.compose.ui.unit.sp // Đơn vị kích thước chữ
import androidx.core.content.FileProvider // Cung cấp URI an toàn chia sẻ file nội bộ cho ứng dụng khác qua Intent
import com.example.nhoms8.algorithm.FintechAlgorithm // Tiện ích định dạng tiền VNĐ và chuyển số thành chữ
import com.example.nhoms8.core.designsystem.GlassCard // Thẻ kính mờ dùng chung
import com.example.nhoms8.core.designsystem.GradientCard // Thẻ nền chuyển sắc dùng chung
import com.example.nhoms8.core.designsystem.OrganicBackground // Hình nền trang trí dùng chung
import com.example.nhoms8.core.designsystem.SpendlyButton // Nút bấm chuẩn của Spendly
import com.example.nhoms8.core.designsystem.SpendlyButtonStyle // Các kiểu hiển thị của SpendlyButton (PRIMARY, SECONDARY_GLASS, OUTLINED)
import com.example.nhoms8.data.bank.MockBankAccount // Model tài khoản ngân hàng mô phỏng trên MockBank
import com.example.nhoms8.data.bank.MockBankRepository // Repository tương tác tài khoản, mã QR và trạng thái đơn hàng trên MockBank
import com.example.nhoms8.domain.model.SpendlyGroup // Model thông tin quỹ nhóm
import com.example.nhoms8.feature.groups.qr.QrImageExporter // Tiện ích sinh Bitmap mã QR từ chuỗi nội dung
import com.example.nhoms8.ui.theme.SpendlyShapeTokens // Bộ token bo góc của Spendly
import com.example.nhoms8.ui.theme.spendlyColors // Bảng màu mở rộng của Spendly
import dev.chrisbanes.haze.rememberHazeState // Tạo và nhớ HazeState cho hiệu ứng kính mờ
import kotlinx.coroutines.Dispatchers // Bộ điều phối thread coroutine (dùng Dispatchers.IO cho tác vụ file/MediaStore)
import kotlinx.coroutines.launch // Khởi chạy coroutine mới
import kotlinx.coroutines.withContext // Chuyển coroutine sang dispatcher khác (ví dụ Dispatchers.IO) rồi trả kết quả về
import java.io.File // Đại diện tệp/thư mục trên hệ thống file
import java.io.FileOutputStream // Luồng ghi byte ra file

@Composable // Màn hình tạo mã QR nộp quỹ chung, xem số dư quỹ và xác nhận giao dịch từ MockBank
fun FundQrReceiveScreen(
    group: SpendlyGroup?, // Thông tin nhóm hiện tại (chứa tên nhóm và số tài khoản quỹ nếu có)
    mockBankRepository: MockBankRepository, // Repository làm việc với MockBank
    onBackClicked: () -> Unit, // Callback quay lại màn hình trước
    onPaymentConfirmed: (amountVnd: Long, note: String, transactionId: String, onDone: () -> Unit, onError: (String) -> Unit) -> Unit, // Callback ghi nhận khoản nộp quỹ vào Spendly sau khi MockBank báo đã thanh toán
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current // Lấy Context để gọi init, Toast, MediaStore, FileProvider và startActivity
    val colors = MaterialTheme.spendlyColors // Lấy bảng màu theo theme hiện tại
    val hazeState = rememberHazeState() // Tạo state hỗ trợ làm mờ nền cho GlassCard / SpendlyButton
    val scope = rememberCoroutineScope() // Scope cho các thao tác bất đồng bộ khi người dùng bấm nút

    val fundAccount = group?.fundBankAccountNumber?.ifBlank { MockBankRepository.DEFAULT_FUND_ACCOUNT } // Lấy số tài khoản quỹ của nhóm; nếu chưa có thì dùng tài khoản quỹ mặc định
        ?: MockBankRepository.DEFAULT_FUND_ACCOUNT
    val storeName = group?.name?.ifBlank { "Quỹ Chi Tiêu Nhóm 08" } ?: "Quỹ Chi Tiêu Nhóm 08" // Tên hiển thị của quỹ/nhóm

    var fundBankAccount by remember { mutableStateOf<MockBankAccount?>(null) } // Lưu thông tin chi tiết & số dư thực tế của tài khoản quỹ trên MockBank
    var isLoadingAccount by remember { mutableStateOf(false) } // Cờ báo đang tải/làm mới số dư tài khoản quỹ

    var amountDigits by rememberSaveable { mutableStateOf("200000") } // Chuỗi chữ số tiền nộp quỹ, mặc định 200.000đ
    var noteInput by rememberSaveable { mutableStateOf("Đóng quỹ nhóm") } // Nội dung ghi chú nộp quỹ
    var orderId by rememberSaveable { mutableStateOf("FUND_${System.currentTimeMillis()}") } // Mã đơn hàng QR duy nhất gắn với lần tạo mã hiện tại

    var isCheckingOrder by remember { mutableStateOf(false) } // Cờ báo đang gọi kiểm tra trạng thái thanh toán của orderId
    var isSavingQr by remember { mutableStateOf(false) } // Cờ báo đang lưu ảnh QR vào thư viện
    var isSharingQr by remember { mutableStateOf(false) } // Cờ báo đang chuẩn bị file ảnh để chia sẻ QR
    var confirmedTxId by rememberSaveable { mutableStateOf<String?>(null) } // Lưu mã giao dịch đã được xác nhận thanh toán thành công (null nếu chưa)
    var feedbackMessage by remember { mutableStateOf<Pair<String, Boolean>?>(null) } // Thông báo phản hồi (nội dung to isSuccess)

    val amountVnd = amountDigits.toLongOrNull() ?: 0L // Chuyển chuỗi số tiền sang Long VNĐ
    val equivalentTokens = MockBankRepository.vndToTokens(amountVnd) // Quy đổi số tiền VNĐ sang số Token tương đương của MockBank
    val qrJson = remember(orderId, amountVnd, fundAccount, storeName) { // Dựng nội dung JSON mã QR khi orderId, số tiền, tài khoản hoặc tên quỹ đổi
        if (amountVnd > 0L) {
            MockBankRepository.buildFundQrJson(
                orderId = orderId,
                amountVnd = amountVnd,
                toAccount = fundAccount,
                storeName = storeName
            )
        } else {
            ""
        }
    }
    val qrBitmap = remember(qrJson) { // Sinh Bitmap mã QR 640x640px mỗi khi qrJson hợp lệ thay đổi
        if (qrJson.isNotBlank()) {
            QrImageExporter.createQrAndroidBitmap(content = qrJson, sizePx = 640)
        } else {
            null
        }
    }

    fun refreshFundBalance() { // Truy vấn số dư mới nhất của tài khoản quỹ trên MockBank
        scope.launch {
            isLoadingAccount = true
            mockBankRepository.getAccount(fundAccount)
                .onSuccess { fundBankAccount = it }
                .onFailure { err ->
                    feedbackMessage = (err.message ?: "Không thể tải số dư tài khoản quỹ $fundAccount") to false
                }
            isLoadingAccount = false
        }
    }

    LaunchedEffect(fundAccount) { // Khi màn hình mở hoặc đổi fundAccount: khởi tạo repository và tải số dư ban đầu
        mockBankRepository.init(context)
        refreshFundBalance()
    }

    fun generateNewQrCode() { // Tạo mã đơn mới để sinh mã QR mới và đặt lại trạng thái xác nhận giao dịch
        orderId = "FUND_${System.currentTimeMillis()}"
        confirmedTxId = null
        feedbackMessage = "Đã tạo mã QR nhận quỹ mới: $orderId" to true
    }

    OrganicBackground( // Vẽ nền trang trí toàn màn hình
        modifier = modifier.fillMaxSize(),
        hazeState = hazeState
    ) {
        Column( // Vùng nội dung cuộn dọc, chừa khoảng trống cho status bar, navigation bar và bàn phím (imePadding)
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            BankTopBar( // Thanh tiêu đề màn hình QR nộp quỹ chung
                title = "QR Nộp Quỹ Chung",
                subtitle = storeName,
                onBackClicked = onBackClicked
            )

            // Thong tin tai khoan Quy chung tren MockBank
            GradientCard( // Thẻ gradient hiển thị tài khoản quỹ, chủ tài khoản và số dư thực tế
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(18.dp)
            ) {
                Row( // Hàng tiêu đề tài khoản quỹ + nút làm mới số dư
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Tài khoản Quỹ chung MockBank",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    }

                    IconButton( // Nút làm mới số dư (hiện spinner khi đang tải)
                        onClick = { refreshFundBalance() },
                        enabled = !isLoadingAccount,
                        modifier = Modifier.size(32.dp)
                    ) {
                        if (isLoadingAccount) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Làm mới số dư quỹ",
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text( // Hiển thị số tài khoản quỹ
                    text = fundAccount,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                val ownerDisplay = fundBankAccount?.ownerName?.ifBlank { storeName } ?: storeName
                Text( // Hiển thị tên chủ tài khoản / tên nhóm
                    text = ownerDisplay,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f)
                )

                Spacer(modifier = Modifier.height(10.dp))

                val balanceText = fundBankAccount?.let { acc -> // Chuỗi số dư Token & VNĐ thực tế của tài khoản quỹ
                    "${formatMockBankTokens(acc.tokenBalance)} Token · ${FintechAlgorithm.formatVnd(acc.vndBalance)}"
                } ?: if (isLoadingAccount) "Đang tải số dư..." else "Chưa kết nối MockBank"

                Text(
                    text = "Số dư thực tế: $balanceText",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White
                )
            }

            // Form nhap so tien & ghi chu nop quy
            GlassCard( // Thẻ kính mờ chứa ô nhập tiền, chip chọn nhanh, quy đổi Token/chữ và ô ghi chú
                modifier = Modifier.fillMaxWidth(),
                hazeState = hazeState,
                contentPadding = PaddingValues(16.dp)
            ) {
                Text(
                    text = "Thông tin khoản nộp quỹ",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField( // Ô nhập số tiền nộp quỹ (chỉ nhận chữ số, tối đa 12 ký tự)
                    value = amountDigits,
                    onValueChange = { raw ->
                        val digitsOnly = raw.filter { it.isDigit() }.take(12)
                        amountDigits = digitsOnly
                        confirmedTxId = null // Đổi số tiền thì reset mã giao dịch đã xác nhận cũ
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Số tiền nộp quỹ (VND)") },
                    placeholder = { Text("Ví dụ: 200000") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Payments,
                            contentDescription = null,
                            tint = colors.deepLavender
                        )
                    },
                    suffix = {
                        Text(
                            text = "đ",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.deepLavender
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    ),
                    shape = SpendlyShapeTokens.CardSmall,
                    colors = bankFieldColors()
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Quick chips goi y so tien
                Row( // Hàng chip gợi ý các mệnh giá phổ biến có thể cuộn ngang
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(50_000L, 100_000L, 200_000L, 500_000L, 1_000_000L).forEach { preset ->
                        val selected = amountVnd == preset
                        Box(
                            modifier = Modifier
                                .clip(SpendlyShapeTokens.Pill)
                                .background(if (selected) colors.lavenderContainer else colors.surface.copy(alpha = 0.65f))
                                .border(
                                    width = 1.dp,
                                    color = if (selected) colors.primaryLavender else colors.divider,
                                    shape = SpendlyShapeTokens.Pill
                                )
                                .clickable {
                                    amountDigits = preset.toString()
                                    confirmedTxId = null
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = FintechAlgorithm.formatVnd(preset),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) colors.deepLavender else colors.textPrimary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Box( // Khung tóm tắt số Token tương đương và cách đọc số tiền bằng chữ
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(SpendlyShapeTokens.CardSmall)
                        .background(colors.lavenderContainer.copy(alpha = if (colors.isDark) 0.25f else 0.55f))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "Token tương đương: ${formatMockBankTokens(equivalentTokens)} Token (1 Token = 10 đ)",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.deepLavender
                        )
                        Text(
                            text = "Bằng chữ: ${FintechAlgorithm.convertNumberToWords(amountVnd)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField( // Ô nhập ghi chú nộp quỹ
                    value = noteInput,
                    onValueChange = { noteInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Ghi chú nộp quỹ") },
                    placeholder = { Text("Ví dụ: Đóng quỹ ăn trưa tháng 12") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Notes,
                            contentDescription = null,
                            tint = colors.deepLavender
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    shape = SpendlyShapeTokens.CardSmall,
                    colors = bankFieldColors()
                )
            }

            feedbackMessage?.let { (message, isSuccess) -> // Hiển thị banner phản hồi nếu có thông báo
                BankStatusBanner(message = message, isSuccess = isSuccess)
            }

            // Ma QR nhan tien
            GlassCard( // Thẻ hiển thị mã QR, các nút thao tác với QR và nút kiểm tra thanh toán
                modifier = Modifier.fillMaxWidth(),
                hazeState = hazeState,
                contentPadding = PaddingValues(18.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Quét mã bằng ứng dụng MockBank",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center
                    )

                    if (qrBitmap != null && amountVnd > 0L) { // Khi có số tiền > 0 và sinh được QR bitmap thì hiển thị mã QR và mã đơn
                        Box(
                            modifier = Modifier
                                .size(240.dp)
                                .clip(SpendlyShapeTokens.CardMedium)
                                .background(Color.White)
                                .border(1.5.dp, colors.primaryLavender.copy(alpha = 0.35f), SpendlyShapeTokens.CardMedium)
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "Mã QR nhận tiền quỹ $orderId",
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        Text(
                            text = "Mã đơn: $orderId · ${FintechAlgorithm.formatVnd(amountVnd)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.deepLavender,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else { // Khi số tiền <= 0 hoặc chưa tạo được bitmap thì hiện placeholder hướng dẫn nhập tiền
                        Box(
                            modifier = Modifier
                                .size(220.dp)
                                .clip(SpendlyShapeTokens.CardMedium)
                                .background(colors.surface.copy(alpha = 0.55f))
                                .border(1.dp, colors.divider, SpendlyShapeTokens.CardMedium),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.QrCode2,
                                    contentDescription = null,
                                    tint = colors.textMuted,
                                    modifier = Modifier.size(48.dp)
                                )
                                Text(
                                    text = "Nhập số tiền lớn hơn 0 đ để sinh mã QR",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textMuted,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    // Hang nut: Tao ma moi / Luu anh QR / Chia se QR
                    Row( // Hàng 2 nút: Tạo mã mới và Lưu ảnh QR
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SpendlyButton( // Tạo mã đơn mới và sinh QR mới
                            text = "Tạo mã mới",
                            onClick = { generateNewQrCode() },
                            modifier = Modifier.weight(1f),
                            style = SpendlyButtonStyle.SECONDARY_GLASS,
                            enabled = !isCheckingOrder,
                            leadingIcon = Icons.Rounded.Refresh,
                            hazeState = hazeState,
                            height = 44.dp
                        )
                        SpendlyButton( // Lưu ảnh QR xuống Thư viện
                            text = "Lưu ảnh QR",
                            onClick = {
                                if (qrJson.isBlank()) {
                                    feedbackMessage = "Vui lòng nhập số tiền hợp lệ trước khi lưu QR" to false
                                    return@SpendlyButton
                                }
                                scope.launch {
                                    isSavingQr = true
                                    saveFundQrToGallery(context, orderId, qrJson)
                                        .onSuccess {
                                            Toast.makeText(context, "Đã lưu ảnh QR vào Thư viện", Toast.LENGTH_SHORT).show()
                                            feedbackMessage = "Đã lưu ảnh QR vào thư viện ảnh" to true
                                        }
                                        .onFailure { err ->
                                            feedbackMessage = (err.message ?: "Không thể lưu ảnh QR") to false
                                        }
                                    isSavingQr = false
                                }
                            },
                            modifier = Modifier.weight(1f),
                            style = SpendlyButtonStyle.OUTLINED,
                            enabled = qrBitmap != null && !isSavingQr && !isSharingQr,
                            isLoading = isSavingQr,
                            leadingIcon = Icons.Rounded.Download,
                            height = 44.dp
                        )
                    }

                    SpendlyButton( // Chia sẻ ảnh QR + thông tin nộp quỹ qua Intent chia sẻ hệ thống
                        text = "Chia sẻ QR",
                        onClick = {
                            if (qrJson.isBlank()) {
                                feedbackMessage = "Vui lòng nhập số tiền hợp lệ trước khi chia sẻ QR" to false
                                return@SpendlyButton
                            }
                            scope.launch {
                                isSharingQr = true
                                createShareableFundQrUri(context, orderId, qrJson)
                                    .onSuccess { uri ->
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "image/png"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            putExtra(
                                                Intent.EXTRA_TEXT,
                                                "Quét QR để nộp ${FintechAlgorithm.formatVnd(amountVnd)} (${formatMockBankTokens(equivalentTokens)} Token) vào $storeName ($fundAccount) - Mã $orderId"
                                            )
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        runCatching {
                                            context.startActivity(Intent.createChooser(shareIntent, "Chia sẻ ảnh QR nộp quỹ"))
                                        }.onFailure { err ->
                                            feedbackMessage = (err.message ?: "Không tìm thấy ứng dụng chia sẻ") to false
                                        }
                                    }
                                    .onFailure { err ->
                                        feedbackMessage = (err.message ?: "Không thể tạo ảnh QR chia sẻ") to false
                                    }
                                isSharingQr = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        style = SpendlyButtonStyle.OUTLINED,
                        enabled = qrBitmap != null && !isSavingQr && !isSharingQr,
                        isLoading = isSharingQr,
                        leadingIcon = Icons.Rounded.Share,
                        height = 44.dp
                    )

                    if (confirmedTxId != null) { // Hiện thông báo xác nhận khi orderId đã được thanh toán và ghi nhận thành công
                        BankStatusBanner(
                            message = "Đã xác nhận nhận tiền & cộng quỹ Spendly! Mã giao dịch: $confirmedTxId",
                            isSuccess = true
                        )
                    }

                    SpendlyButton( // Kiểm tra trạng thái thanh toán của orderId trên MockBank và gọi onPaymentConfirmed nếu đã trả tiền
                        text = if (confirmedTxId != null) "Đã ghi nhận giao dịch" else "Kiểm tra đã nhận tiền",
                        onClick = {
                            if (amountVnd <= 0L) {
                                feedbackMessage = "Vui lòng nhập số tiền nộp quỹ lớn hơn 0 đ" to false
                                return@SpendlyButton
                            }
                            scope.launch {
                                isCheckingOrder = true
                                feedbackMessage = null
                                mockBankRepository.checkOrderStatus(orderId)
                                    .onSuccess { status ->
                                        if (status.paid) { // MockBank xác nhận đơn đã thanh toán
                                            val txId = status.transaction?.transactionId?.ifBlank { orderId } ?: orderId
                                            val resolvedAmount = status.transaction?.vndAmount?.takeIf { it > 0L } ?: amountVnd
                                            onPaymentConfirmed(
                                                resolvedAmount,
                                                noteInput.trim(),
                                                txId,
                                                {
                                                    isCheckingOrder = false
                                                    confirmedTxId = txId
                                                    feedbackMessage = "Đã ghi nhận nộp ${FintechAlgorithm.formatVnd(resolvedAmount)} vào quỹ nhóm!" to true
                                                    refreshFundBalance()
                                                },
                                                { errMsg ->
                                                    isCheckingOrder = false
                                                    feedbackMessage = errMsg to false
                                                }
                                            )
                                        } else { // Chưa thấy giao dịch thanh toán cho orderId này
                                            isCheckingOrder = false
                                            feedbackMessage = "Chưa ghi nhận thanh toán cho mã $orderId. Vui lòng quét QR trên app MockBank rồi kiểm tra lại." to false
                                        }
                                    }
                                    .onFailure { err ->
                                        isCheckingOrder = false
                                        feedbackMessage = (err.message ?: "Không thể kiểm tra trạng thái giao dịch") to false
                                    }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isCheckingOrder && amountVnd > 0L && confirmedTxId == null,
                        isLoading = isCheckingOrder,
                        leadingIcon = Icons.Rounded.CheckCircle
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

private suspend fun saveFundQrToGallery( // Lưu ảnh QR PNG vào Thư viện (MediaStore trên Android 10+ hoặc thư mục ảnh app trên bản cũ hơn)
    context: Context,
    orderId: String,
    qrJson: String
): Result<Uri> = withContext(Dispatchers.IO) {
    runCatching {
        val bitmap = QrImageExporter.createQrAndroidBitmap(content = qrJson, sizePx = 640)
            ?: error("Không thể tạo ảnh mã QR")
        val safeOrder = orderId.replace(Regex("[^A-Za-z0-9_-]+"), "_").ifBlank { "FUND" } // Làm sạch tên file tránh ký tự đặc biệt
        val fileName = "Spendly_${safeOrder}_${System.currentTimeMillis()}.png"

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) { // Android 10 (API 29) trở lên: ghi qua MediaStore với cơ chế IS_PENDING
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Spendly")
                    put(MediaStore.Images.Media.IS_PENDING, 1) // Ẩn/khóa tạm trong lúc ghi file
                }
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("Không thể tạo tệp ảnh trong Thư viện")
                try {
                    resolver.openOutputStream(uri)?.use { out ->
                        if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) { // Nén ảnh sang định dạng PNG chất lượng cao nhất
                            error("Không thể ghi dữ liệu ảnh PNG")
                        }
                    } ?: error("Không thể mở luồng ghi MediaStore")

                    val publishValues = ContentValues().apply {
                        put(MediaStore.Images.Media.IS_PENDING, 0) // Công bố ảnh sau khi ghi xong
                    }
                    resolver.update(uri, publishValues, null, null)
                    uri
                } catch (err: Throwable) {
                    resolver.delete(uri, null, null) // Xóa bản ghi dở dang nếu ghi thất bại
                    throw err
                }
            } else { // Android 9 trở xuống: lưu vào thư mục Pictures của app và cấp URI qua FileProvider
                val picturesDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
                    ?: File(context.filesDir, "Pictures")
                if (!picturesDir.exists()) picturesDir.mkdirs()
                val outFile = File(picturesDir, fileName)
                FileOutputStream(outFile).use { out ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                        error("Không thể ghi dữ liệu ảnh PNG")
                    }
                }
                FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    outFile
                )
            }
        } finally {
            bitmap.recycle() // Giải phóng bộ nhớ native của Bitmap sau khi dùng xong
        }
    }
}

private suspend fun createShareableFundQrUri( // Tạo file ảnh QR PNG trong thư mục cache/qr_codes và trả về FileProvider Uri để chia sẻ
    context: Context,
    orderId: String,
    qrJson: String
): Result<Uri> = withContext(Dispatchers.IO) {
    runCatching {
        val bitmap = QrImageExporter.createQrAndroidBitmap(content = qrJson, sizePx = 640)
            ?: error("Không thể tạo ảnh mã QR")
        val safeOrder = orderId.replace(Regex("[^A-Za-z0-9_-]+"), "_").ifBlank { "FUND" }
        try {
            val qrCacheDir = File(context.cacheDir, "qr_codes").apply {
                if (!exists()) mkdirs()
            }
            val qrFile = File(qrCacheDir, "spendly_fund_${safeOrder}.png")
            FileOutputStream(qrFile).use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                    error("Không thể tạo tệp ảnh QR tạm")
                }
            }
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                qrFile
            )
        } finally {
            bitmap.recycle() // Giải phóng bộ nhớ native của Bitmap
        }
    }
}
