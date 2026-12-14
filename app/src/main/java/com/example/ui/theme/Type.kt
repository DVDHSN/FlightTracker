package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val MonaSansFontFamily = FontFamily(
    Font(R.font.mona_sans, FontWeight.Medium),
    Font(R.font.mona_sans, FontWeight.SemiBold),
    Font(R.font.mona_sans, FontWeight.Bold)
)

val CommissionerFontFamily = FontFamily(
    Font(R.font.commissioner, FontWeight.Normal),
    Font(R.font.commissioner, FontWeight.Medium),
    Font(R.font.commissioner, FontWeight.SemiBold),
    Font(R.font.commissioner, FontWeight.Bold)
)

val RedHatMonoFontFamily = FontFamily(
    Font(R.font.red_hat_mono, FontWeight.Medium),
    Font(R.font.red_hat_mono, FontWeight.SemiBold)
)

object SkyTraceMonoStyles {
    val MonoLarge = TextStyle(
        fontFamily = RedHatMonoFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp,
        fontFeatureSettings = "tnum"
    )
    val MonoMedium = TextStyle(
        fontFamily = RedHatMonoFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum"
    )
    val MonoSmall = TextStyle(
        fontFamily = RedHatMonoFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp,
        fontFeatureSettings = "tnum"
    )
}

val SkyTraceTypography = Typography(
    // display-lg-mobile: 28px / 34px / -0.4px / 700
    displaySmall = TextStyle(
        fontFamily = MonaSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.4).sp
    ),
    // headline-lg: 24px / 30px / -0.25px / 600
    headlineLarge = TextStyle(
        fontFamily = MonaSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.25).sp
    ),
    // headline-md: 20px / 26px / -0.2px / 600
    headlineMedium = TextStyle(
        fontFamily = MonaSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp
    ),
    // title-lg: 18px / 24px / 0px / 600
    titleLarge = TextStyle(
        fontFamily = MonaSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp
    ),
    // title-md: 16px / 22px / 0px / 600
    titleMedium = TextStyle(
        fontFamily = CommissionerFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp
    ),
    // body-lg: 15px / 22px / 0px / 400
    bodyLarge = TextStyle(
        fontFamily = CommissionerFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp
    ),
    // body-md: 14px / 20px / 0.1px / 400
    bodyMedium = TextStyle(
        fontFamily = CommissionerFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    // body-sm: 12px / 16px / 0.2px / 400
    bodySmall = TextStyle(
        fontFamily = CommissionerFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
    ),
    // label-lg: 14px / 20px / 0.1px / 600
    labelLarge = TextStyle(
        fontFamily = CommissionerFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    // label-md: 12px / 16px / 0.3px / 600
    labelMedium = TextStyle(
        fontFamily = CommissionerFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.3.sp
    ),
    // label-sm: 11px / 14px / 0.4px / 500
    labelSmall = TextStyle(
        fontFamily = CommissionerFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.4.sp
    )
)
