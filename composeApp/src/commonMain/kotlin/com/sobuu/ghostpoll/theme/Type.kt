package com.sobuu.ghostpoll.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import ghostpoll.composeapp.generated.resources.Res
import ghostpoll.composeapp.generated.resources.geologica
import ghostpoll.composeapp.generated.resources.noto_sans_arabic_regular
import ghostpoll.composeapp.generated.resources.noto_sans_devanagari_regular
import ghostpoll.composeapp.generated.resources.noto_sans_jp
import ghostpoll.composeapp.generated.resources.noto_sans_sc
import ghostpoll.composeapp.generated.resources.source_sans3_black
import ghostpoll.composeapp.generated.resources.source_sans3_bold
import ghostpoll.composeapp.generated.resources.source_sans3_extra_light
import ghostpoll.composeapp.generated.resources.source_sans3_it
import ghostpoll.composeapp.generated.resources.source_sans3_light
import ghostpoll.composeapp.generated.resources.source_sans3_regular
import ghostpoll.composeapp.generated.resources.source_sans3_semibold
import org.jetbrains.compose.resources.Font

@Composable
fun AppTypography(locale: String = "en"): Typography {
    val bodyFamily = when (locale) {
        "ja" -> FontFamily(
            Font(Res.font.noto_sans_jp, FontWeight.Normal),
            Font(Res.font.noto_sans_jp, FontWeight.Bold),
            Font(Res.font.noto_sans_jp, FontWeight.Medium),
            Font(Res.font.noto_sans_jp, FontWeight.Light),
            Font(Res.font.noto_sans_jp, FontWeight.SemiBold),
        )

        "zh" -> FontFamily(
            Font(Res.font.noto_sans_sc, FontWeight.Normal),
            Font(Res.font.noto_sans_sc, FontWeight.Bold),
            Font(Res.font.noto_sans_sc, FontWeight.Medium),
            Font(Res.font.noto_sans_sc, FontWeight.Light),
            Font(Res.font.noto_sans_sc, FontWeight.SemiBold),
        )

        "ar" -> FontFamily(
            Font(Res.font.noto_sans_arabic_regular, FontWeight.Normal),
            Font(Res.font.noto_sans_arabic_regular, FontWeight.Bold),
            Font(Res.font.noto_sans_arabic_regular, FontWeight.Medium),
            Font(Res.font.noto_sans_arabic_regular, FontWeight.Light),
            Font(Res.font.noto_sans_arabic_regular, FontWeight.SemiBold),
        )

        "hi" -> FontFamily(
            Font(Res.font.noto_sans_devanagari_regular, FontWeight.Normal),
            Font(Res.font.noto_sans_devanagari_regular, FontWeight.Bold),
            Font(Res.font.noto_sans_devanagari_regular, FontWeight.Medium),
            Font(Res.font.noto_sans_devanagari_regular, FontWeight.Light),
            Font(Res.font.noto_sans_devanagari_regular, FontWeight.SemiBold),
        )

        else -> FontFamily(
            Font(Res.font.source_sans3_regular, FontWeight.Normal),
            Font(Res.font.source_sans3_bold, FontWeight.Bold),
            Font(Res.font.source_sans3_black, FontWeight.Black),
            Font(Res.font.source_sans3_light, FontWeight.Light),
            Font(Res.font.source_sans3_extra_light, FontWeight.ExtraLight),
            Font(Res.font.source_sans3_semibold, FontWeight.SemiBold),
            Font(Res.font.source_sans3_it, FontWeight.Normal),
        )
    }

    val geologica = FontFamily(
        Font(Res.font.geologica, FontWeight.Normal)
    )

    return with(MaterialTheme.typography) {
        copy(
            headlineLarge = TextStyle(
                fontFamily = geologica,
                fontWeight = FontWeight.Normal,
                fontSize = 100.sp,
            ),
            headlineMedium = TextStyle(
                fontFamily = geologica,
                fontWeight = FontWeight.Normal,
                fontSize = 50.sp,
            ),
            headlineSmall = TextStyle(
                fontFamily = geologica,
                fontWeight = FontWeight.Medium,
                fontSize = 38.sp,
            ),
            bodyLarge = TextStyle(
                fontFamily = bodyFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 20.sp
            ),
            bodyMedium = TextStyle(
                fontFamily = bodyFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 16.sp
            ),
            bodySmall = TextStyle(
                fontFamily = bodyFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 12.sp
            ),
            titleLarge = TextStyle(
                fontFamily = bodyFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 32.sp
            ),
            titleMedium = TextStyle(
                fontFamily = bodyFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 28.sp
            ),
            titleSmall = TextStyle(
                fontFamily = bodyFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 24.sp
            ),
            labelLarge = TextStyle(
                fontFamily = bodyFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp
            ),
            labelMedium = TextStyle(
                fontFamily = bodyFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 12.sp
            ),
            labelSmall = TextStyle(
                fontFamily = bodyFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 10.sp
            )
        )
    }
}
