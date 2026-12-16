package com.ramitsuri.notificationjournal.core.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import notificationjournal.core.generated.resources.Res
import notificationjournal.core.generated.resources.ibm_plex_mono_medium
import notificationjournal.core.generated.resources.nunito_sans_bold
import notificationjournal.core.generated.resources.nunito_sans_regular
import notificationjournal.core.generated.resources.nunito_sans_semibold
import notificationjournal.core.generated.resources.outfit_bold
import notificationjournal.core.generated.resources.outfit_semibold
import org.jetbrains.compose.resources.Font

@Composable
fun getTypography(): Typography {
    val outfitSemiBold = Font(Res.font.outfit_semibold, FontWeight.SemiBold)
    val outfitBold = Font(Res.font.outfit_bold, FontWeight.Bold)
    val nunitoRegular = Font(Res.font.nunito_sans_regular, FontWeight.Normal)
    val nunitoSemiBold = Font(Res.font.nunito_sans_semibold, FontWeight.SemiBold)
    val nunitoBold = Font(Res.font.nunito_sans_bold, FontWeight.Bold)

    return remember(outfitSemiBold, outfitBold, nunitoRegular, nunitoSemiBold, nunitoBold) {
        val outfitFontFamily = FontFamily(outfitSemiBold, outfitBold)
        val nunitoSansFontFamily = FontFamily(nunitoRegular, nunitoSemiBold, nunitoBold)

        Typography(
            displayLarge =
                TextStyle(
                    fontFamily = outfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 32.sp,
                    lineHeight = 38.sp,
                    letterSpacing = (-0.25).sp,
                ),
            headlineLarge =
                TextStyle(
                    fontFamily = outfitFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 28.sp,
                    lineHeight = 34.sp,
                    letterSpacing = (-0.2).sp,
                ),
            headlineMedium =
                TextStyle(
                    fontFamily = outfitFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 22.sp,
                    lineHeight = 28.sp,
                    letterSpacing = 0.sp,
                ),
            titleLarge =
                TextStyle(
                    fontFamily = outfitFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    lineHeight = 24.sp,
                    letterSpacing = 0.sp,
                ),
            titleMedium =
                TextStyle(
                    fontFamily = outfitFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                    letterSpacing = 0.1.sp,
                ),
            bodyLarge =
                TextStyle(
                    fontFamily = nunitoSansFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 16.sp,
                    lineHeight = 24.sp,
                    letterSpacing = 0.15.sp,
                ),
            bodyMedium =
                TextStyle(
                    fontFamily = nunitoSansFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 14.sp,
                    lineHeight = 21.sp,
                    letterSpacing = 0.2.sp,
                ),
            labelLarge =
                TextStyle(
                    fontFamily = nunitoSansFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    letterSpacing = 0.1.sp,
                ),
            labelMedium =
                TextStyle(
                    fontFamily = nunitoSansFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    letterSpacing = 0.3.sp,
                ),
            labelSmall =
                TextStyle(
                    fontFamily = nunitoSansFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    letterSpacing = 0.3.sp,
                ),
        )
    }
}

val Typography.monoMedium: TextStyle
    @Composable
    get() {
        val monoFont = Font(Res.font.ibm_plex_mono_medium, FontWeight.Medium)
        return remember(monoFont) {
            TextStyle(
                fontFamily = FontFamily(monoFont),
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                letterSpacing = 0.sp,
                fontFeatureSettings = "tnum",
            )
        }
    }

val Typography.monoMd: TextStyle
    @Composable
    get() = monoMedium
