package com.oryn.app.shared.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.oryn.app.core.theme.OrynBrandColors

/**
 * Rounded ivory text field styled after Stitch onboarding and auth inputs.
 */
@Composable
fun OrynTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    supportingText: String? = null,
    isError: Boolean = false,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 5,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = OrynBrandColors.EspressoText,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                if (placeholder.isNotEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = OrynBrandColors.MutedBrown.copy(alpha = 0.7f)
                    )
                }
            },
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            singleLine = singleLine,
            maxLines = maxLines,
            isError = isError,
            visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = OrynBrandColors.ButtonBrown,
                unfocusedBorderColor = OrynBrandColors.OutlineWarm,
                errorBorderColor = OrynBrandColors.ErrorCrimson,
                focusedContainerColor = OrynBrandColors.PureWhite,
                unfocusedContainerColor = OrynBrandColors.PureWhite,
                focusedTextColor = OrynBrandColors.EspressoText,
                unfocusedTextColor = OrynBrandColors.EspressoText,
                cursorColor = OrynBrandColors.ButtonBrown
            ),
            modifier = Modifier.fillMaxWidth()
        )
        if (!supportingText.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = supportingText,
                style = MaterialTheme.typography.bodySmall,
                color = if (isError) OrynBrandColors.ErrorCrimson else OrynBrandColors.MutedBrown
            )
        }
    }
}

/**
 * Six-digit verification code input boxes matching the Stitch SMS / recovery screens.
 */
@Composable
fun OrynOtpCodeRow(
    code: String,
    onCodeChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    length: Int = 6,
    isError: Boolean = false
) {
    BasicTextField(
        value = code.filter(Char::isDigit).take(length),
        onValueChange = { raw -> onCodeChange(raw.filter(Char::isDigit).take(length)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        cursorBrush = SolidColor(OrynBrandColors.ButtonBrown),
        decorationBox = {
            Row(
                modifier = modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                repeat(length) { index ->
                    val char = code.getOrNull(index)?.toString().orEmpty()
                    val isFocused = index == code.length.coerceAtMost(length - 1)
                    Surface(
                        modifier = Modifier.size(width = 46.dp, height = 56.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = OrynBrandColors.PureWhite,
                        border = BorderStroke(
                            width = if (isFocused) 2.dp else 1.dp,
                            color = when {
                                isError -> OrynBrandColors.ErrorCrimson
                                isFocused -> OrynBrandColors.ButtonBrown
                                else -> OrynBrandColors.OutlineWarm
                            }
                        )
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = char,
                                style = MaterialTheme.typography.headlineSmall,
                                color = OrynBrandColors.EspressoText,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    )
}
