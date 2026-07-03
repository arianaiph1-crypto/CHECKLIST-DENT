package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont
import androidx.compose.ui.unit.sp
import com.example.R

val provider = GoogleFont.Provider(
  providerAuthority = "com.google.android.gms.fonts",
  providerPackage = "com.google.android.gms",
  certificates = R.array.com_google_android_gms_fonts_certs
)

val robotoFont = GoogleFont("Roboto")

val RobotoFamily = FontFamily(
  Font(googleFont = robotoFont, fontProvider = provider, weight = FontWeight.Normal),
  Font(googleFont = robotoFont, fontProvider = provider, weight = FontWeight.Medium),
  Font(googleFont = robotoFont, fontProvider = provider, weight = FontWeight.SemiBold),
  Font(googleFont = robotoFont, fontProvider = provider, weight = FontWeight.Bold)
)

val PoppinsFamily = RobotoFamily
val InterFamily = RobotoFamily

// Set of Material typography styles to start with
val Typography =
  Typography(
    bodyLarge = TextStyle(
      fontFamily = RobotoFamily,
      fontWeight = FontWeight.Normal,
      fontSize = 16.sp,
      lineHeight = 24.sp,
      letterSpacing = 0.5.sp
    ),
    bodyMedium = TextStyle(
      fontFamily = RobotoFamily,
      fontWeight = FontWeight.Normal,
      fontSize = 14.sp,
      lineHeight = 20.sp,
      letterSpacing = 0.25.sp
    ),
    bodySmall = TextStyle(
      fontFamily = RobotoFamily,
      fontWeight = FontWeight.Normal,
      fontSize = 12.sp,
      lineHeight = 16.sp,
      letterSpacing = 0.4.sp
    ),
    titleLarge = TextStyle(
      fontFamily = RobotoFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = 22.sp,
      lineHeight = 28.sp,
      letterSpacing = 0.15.sp
    ),
    titleMedium = TextStyle(
      fontFamily = RobotoFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = 18.sp,
      lineHeight = 24.sp,
      letterSpacing = 0.15.sp
    ),
    titleSmall = TextStyle(
      fontFamily = RobotoFamily,
      fontWeight = FontWeight.Medium,
      fontSize = 16.sp,
      lineHeight = 22.sp,
      letterSpacing = 0.1.sp
    ),
    labelLarge = TextStyle(
      fontFamily = RobotoFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = 15.sp,
      lineHeight = 20.sp,
      letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
      fontFamily = RobotoFamily,
      fontWeight = FontWeight.Medium,
      fontSize = 13.sp,
      lineHeight = 18.sp,
      letterSpacing = 0.5.sp
    ),
    labelSmall = TextStyle(
      fontFamily = RobotoFamily,
      fontWeight = FontWeight.Medium,
      fontSize = 11.sp,
      lineHeight = 16.sp,
      letterSpacing = 0.5.sp
    )
  )

