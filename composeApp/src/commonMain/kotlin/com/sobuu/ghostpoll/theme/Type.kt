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
import ghostpoll.composeapp.generated.resources.source_sans3_black
import ghostpoll.composeapp.generated.resources.source_sans3_bold
import ghostpoll.composeapp.generated.resources.source_sans3_extra_light
import ghostpoll.composeapp.generated.resources.source_sans3_it
import ghostpoll.composeapp.generated.resources.source_sans3_light
import ghostpoll.composeapp.generated.resources.source_sans3_regular
import ghostpoll.composeapp.generated.resources.source_sans3_semibold
import org.jetbrains.compose.resources.Font

// Set of Material typography styles to start with

//val displayLarge: TextStyle = TypographyTokens.DisplayLarge,
//val displayMedium: TextStyle = TypographyTokens.DisplayMedium,
//val displaySmall: TextStyle = TypographyTokens.DisplaySmall,
//val headlineLarge: TextStyle = TypographyTokens.HeadlineLarge,
//val headlineMedium: TextStyle = TypographyTokens.HeadlineMedium,
//val headlineSmall: TextStyle = TypographyTokens.HeadlineSmall,
//val titleLarge: TextStyle = TypographyTokens.TitleLarge,
//val titleMedium: TextStyle = TypographyTokens.TitleMedium,
//val titleSmall: TextStyle = TypographyTokens.TitleSmall,
//val bodyLarge: TextStyle = TypographyTokens.BodyLarge,
//val bodyMedium: TextStyle = TypographyTokens.BodyMedium,
//val bodySmall: TextStyle = TypographyTokens.BodySmall,
//val labelLarge: TextStyle = TypographyTokens.LabelLarge,
//val labelMedium: TextStyle = TypographyTokens.LabelMedium,
//val labelSmall: TextStyle = TypographyTokens.LabelSmall,

@Composable
fun AppTypography(): Typography {
    val sourceSans = FontFamily(
        Font(Res.font.source_sans3_regular, FontWeight.Normal),
        Font(Res.font.source_sans3_bold, FontWeight.Bold),
        Font(Res.font.source_sans3_black, FontWeight.Black),
        Font(Res.font.source_sans3_light, FontWeight.Light),
        Font(Res.font.source_sans3_extra_light, FontWeight.ExtraLight),
        Font(Res.font.source_sans3_semibold, FontWeight.SemiBold),
        Font(Res.font.source_sans3_it, FontWeight.Normal),
    )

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
                fontFamily = sourceSans,
                fontWeight = FontWeight.Normal,
                fontSize = 20.sp
            ),
            bodyMedium = TextStyle(
                fontFamily = sourceSans,
                fontWeight = FontWeight.Normal,
                fontSize = 16.sp
            ),
            bodySmall = TextStyle(
                fontFamily = sourceSans,
                fontWeight = FontWeight.Normal,
                fontSize = 12.sp
            ),
            titleLarge = TextStyle(
                fontFamily = sourceSans,
                fontWeight = FontWeight.Medium,
                fontSize = 32.sp
            ),
            titleMedium = TextStyle(
                fontFamily = sourceSans,
                fontWeight = FontWeight.Medium,
                fontSize = 28.sp
            ),
            titleSmall = TextStyle(
                fontFamily = sourceSans,
                fontWeight = FontWeight.Medium,
                fontSize = 24.sp
            ),
            labelLarge = TextStyle(
                fontFamily = sourceSans,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp
            ),
            labelMedium = TextStyle(
                fontFamily = sourceSans,
                fontWeight = FontWeight.Normal,
                fontSize = 12.sp
            ),
            labelSmall = TextStyle(
                fontFamily = sourceSans,
                fontWeight = FontWeight.Normal,
                fontSize = 10.sp
            )
        )
    }
}
