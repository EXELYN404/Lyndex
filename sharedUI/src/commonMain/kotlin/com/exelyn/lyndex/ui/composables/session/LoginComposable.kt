package com.exelyn.lyndex.ui.composables.session

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.exelyn.lyndex.ui.composables.states.LoadingComposable
import com.exelyn.lyndex.ui.navigation.AppNavigator
import dev.zacsweers.metrox.viewmodel.metroViewModel
import lyndex.app.generated.resources.Res
import lyndex.app.generated.resources.close
import lyndex.app.generated.resources.error
import lyndex.app.generated.resources.lyndex_logo_black_xxl
import lyndex.app.generated.resources.lyndex_logo_white_xxl
import lyndex.app.generated.resources.ok
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

@Composable
fun LoginComposable(
    isCloseable: Boolean = false,
    navController: AppNavigator,
    viewModel: LoginViewModel = metroViewModel(key = "LoginViewModel")
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    fun submit() {
        keyboardController?.hide()
        focusManager.clearFocus()
        viewModel.submit()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (isCloseable) {
                Box(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                    IconButton(
                        onClick = {
                            viewModel.cancelAuth()
                            navController.popBackStack()
                        },
                        modifier = Modifier.clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(
                            imageVector = vectorResource(Res.drawable.close),
                            contentDescription = "",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            } else {
                Spacer(Modifier.height(48.dp))
            }

            Image(
                modifier = Modifier.size(96.dp).clip(CircleShape),
                painter = painterResource(
                    if (dark) Res.drawable.lyndex_logo_black_xxl
                    else Res.drawable.lyndex_logo_white_xxl
                ),
                contentDescription = null
            )

            Spacer(Modifier.height(16.dp))

            Text(
                text = "Lyndex",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "One account. One network.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(32.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(MaterialTheme.colorScheme.background)
                    .padding(20.dp)
            ) {
                Text(
                    text = if (viewModel.isRegister) "Create your account" else "Sign in",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (viewModel.isRegister) {
                        "Your username is unique across Lyndex."
                    } else {
                        "Use the email and password for your Lyndex account."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.height(20.dp))

                if (viewModel.isRegister) {
                    LyndexField(
                        value = viewModel.username,
                        onValueChange = viewModel::updateUsername,
                        label = "Username",
                        hint = "lowercase, 3-30 characters"
                    )
                    Spacer(Modifier.height(12.dp))
                    LyndexField(
                        value = viewModel.displayName,
                        onValueChange = viewModel::updateDisplayName,
                        label = "Display name",
                        hint = "How your name appears"
                    )
                    Spacer(Modifier.height(12.dp))
                }

                LyndexField(
                    value = viewModel.email,
                    onValueChange = viewModel::updateEmail,
                    label = "Email",
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next
                )
                Spacer(Modifier.height(12.dp))
                LyndexField(
                    value = viewModel.password,
                    onValueChange = viewModel::updatePassword,
                    label = "Password",
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                    isPassword = true,
                    onDone = { submit() }
                )

                Spacer(Modifier.height(20.dp))

                Button(
                    onClick = { submit() },
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    shape = RoundedCornerShape(16.dp),
                    enabled = viewModel.canSubmit,
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    if (viewModel.isLoading) {
                        LoadingComposable(
                            modifier = Modifier.size(22.dp),
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text(
                            text = if (viewModel.isRegister) "Create account" else "Sign in",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                TextButton(
                    onClick = viewModel::toggleMode,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !viewModel.isLoading
                ) {
                    Text(
                        text = if (viewModel.isRegister) {
                            "I already have an account"
                        } else {
                            "Create a new Lyndex account"
                        },
                        textAlign = TextAlign.Center
                    )
                }

                if (viewModel.isRegister) {
                    Text(
                        text = "By creating an account you agree to the Lyndex community rules.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    viewModel.error?.let {
        AlertDialog(
            title = { Text(text = stringResource(Res.string.error)) },
            text = { Text(text = it) },
            onDismissRequest = { viewModel.error = null },
            confirmButton = {
                TextButton(onClick = { viewModel.error = null }) {
                    Text(stringResource(Res.string.ok))
                }
            })
    }
}

@Composable
private fun LyndexField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    hint: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    isPassword: Boolean = false,
    onDone: (() -> Unit)? = null
) {
    Column(Modifier.fillMaxWidth()) {
        TextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            placeholder = if (hint != null) {
                { Text(hint) }
            } else {
                null
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            visualTransformation = if (isPassword) {
                PasswordVisualTransformation()
            } else {
                androidx.compose.ui.text.input.VisualTransformation.None
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = keyboardType,
                imeAction = imeAction
            ),
            keyboardActions = KeyboardActions(
                onDone = { onDone?.invoke() }
            ),
            colors = TextFieldDefaults.colors(
                unfocusedIndicatorColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
            )
        )
    }
}
