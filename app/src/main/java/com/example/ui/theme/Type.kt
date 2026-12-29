package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * DevSam Academy — Astryx-Inspired Strict Typography Weight Rule
 *
 * NOTE: The bundled Google font `.ttf` files (`outfit.ttf`, `plus_jakarta_sans.ttf`,
 * `inter.ttf`) are static Regular (400) weights without a variable `fvar` weight table,
 * which caused `FontWeight.Bold` / `ExtraBold` to render flat at 400 on Android.
 * Using the native platform SansSerif family guarantees TRUE hardware-rendered weights
 * (400 / 500 / 600 / 700 / 800 / 900) plus crisp Devanagari (Hindi) glyph coverage.
 *
 * STRICT WEIGHT HIERARCHY RULES:
 * - ExtraBold (800): Display titles, prices, hero headlines, discount pills, brand mark
 * - Bold      (700): Course/Batch card titles, section headings, Buy Now & primary buttons,
 *                    active bottom-nav labels, active tab titles, drawer headers
 * - SemiBold  (600): Subject folders, teacher names, chips, secondary buttons, inactive nav
 * - Medium    (500): Concise metadata badges & card subtitles
 * - Normal    (400): Long descriptions, FAQ answers, legal/terms body copy
 */
val OutfitDisplay: FontFamily = FontFamily.SansSerif
val PlusJakartaSans: FontFamily = FontFamily.SansSerif
val InterBody: FontFamily = FontFamily.SansSerif
val FrauncesFont: FontFamily = FontFamily.SansSerif

val AppTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = OutfitDisplay,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = OutfitDisplay,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.4).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = OutfitDisplay,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.3).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = OutfitDisplay,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.1).sp,
    ),
    titleSmall = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 19.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = InterBody,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = InterBody,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = InterBody,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 13.5.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.15.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Bold,
        fontSize = 11.5.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.15.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Bold,
        fontSize = 10.5.sp,
        lineHeight = 13.sp,
        letterSpacing = 0.25.sp,
    ),
)
