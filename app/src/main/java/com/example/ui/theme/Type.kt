package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val PlusJakartaSans = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val NotoNastaliqUrdu = FontFamily(
    Font(R.font.noto_nastaliq_urdu, FontWeight.Normal),
    Font(R.font.noto_nastaliq_urdu, FontWeight.Medium),
    Font(R.font.noto_nastaliq_urdu_bold, FontWeight.SemiBold),
    Font(R.font.noto_nastaliq_urdu_bold, FontWeight.Bold)
)

private val UrduPlatformStyle = PlatformTextStyle(includeFontPadding = true)

fun buildAppTypography(isUrdu: Boolean): Typography {
    if (isUrdu) {
        return Typography(
            displaySmall = TextStyle(
                fontFamily = NotoNastaliqUrdu,
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp,
                lineHeight = 50.sp,
                letterSpacing = 0.sp,
                platformStyle = UrduPlatformStyle
            ),
            headlineMedium = TextStyle(
                fontFamily = NotoNastaliqUrdu,
                fontWeight = FontWeight.Bold,
                fontSize = 21.sp,
                lineHeight = 42.sp,
                letterSpacing = 0.sp,
                platformStyle = UrduPlatformStyle
            ),
            headlineSmall = TextStyle(
                fontFamily = NotoNastaliqUrdu,
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
                lineHeight = 36.sp,
                letterSpacing = 0.sp,
                platformStyle = UrduPlatformStyle
            ),
            titleLarge = TextStyle(
                fontFamily = NotoNastaliqUrdu,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                lineHeight = 32.sp,
                letterSpacing = 0.sp,
                platformStyle = UrduPlatformStyle
            ),
            titleMedium = TextStyle(
                fontFamily = NotoNastaliqUrdu,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                lineHeight = 28.sp,
                letterSpacing = 0.sp,
                platformStyle = UrduPlatformStyle
            ),
            bodyLarge = TextStyle(
                fontFamily = NotoNastaliqUrdu,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
                lineHeight = 28.sp,
                letterSpacing = 0.sp,
                platformStyle = UrduPlatformStyle
            ),
            bodyMedium = TextStyle(
                fontFamily = NotoNastaliqUrdu,
                fontWeight = FontWeight.Normal,
                fontSize = 12.5.sp,
                lineHeight = 25.sp,
                letterSpacing = 0.sp,
                platformStyle = UrduPlatformStyle
            ),
            labelLarge = TextStyle(
                fontFamily = NotoNastaliqUrdu,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                lineHeight = 24.sp,
                letterSpacing = 0.sp,
                platformStyle = UrduPlatformStyle
            ),
            labelMedium = TextStyle(
                fontFamily = NotoNastaliqUrdu,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                lineHeight = 22.sp,
                letterSpacing = 0.sp,
                platformStyle = UrduPlatformStyle
            ),
            labelSmall = TextStyle(
                fontFamily = NotoNastaliqUrdu,
                fontWeight = FontWeight.Medium,
                fontSize = 10.sp,
                lineHeight = 20.sp,
                letterSpacing = 0.sp,
                platformStyle = UrduPlatformStyle
            )
        )
    }

    return Typography(
        displaySmall = TextStyle(
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.Bold,
            fontSize = 30.sp,
            lineHeight = 38.sp,
            letterSpacing = (-0.5).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            lineHeight = 32.sp,
            letterSpacing = (-0.25).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.SemiBold,
            fontSize = 20.sp,
            lineHeight = 28.sp
        ),
        titleLarge = TextStyle(
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.SemiBold,
            fontSize = 18.sp,
            lineHeight = 24.sp
        ),
        titleMedium = TextStyle(
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            lineHeight = 22.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = 22.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            lineHeight = 20.sp
        ),
        labelLarge = TextStyle(
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            lineHeight = 18.sp
        ),
        labelMedium = TextStyle(
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 16.sp
        ),
        labelSmall = TextStyle(
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.Medium,
            fontSize = 10.sp,
            lineHeight = 14.sp
        )
    )
}
