package com.cosninja.darts.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isUnspecified
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.Button as TvButton
import androidx.tv.material3.ButtonDefaults as TvButtonDefaults
import androidx.tv.material3.OutlinedButton as TvOutlinedButton
import androidx.tv.material3.OutlinedButtonDefaults as TvOutlinedButtonDefaults
import com.cosninja.darts.ui.theme.CrimsonBright
import com.cosninja.darts.ui.theme.CrimsonPrimary
import com.cosninja.darts.ui.theme.DojoBorder
import com.cosninja.darts.ui.theme.GoldAccent
import com.cosninja.darts.ui.theme.TextPrimary

/**
 * Adaptive auto-shrinking text component that prevents horizontal clipping or awkward wrapping
 * across phone, tablet, and TV viewports while preserving ellipsis as a clean fallback.
 */
@Composable
fun AdaptiveText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = LocalTextStyle.current,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    maxLines: Int = 1,
    minFontSize: TextUnit = 10.sp,
    stepFactor: Float = 0.9f
) {
    val baseSize = if (style.fontSize.isUnspecified) 14.sp else style.fontSize
    var currentSize by remember(text, baseSize, maxLines) { mutableStateOf(baseSize) }
    var readyToDraw by remember(text, baseSize, maxLines) { mutableStateOf(false) }

    val resolvedStyle = style.copy(
        fontSize = currentSize,
        lineHeight = if (style.lineHeight.isUnspecified) {
            TextUnit.Unspecified
        } else {
            (currentSize.value * 1.25f).sp
        },
        fontWeight = fontWeight ?: style.fontWeight
    )

    Text(
        text = text,
        color = color,
        style = resolvedStyle,
        textAlign = textAlign,
        maxLines = maxLines,
        softWrap = maxLines > 1,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { result ->
            val overflowed = result.didOverflowWidth || result.didOverflowHeight
            if (overflowed && currentSize.value * stepFactor >= minFontSize.value) {
                currentSize = (currentSize.value * stepFactor).sp
            } else {
                readyToDraw = true
            }
        },
        modifier = modifier.drawWithContent {
            if (readyToDraw) {
                drawContent()
            }
        }
    )
}

/**
 * Uniform-height primary button for mobile/tablet UI with auto-scaled single-line label.
 */
@Composable
fun AutoButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    height: Dp = 52.dp,
    colors: ButtonColors = ButtonDefaults.buttonColors(
        containerColor = CrimsonPrimary,
        contentColor = TextPrimary
    )
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        colors = colors,
        shape = RoundedCornerShape(14.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        modifier = modifier.height(height)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        AdaptiveText(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            minFontSize = 11.sp
        )
    }
}

/**
 * Uniform-height secondary outlined button for mobile/tablet UI with auto-scaled single-line label.
 */
@Composable
fun AutoOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    height: Dp = 52.dp,
    borderColor: Color = DojoBorder,
    contentColor: Color = TextPrimary
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.5.dp, borderColor),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = contentColor),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        modifier = modifier.height(height)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        AdaptiveText(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor,
            maxLines = 1,
            minFontSize = 11.sp
        )
    }
}

/**
 * Uniform-height Compose for TV primary button with clear D-pad focus border and adaptive label.
 */
@Composable
fun TvAutoButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    height: Dp = 50.dp,
    containerColor: Color = CrimsonPrimary,
    focusedContainerColor: Color = CrimsonBright
) {
    TvButton(
        onClick = onClick,
        enabled = enabled,
        colors = TvButtonDefaults.colors(
            containerColor = containerColor,
            contentColor = TextPrimary,
            focusedContainerColor = focusedContainerColor,
            focusedContentColor = TextPrimary
        ),
        border = TvButtonDefaults.border(
            focusedBorder = Border(
                border = BorderStroke(2.5.dp, GoldAccent),
                shape = RoundedCornerShape(999.dp)
            )
        ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
        modifier = modifier
            .focusProperties { canFocus = enabled }
            .height(height)
    ) {
        TvButtonLabelRow(text = text, icon = icon)
    }
}

/**
 * Uniform-height Compose for TV outlined button with D-pad focus border and adaptive label.
 */
@Composable
fun TvAutoOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selected: Boolean = false,
    icon: ImageVector? = null,
    height: Dp = 50.dp
) {
    val activeBorder = if (selected) GoldAccent else DojoBorder
    TvOutlinedButton(
        onClick = onClick,
        enabled = enabled,
        border = TvOutlinedButtonDefaults.border(
            border = Border(
                border = BorderStroke(if (selected) 2.dp else 1.2.dp, activeBorder),
                shape = RoundedCornerShape(999.dp)
            ),
            focusedBorder = Border(
                border = BorderStroke(2.5.dp, GoldAccent),
                shape = RoundedCornerShape(999.dp)
            )
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        modifier = modifier
            .focusProperties { canFocus = enabled }
            .height(height)
    ) {
        TvButtonLabelRow(text = text, icon = icon)
    }
}

@Composable
private fun RowScope.TvButtonLabelRow(
    text: String,
    icon: ImageVector?
) {
    if (icon != null) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
    }
    AdaptiveText(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        minFontSize = 11.sp
    )
}
