package com.objectvocab.app.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.objectvocab.app.ui.theme.BrandPrimary
import com.objectvocab.app.ui.theme.BrandSecondary
import com.objectvocab.app.ui.theme.DifficultyEasyColor
import com.objectvocab.app.ui.theme.DifficultyHardColor
import com.objectvocab.app.ui.theme.DifficultyNormalColor
import com.objectvocab.app.utils.AuthValidator
import com.objectvocab.app.utils.PasswordStrength
import com.objectvocab.app.viewmodel.AuthViewModel

@Composable
fun RegisterScreen(
    viewModel: AuthViewModel,
    onNavigateBackToLogin: () -> Unit,
    onNavigateToMain: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val focusManager = LocalFocusManager.current

    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var confirmPasswordVisible by rememberSaveable { mutableStateOf(false) }

    var nameError by remember { mutableStateOf<String?>(null) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var confirmPasswordError by remember { mutableStateOf<String?>(null) }

    val passwordStrength = remember(password) {
        AuthValidator.evaluatePasswordStrength(password)
    }

    LaunchedEffect(uiState.currentUser) {
        if (uiState.currentUser != null) {
            onNavigateToMain()
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessages()
        }
    }

    if (uiState.registerSuccess) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Xác thực email của bạn") },
            text = {
                Text(
                    "Đăng ký thành công! Chúng tôi đã gửi một liên kết xác thực tới ${email.trim().lowercase()}.\n\n" +
                        "Vui lòng mở hộp thư (kiểm tra cả mục Spam) và nhấn vào liên kết đó trước khi đăng nhập."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.consumeRegisterSuccess()
                        viewModel.clearMessages()
                        onNavigateBackToLogin()
                    }
                ) {
                    Text("Về đăng nhập")
                }
            }
        )
    }

    fun submitRegister() {
        val trimmedName = name.trim()
        val trimmedEmail = email.trim().lowercase()

        nameError = AuthValidator.validateName(trimmedName)
        emailError = AuthValidator.validateEmail(trimmedEmail)
        passwordError = AuthValidator.validatePassword(password)
        confirmPasswordError = AuthValidator.validateConfirmPassword(password, confirmPassword)

        if (nameError == null && emailError == null && passwordError == null && confirmPasswordError == null) {
            focusManager.clearFocus()
            viewModel.signUp(trimmedEmail, password, trimmedName)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            BrandPrimary,
                            BrandSecondary,
                            MaterialTheme.colorScheme.background
                        ),
                        startY = 0f,
                        endY = 820f
                    )
                )
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 12.dp)
            ) {
                IconButton(
                    onClick = {
                        focusManager.clearFocus()
                        onNavigateBackToLogin()
                    },
                    modifier = Modifier.offset(x = (-12).dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Quay lại",
                        tint = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Tạo tài khoản",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Bắt đầu hành trình học từ vựng tiếng Anh mỗi ngày.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.88f)
                )

                Spacer(modifier = Modifier.height(22.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp)
                    ) {
                        AuthLabeledInputField(
                            label = "HỌ VÀ TÊN",
                            value = name,
                            onValueChange = {
                                name = it
                                nameError = null
                            },
                            placeholder = "Nhập họ và tên của bạn",
                            leadingIcon = Icons.Outlined.Person,
                            errorText = nameError,
                            enabled = !uiState.isLoading,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        AuthLabeledInputField(
                            label = "EMAIL",
                            value = email,
                            onValueChange = {
                                email = it
                                emailError = null
                            },
                            placeholder = "Nhập địa chỉ email",
                            leadingIcon = Icons.Outlined.Email,
                            errorText = emailError,
                            enabled = !uiState.isLoading,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Next
                            )
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        AuthLabeledInputField(
                            label = "MẬT KHẨU",
                            value = password,
                            onValueChange = {
                                password = it
                                passwordError = null
                            },
                            placeholder = "Tối thiểu 8 ký tự, chữ thường, số, ký tự đặc biệt",
                            leadingIcon = Icons.Outlined.Lock,
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        imageVector = if (passwordVisible) {
                                            Icons.Outlined.VisibilityOff
                                        } else {
                                            Icons.Outlined.Visibility
                                        },
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            visualTransformation = if (passwordVisible) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            errorText = passwordError,
                            enabled = !uiState.isLoading,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Next
                            )
                        )

                        if (passwordStrength != PasswordStrength.NONE) {
                            val strengthColor = when (passwordStrength) {
                                PasswordStrength.WEAK -> DifficultyHardColor
                                PasswordStrength.MEDIUM -> DifficultyNormalColor
                                PasswordStrength.STRONG -> DifficultyEasyColor
                                PasswordStrength.NONE -> MaterialTheme.colorScheme.outline
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LinearProgressIndicator(
                                    progress = { passwordStrength.progress },
                                    color = strengthColor,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                )
                                Text(
                                    text = passwordStrength.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = strengthColor,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        AuthLabeledInputField(
                            label = "NHẬP LẠI MẬT KHẨU",
                            value = confirmPassword,
                            onValueChange = {
                                confirmPassword = it
                                confirmPasswordError = null
                            },
                            placeholder = "Nhập lại mật khẩu vừa tạo",
                            leadingIcon = Icons.Outlined.Lock,
                            trailingIcon = {
                                IconButton(onClick = { confirmPasswordVisible = !confirmPasswordVisible }) {
                                    Icon(
                                        imageVector = if (confirmPasswordVisible) {
                                            Icons.Outlined.VisibilityOff
                                        } else {
                                            Icons.Outlined.Visibility
                                        },
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            visualTransformation = if (confirmPasswordVisible) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            errorText = confirmPasswordError,
                            enabled = !uiState.isLoading,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = { submitRegister() })
                        )

                        Spacer(modifier = Modifier.height(22.dp))

                        AuthPrimaryButton(
                            text = "Đăng ký tài khoản",
                            onClick = { submitRegister() },
                            isLoading = uiState.isLoading
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Đã có tài khoản? ",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Đăng nhập",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    focusManager.clearFocus()
                                    onNavigateBackToLogin()
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
