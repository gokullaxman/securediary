package com.example.securediary.ui.security

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.securediary.data.security.BiometricAuthHelper
import com.example.securediary.data.security.BiometricStatus
import com.example.securediary.ui.security.components.NumericKeypad
import com.example.securediary.ui.security.components.PinIndicatorDots

@Composable
fun LockScreen(
    viewModel: SecurityViewModel,
    biometricAuthHelper: BiometricAuthHelper,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context as? FragmentActivity

    // Check biometric hardware availability
    LaunchedEffect(Unit) {
        val bioStatus = biometricAuthHelper.checkBiometricStatus(context)
        val isBioAvailable = (bioStatus == BiometricStatus.AVAILABLE)
        viewModel.updateBiometricAvailability(isBioAvailable)

        // Automatically prompt for biometrics on screen entry if enabled
        if (isBioAvailable && uiState.isBiometricEnabled && activity != null && uiState.lockoutRemainingSeconds == 0L) {
            biometricAuthHelper.authenticate(
                activity = activity,
                onSuccess = { viewModel.onBiometricAuthSuccess() },
                onError = { _, _ -> },
                onFailed = {}
            )
        }
    }

    val isKeypadEnabled = uiState.lockoutRemainingSeconds == 0L

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 28.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Diary Locked",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(38.dp)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "SecureDiary Locked",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Enter your 4-digit master PIN",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // PIN Dots & Lockout / Error Message
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                PinIndicatorDots(
                    pinLength = uiState.pinLength,
                    enteredCount = uiState.enteredPin.length,
                    isError = uiState.errorMessage != null
                )

                Spacer(modifier = Modifier.height(16.dp))

                AnimatedVisibility(
                    visible = uiState.lockoutRemainingSeconds > 0,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.errorContainer)
                            .padding(vertical = 8.dp, horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Locked out. Try again in ${uiState.lockoutRemainingSeconds}s",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }

                AnimatedVisibility(
                    visible = uiState.errorMessage != null && uiState.lockoutRemainingSeconds == 0L,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Text(
                        text = uiState.errorMessage ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Numeric Keypad
            NumericKeypad(
                enabled = isKeypadEnabled,
                showBiometricButton = uiState.isBiometricAvailable && uiState.isBiometricEnabled,
                onDigitClick = { viewModel.onDigitEntered(it) },
                onDeleteClick = { viewModel.onDeleteDigit() },
                onBiometricClick = {
                    if (activity != null) {
                        biometricAuthHelper.authenticate(
                            activity = activity,
                            onSuccess = { viewModel.onBiometricAuthSuccess() },
                            onError = { _, _ -> },
                            onFailed = {}
                        )
                    }
                }
            )

            // Bottom space
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
