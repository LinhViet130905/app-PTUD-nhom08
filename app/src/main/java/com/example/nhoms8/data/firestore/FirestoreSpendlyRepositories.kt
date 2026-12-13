package com.example.nhoms8.data // Khai báo package tầng data chứa các repository dữ liệu/xác thực

import com.google.firebase.FirebaseNetworkException // Ngoại lệ khi mất kết nối mạng trong thao tác Firebase
import com.google.firebase.auth.FirebaseAuth // Entry point chính của Firebase Authentication
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException // Lỗi sai thông tin xác thực hoặc định dạng email/mật khẩu không hợp lệ
import com.google.firebase.auth.FirebaseAuthInvalidUserException // Lỗi tài khoản không tồn tại, bị vô hiệu hóa hoặc bị xóa
import com.google.firebase.auth.FirebaseAuthUserCollisionException // Lỗi email/tài khoản đã tồn tại khi đăng ký mới
import com.google.firebase.auth.FirebaseAuthWeakPasswordException // Lỗi mật khẩu yếu (ví dụ < 6 ký tự)
import com.google.firebase.auth.FirebaseUser // Đại diện người dùng Firebase đang xác thực
import com.google.firebase.auth.UserProfileChangeRequest // Dùng để cập nhật thông tin hồ sơ như displayName trên FirebaseUser
import kotlinx.coroutines.suspendCancellableCoroutine // Cầu nối callback của Firebase Task sang suspend function có hỗ trợ hủy coroutine
import kotlin.coroutines.resume // Hàm hoàn tất coroutine và trả về kết quả[cite: 17]

/**
 * Kết quả trả về của các thao tác xác thực Firebase
 */
sealed class AuthResult { // Kiểu kết quả đóng kín cho các hàm auth
    data class Success(val user: FirebaseUser?, val message: String) : AuthResult() // Trường hợp thành công kèm user (nếu có) và thông báo
    data class Error(val message: String) : AuthResult() // Trường hợp lỗi kèm thông báo tiếng Việt
}

/**
 * Kho xử lý Xác thực Firebase Authentication (FirebaseAuthRepository)
 * Phụ trách bởi Kỹ sư Dữ liệu & Trưởng nhóm (Lê Văn Hùng) - Nhóm 08
 */
class FirebaseAuthRepository( // Nhận FirebaseAuth qua constructor (mặc định lấy getInstance(), an toàn nếu chưa init trong Preview)
    private val auth: FirebaseAuth? = try {
        FirebaseAuth.getInstance()
    } catch (_: Throwable) {
        null
    }
) {

    /**
     * Chuẩn hóa email: Nếu người dùng nhập số điện thoại hoặc username,
     * tự động chuyển đổi thành email hợp lệ theo định dạng domain SpendTogether.
     */
    private fun normalizeEmail(input: String): String { // Xóa khoảng trắng; nếu chưa có '@' thì gắn hậu tố @spendtogether.com
        val trimmed = input.trim().replace(" ", "")
        return if (trimmed.contains("@")) {
            trimmed
        } else {
            // Chuyển số điện thoại thành email nội bộ SpendTogether
            "$trimmed@spendtogether.com"
        }
    }

    /**
     * Lấy người dùng Firebase hiện tại đã đăng nhập
     */
    fun getCurrentUser(): FirebaseUser? = auth?.currentUser // Trả về FirebaseUser hiện tại hoặc null nếu chưa đăng nhập / auth null

    /**
     * Kiểm tra trạng thái đã đăng nhập
     */
    fun isUserLoggedIn(): Boolean = auth?.currentUser != null // Trả về true nếu đã có phiên người dùng hiện tại

    /**
     * Đăng ký tài khoản mới bằng Email/Mật khẩu
     */
    suspend fun signUp(
        emailOrPhone: String,
        password: String,
        displayName: String
    ): AuthResult = suspendCancellableCoroutine { continuation ->
        val currentAuth = auth ?: run { // Nếu FirebaseAuth chưa sẵn sàng (ví dụ Compose Preview) thì trả Error ngay
            continuation.resume(AuthResult.Error("Firebase Auth chưa khởi tạo trong môi trường Preview"))
            return@suspendCancellableCoroutine
        }

        val email = normalizeEmail(emailOrPhone) // Chuẩn hóa email/SĐT/username thành địa chỉ email

        if (password.length < 6) { // Kiểm tra độ dài mật khẩu tối thiểu 6 ký tự theo yêu cầu Firebase Auth
            continuation.resume(AuthResult.Error("Mật khẩu phải có tối thiểu 6 ký tự"))
            return@suspendCancellableCoroutine
        }

        currentAuth.createUserWithEmailAndPassword(email, password) // Tạo tài khoản mới trên Firebase Auth
            .addOnSuccessListener { authResult ->
                val user = authResult.user
                if (user != null) {
                    // Cập nhật họ tên hiển thị cho User Profile
                    val profileUpdate = UserProfileChangeRequest.Builder()
                        .setDisplayName(displayName)
                        .build()

                    user.updateProfile(profileUpdate).addOnCompleteListener { // Chờ cập nhật displayName xong mới resume Success
                        continuation.resume(
                            AuthResult.Success(user, "Đăng ký tài khoản Firebase thành công!")
                        )
                    }
                } else {
                    continuation.resume(AuthResult.Error("Không tìm thấy thông tin tài khoản vừa tạo"))
                }
            }
            .addOnFailureListener { exception -> // Ánh xạ lỗi Firebase sang thông báo dễ hiểu và trả về Error
                val friendlyMessage = mapFirebaseException(exception)
                continuation.resume(AuthResult.Error(friendlyMessage))
            }
    }

    /**
     * Đăng nhập bằng Email/Mật khẩu
     */
    suspend fun signIn(
        emailOrPhone: String,
        password: String
    ): AuthResult = suspendCancellableCoroutine { continuation ->
        val currentAuth = auth ?: run { // Xử lý an toàn khi auth chưa khởi tạo
            continuation.resume(AuthResult.Error("Firebase Auth chưa khởi tạo trong môi trường Preview"))
            return@suspendCancellableCoroutine
        }

        val email = normalizeEmail(emailOrPhone) // Chuẩn hóa định danh đầu vào thành email

        if (email.isBlank() || password.isBlank()) { // Chặn sớm nếu thiếu tài khoản hoặc mật khẩu
            continuation.resume(AuthResult.Error("Vui lòng nhập đầy đủ tài khoản và mật khẩu"))
            return@suspendCancellableCoroutine
        }

        currentAuth.signInWithEmailAndPassword(email, password) // Thực hiện đăng nhập với Firebase Auth
            .addOnSuccessListener { authResult ->
                val user = authResult.user
                if (user != null) {
                    continuation.resume(
                        AuthResult.Success(user, "Đăng nhập thành công qua Firebase!")
                    )
                } else {
                    continuation.resume(AuthResult.Error("Không tìm thấy phiên đăng nhập"))
                }
            }
            .addOnFailureListener { exception ->
                val friendlyMessage = mapFirebaseException(exception)
                continuation.resume(AuthResult.Error(friendlyMessage))
            }
    }

    /**
     * Quên mật khẩu: Gửi email khôi phục mật khẩu
     */
    suspend fun sendPasswordReset(emailOrPhone: String): AuthResult =
        suspendCancellableCoroutine { continuation ->
            val currentAuth = auth ?: run {
                continuation.resume(AuthResult.Error("Firebase Auth chưa khởi tạo trong môi trường Preview"))
                return@suspendCancellableCoroutine
            }

            if (emailOrPhone.isBlank()) { // Kiểm tra input rỗng trước khi gọi Firebase
                continuation.resume(AuthResult.Error("Vui lòng nhập email hoặc số điện thoại để khôi phục mật khẩu"))
                return@suspendCancellableCoroutine
            }

            val email = normalizeEmail(emailOrPhone)
            currentAuth.sendPasswordResetEmail(email) // Gửi email đặt lại mật khẩu qua Firebase Auth
                .addOnSuccessListener {
                    continuation.resume(
                        AuthResult.Success(
                            currentAuth.currentUser,
                            "Đã gửi liên kết khôi phục mật khẩu đến $email"
                        )
                    )
                }
                .addOnFailureListener { exception ->
                    val friendlyMessage = mapFirebaseException(exception)
                    continuation.resume(AuthResult.Error(friendlyMessage))
                }
        }

    /**
     * Cập nhật tên hiển thị (displayName) trên Firebase Auth cho tài khoản hiện tại.
     */
    suspend fun updateDisplayName(displayName: String): AuthResult =
        suspendCancellableCoroutine { continuation ->
            val trimmed = displayName.trim()
            if (trimmed.isEmpty()) { // Không cho phép tên hiển thị rỗng
                continuation.resume(AuthResult.Error("Họ và tên không được để trống"))
                return@suspendCancellableCoroutine
            }

            val currentAuth = auth ?: run { // Fallback thành công cục bộ khi chưa có FirebaseAuth
                continuation.resume(AuthResult.Success(null, "Đã cập nhật tên hiển thị cục bộ"))
                return@suspendCancellableCoroutine
            }

            val user = currentAuth.currentUser ?: run { // Yêu cầu người dùng phải đang đăng nhập
                continuation.resume(AuthResult.Error("Bạn chưa đăng nhập tài khoản"))
                return@suspendCancellableCoroutine
            }

            val profileUpdate = UserProfileChangeRequest.Builder()
                .setDisplayName(trimmed)
                .build()

            user.updateProfile(profileUpdate) // Cập nhật displayName lên FirebaseUser
                .addOnSuccessListener {
                    if (continuation.isActive) { // Chỉ resume nếu coroutine chưa bị hủy
                        continuation.resume(
                            AuthResult.Success(user, "Đã cập nhật tên hiển thị tài khoản")
                        )
                    }
                }
                .addOnFailureListener { exception ->
                    if (continuation.isActive) {
                        continuation.resume(AuthResult.Error(mapFirebaseException(exception)))
                    }
                }
        }

    /**
     * Đăng xuất khỏi Firebase
     */
    fun signOut() {
        auth?.signOut() // Đăng xuất phiên hiện tại nếu auth tồn tại
    }

    /**
     * Chuyển đổi mã lỗi Firebase thành thông báo tiếng Việt dễ hiểu
     */
    private fun mapFirebaseException(e: Exception): String { // Phân loại các exception phổ biến của Firebase Auth/Network
        return when (e) {
            is FirebaseAuthWeakPasswordException ->
                "Mật khẩu quá yếu! Vui lòng chọn mật khẩu từ 6 ký tự trở lên."
            is FirebaseAuthInvalidCredentialsException ->
                "Thông tin đăng nhập không chính xác hoặc email sai định dạng."
            is FirebaseAuthUserCollisionException ->
                "Tài khoản email này đã được đăng ký trước đó. Vui lòng đăng nhập."
            is FirebaseAuthInvalidUserException ->
                "Tài khoản không tồn tại hoặc đã bị khóa."
            is FirebaseNetworkException ->
                "Không có kết nối mạng. Vui lòng kiểm tra Wi-Fi / 4G của bạn."
            else ->
                e.localizedMessage ?: "Đã xảy ra lỗi trong quá trình xác thực."
        }
    }
}