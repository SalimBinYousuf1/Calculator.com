package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

internal fun DrawScope.drawWorldFlag(code: String): Boolean {
    when (code) {
        // Europe
        "EUR" -> drawEuFlag()
        "GBP" -> drawUkFlag()
        "CHF" -> drawSwissFlag()
        "SEK" -> drawNordicCross(Color(0xFF006AA7), Color(0xFFFECC00))
        "NOK" -> drawNordicCross(Color(0xFFBA0C2F), Color.White, Color(0xFF00205B))
        "DKK" -> drawNordicCross(Color(0xFFC8102E), Color.White)
        "ISK" -> drawNordicCross(Color(0xFF02529C), Color.White, Color(0xFFDC1E35))
        "PLN" -> drawHorizontalBicolor(Color.White, Color(0xFFDC143C))
        "CZK" -> drawLeftTriangleOverHorizontal(Color.White, null, Color(0xFFD7141A), Color(0xFF11457E))
        "HUF" -> drawHorizontalTricolor(Color(0xFFCE2939), Color.White, Color(0xFF477050))
        "RON" -> drawVerticalTricolor(Color(0xFF002B7F), Color(0xFFFCD116), Color(0xFFCE1126))
        "BGN" -> drawHorizontalTricolor(Color.White, Color(0xFF00966E), Color(0xFFD62612))
        "RSD" -> drawHorizontalTricolor(Color(0xFFC6363C), Color(0xFF0C4076), Color.White, Color(0xFFD4AF37))
        "BAM" -> {
            drawRect(Color(0xFF002395))
            val tri = Path().apply {
                moveTo(size.width * 0.28f, 0f)
                lineTo(size.width * 0.78f, 0f)
                lineTo(size.width * 0.78f, size.height)
                close()
            }
            drawPath(tri, Color(0xFFFECB00))
        }
        "ALL" -> {
            drawRect(Color(0xFFE41E20))
            drawCircle(Color.Black, size.minDimension * 0.16f, center)
        }
        "MKD" -> {
            drawRect(Color(0xFFD20000))
            val sun = Color(0xFFFFE600)
            drawLine(sun, Offset(0f, 0f), Offset(size.width, size.height), size.minDimension * 0.10f)
            drawLine(sun, Offset(size.width, 0f), Offset(0f, size.height), size.minDimension * 0.10f)
            drawLine(sun, Offset(center.x, 0f), Offset(center.x, size.height), size.minDimension * 0.10f)
            drawLine(sun, Offset(0f, center.y), Offset(size.width, center.y), size.minDimension * 0.10f)
            drawCircle(sun, size.minDimension * 0.18f, center)
        }
        "MDL" -> drawVerticalTricolor(Color(0xFF0046AE), Color(0xFFFFD200), Color(0xFFCC092F), Color(0xFF7A4B24))
        "UAH" -> drawHorizontalBicolor(Color(0xFF0057B7), Color(0xFFFFD700))
        "BYN" -> {
            drawRect(Color(0xFFC8313E), Offset.Zero, Size(size.width, size.height * 0.67f))
            drawRect(Color(0xFF4AA657), Offset(0f, size.height * 0.67f), Size(size.width, size.height * 0.34f))
            drawRect(Color.White, Offset.Zero, Size(size.width * 0.16f, size.height))
        }
        "RUB" -> drawHorizontalTricolor(Color.White, Color(0xFF0039A6), Color(0xFFD52B1E))
        "GEL" -> {
            drawRect(Color.White)
            val red = Color(0xFFFF0000)
            drawLine(red, Offset(center.x, 0f), Offset(center.x, size.height), size.minDimension * 0.18f)
            drawLine(red, Offset(0f, center.y), Offset(size.width, center.y), size.minDimension * 0.18f)
            val r = size.minDimension * 0.06f
            drawCircle(red, r, Offset(size.width * 0.25f, size.height * 0.25f))
            drawCircle(red, r, Offset(size.width * 0.75f, size.height * 0.25f))
            drawCircle(red, r, Offset(size.width * 0.25f, size.height * 0.75f))
            drawCircle(red, r, Offset(size.width * 0.75f, size.height * 0.75f))
        }
        "AMD" -> drawHorizontalTricolor(Color(0xFFD90012), Color(0xFF0033A0), Color(0xFFF2A800))
        "AZN" -> drawHorizontalTricolor(Color(0xFF00B5E2), Color(0xFFEF3340), Color(0xFF509E2F), Color.White)
        "TRY" -> drawCrescentFlag(Color(0xFFE30A17), Color.White, withStar = true)
        "GIP" -> {
            drawRect(Color.White, Offset.Zero, Size(size.width, size.height * 0.68f))
            drawRect(Color(0xFFDA001A), Offset(0f, size.height * 0.68f), Size(size.width, size.height * 0.33f))
            drawCircle(Color(0xFFDA001A), size.minDimension * 0.14f, Offset(center.x, size.height * 0.42f))
        }

        // Americas
        "USD" -> drawUsFlag()
        "CAD" -> {
            val red = Color(0xFFFF0000)
            val band = size.width * 0.26f
            drawRect(Color.White)
            drawRect(red, Offset.Zero, Size(band, size.height))
            drawRect(red, Offset(size.width - band, 0f), Size(band, size.height))
            drawCircle(red, size.minDimension * 0.14f, center)
        }
        "MXN" -> drawVerticalTricolor(Color(0xFF006847), Color.White, Color(0xFFCE1126), Color(0xFF7B4F28))
        "BRL" -> drawBrazilFlag()
        "ARS" -> drawHorizontalTricolor(Color(0xFF74ACDF), Color.White, Color(0xFF74ACDF), Color(0xFFF6B40E))
        "CLP" -> {
            drawHorizontalBicolor(Color.White, Color(0xFFD52B1E))
            drawRect(Color(0xFF0039A6), Offset.Zero, Size(size.width * 0.45f, size.height * 0.50f))
            drawCircle(Color.White, size.minDimension * 0.08f, Offset(size.width * 0.22f, size.height * 0.25f))
        }
        "COP" -> drawHorizontalTricolor(Color(0xFFFCD116), Color(0xFF003893), Color(0xFFCE1126), midWeight = 0.6f)
        "PEN" -> drawVerticalTricolor(Color(0xFFD91023), Color.White, Color(0xFFD91023))
        "UYU" -> {
            val blue = Color(0xFF0038A8)
            val sh = size.height / 7f
            for (i in 0 until 7) {
                drawRect(if (i % 2 == 0) Color.White else blue, Offset(0f, i * sh), Size(size.width, sh + 0.5f))
            }
            drawRect(Color.White, Offset.Zero, Size(size.width * 0.46f, size.height * 0.52f))
            drawCircle(Color(0xFFFCD116), size.minDimension * 0.12f, Offset(size.width * 0.23f, size.height * 0.26f))
        }
        "PYG" -> drawHorizontalTricolor(Color(0xFFD52B1E), Color.White, Color(0xFF0038A8), Color(0xFFFCD116))
        "BOB" -> drawHorizontalTricolor(Color(0xFFD52B1E), Color(0xFFFCE300), Color(0xFF007934))
        "VES" -> drawHorizontalTricolor(Color(0xFFFCE300), Color(0xFF00247D), Color(0xFFCF142B), Color.White)
        "CRC" -> {
            drawRect(Color(0xFF002B7F))
            drawRect(Color.White, Offset(0f, size.height * 0.20f), Size(size.width, size.height * 0.60f))
            drawRect(Color(0xFFCE1126), Offset(0f, size.height * 0.34f), Size(size.width, size.height * 0.32f))
        }
        "GTQ" -> drawVerticalTricolor(Color(0xFF4997D0), Color.White, Color(0xFF4997D0), Color(0xFF4F8A47))
        "HNL" -> drawHorizontalTricolor(Color(0xFF00BCE4), Color.White, Color(0xFF00BCE4), Color(0xFF00BCE4))
        "NIO" -> drawHorizontalTricolor(Color(0xFF0067C6), Color.White, Color(0xFF0067C6), Color(0xFFD4AF37))
        "PAB" -> {
            val hw = size.width / 2f
            val hh = size.height / 2f
            drawRect(Color.White, Offset.Zero, Size(hw, hh))
            drawRect(Color(0xFFD21034), Offset(hw, 0f), Size(hw + 1f, hh))
            drawRect(Color(0xFF005293), Offset(0f, hh), Size(hw, hh + 1f))
            drawRect(Color.White, Offset(hw, hh), Size(hw + 1f, hh + 1f))
            drawCircle(Color(0xFF005293), size.minDimension * 0.09f, Offset(hw * 0.5f, hh * 0.5f))
            drawCircle(Color(0xFFD21034), size.minDimension * 0.09f, Offset(hw * 1.5f, hh * 1.5f))
        }
        "DOP" -> {
            val blue = Color(0xFF002D62)
            val red = Color(0xFFCE1126)
            val hw = size.width / 2f
            val hh = size.height / 2f
            drawRect(blue, Offset.Zero, Size(hw, hh))
            drawRect(red, Offset(hw, 0f), Size(hw + 1f, hh))
            drawRect(red, Offset(0f, hh), Size(hw, hh + 1f))
            drawRect(blue, Offset(hw, hh), Size(hw + 1f, hh + 1f))
            drawLine(Color.White, Offset(center.x, 0f), Offset(center.x, size.height), size.minDimension * 0.16f)
            drawLine(Color.White, Offset(0f, center.y), Offset(size.width, center.y), size.minDimension * 0.16f)
        }
        "CUP" -> {
            val blue = Color(0xFF002A8F)
            val sh = size.height / 5f
            for (i in 0 until 5) {
                drawRect(if (i % 2 == 0) blue else Color.White, Offset(0f, i * sh), Size(size.width, sh + 0.5f))
            }
            val tri = Path().apply {
                moveTo(0f, 0f); lineTo(size.width * 0.48f, center.y); lineTo(0f, size.height); close()
            }
            drawPath(tri, Color(0xFFCF142B))
            drawCircle(Color.White, size.minDimension * 0.08f, Offset(size.width * 0.18f, center.y))
        }
        "HTG" -> drawHorizontalBicolor(Color(0xFF00209F), Color(0xFFD21034), Color.White)
        "JMD" -> {
            drawRect(Color(0xFF009B3A))
            val pathL = Path().apply { moveTo(0f, 0f); lineTo(center.x, center.y); lineTo(0f, size.height); close() }
            val pathR = Path().apply { moveTo(size.width, 0f); lineTo(center.x, center.y); lineTo(size.width, size.height); close() }
            drawPath(pathL, Color.Black)
            drawPath(pathR, Color.Black)
            drawLine(Color(0xFFFED100), Offset.Zero, Offset(size.width, size.height), size.minDimension * 0.12f)
            drawLine(Color(0xFFFED100), Offset(size.width, 0f), Offset(0f, size.height), size.minDimension * 0.12f)
        }
        "TTD" -> drawDiagonalBandFlag(Color(0xFFCE1126), Color.Black, Color.White)
        "BBD" -> drawVerticalTricolor(Color(0xFF00267F), Color(0xFFFFC726), Color(0xFF00267F), Color.Black)
        "BSD" -> drawLeftTriangleOverHorizontal(Color(0xFF00778B), Color(0xFFFFC72C), Color(0xFF00778B), Color.Black)
        "BZD" -> {
            drawRect(Color(0xFF171696))
            drawRect(Color(0xFFD90F19), Offset.Zero, Size(size.width, size.height * 0.14f))
            drawRect(Color(0xFFD90F19), Offset(0f, size.height * 0.86f), Size(size.width, size.height * 0.15f))
            drawCircle(Color.White, size.minDimension * 0.22f, center)
        }
        "GYD" -> {
            drawRect(Color(0xFF009E49))
            val y = Path().apply { moveTo(0f, 0f); lineTo(size.width, center.y); lineTo(0f, size.height); close() }
            drawPath(y, Color(0xFFFCD116))
            val r = Path().apply { moveTo(0f, 0f); lineTo(size.width * 0.55f, center.y); lineTo(0f, size.height); close() }
            drawPath(r, Color(0xFFCE1126))
        }
        "SRD" -> {
            drawRect(Color(0xFF377E3F))
            drawRect(Color.White, Offset(0f, size.height * 0.22f), Size(size.width, size.height * 0.56f))
            drawRect(Color(0xFFB40A2D), Offset(0f, size.height * 0.30f), Size(size.width, size.height * 0.40f))
            drawCircle(Color(0xFFECCB00), size.minDimension * 0.11f, center)
        }
        "XCD" -> {
            drawRect(Color(0xFF0072C6))
            val tri = Path().apply { moveTo(center.x, size.height * 0.15f); lineTo(size.width * 0.80f, size.height * 0.85f); lineTo(size.width * 0.20f, size.height * 0.85f); close() }
            drawPath(tri, Color(0xFFFCD116))
        }
        "AWG" -> {
            drawRect(Color(0xFF418FDE))
            drawRect(Color(0xFFFFD100), Offset(0f, size.height * 0.65f), Size(size.width, size.height * 0.08f))
            drawRect(Color(0xFFFFD100), Offset(0f, size.height * 0.78f), Size(size.width, size.height * 0.08f))
            drawCircle(Color(0xFFD21034), size.minDimension * 0.10f, Offset(size.width * 0.26f, size.height * 0.28f))
        }
        "ANG" -> {
            drawRect(Color.White)
            drawRect(Color(0xFFDC171D), Offset(size.width * 0.36f, 0f), Size(size.width * 0.28f, size.height))
            drawRect(Color(0xFF012A87), Offset(0f, size.height * 0.36f), Size(size.width, size.height * 0.28f))
        }
        "KYD", "BMD", "FKP" -> drawUnionCanton(
            bg = if (code == "BMD") Color(0xFFCF142B) else Color(0xFF012169),
            fimbriated = true
        )

        // Asia
        "INR" -> drawIndiaFlag()
        "CNY" -> drawChinaFlag()
        "JPY" -> {
            drawRect(Color.White)
            drawCircle(Color(0xFFBC002D), size.minDimension * 0.28f, center)
        }
        "KRW" -> {
            drawRect(Color.White)
            val r = size.minDimension * 0.22f
            drawArc(Color(0xFFCD2E3A), 180f, 180f, true, Offset(center.x - r, center.y - r), Size(r * 2, r * 2))
            drawArc(Color(0xFF0047A0), 0f, 180f, true, Offset(center.x - r, center.y - r), Size(r * 2, r * 2))
        }
        "KPW" -> {
            drawRect(Color(0xFF024FA2))
            drawRect(Color.White, Offset(0f, size.height * 0.18f), Size(size.width, size.height * 0.64f))
            drawRect(Color(0xFFED1C27), Offset(0f, size.height * 0.24f), Size(size.width, size.height * 0.52f))
            drawCircle(Color.White, size.minDimension * 0.16f, Offset(size.width * 0.36f, center.y))
            drawCircle(Color(0xFFED1C27), size.minDimension * 0.08f, Offset(size.width * 0.36f, center.y))
        }
        "SGD" -> {
            drawHorizontalBicolor(Color(0xFFEF3340), Color.White)
            drawCircle(Color.White, size.minDimension * 0.14f, Offset(size.width * 0.30f, size.height * 0.26f))
            drawCircle(Color(0xFFEF3340), size.minDimension * 0.12f, Offset(size.width * 0.35f, size.height * 0.26f))
        }
        "HKD" -> {
            drawRect(Color(0xFFDE2910))
            drawCircle(Color.White, size.minDimension * 0.16f, center)
        }
        "TWD" -> {
            drawRect(Color(0xFFFE0000))
            drawRect(Color(0xFF000095), Offset.Zero, Size(size.width * 0.50f, size.height * 0.50f))
            drawCircle(Color.White, size.minDimension * 0.11f, Offset(size.width * 0.25f, size.height * 0.25f))
        }
        "MOP" -> {
            drawRect(Color(0xFF00785E))
            drawCircle(Color.White, size.minDimension * 0.16f, center)
            drawCircle(Color(0xFFFFD100), size.minDimension * 0.05f, Offset(center.x, size.height * 0.24f))
        }
        "IDR" -> drawHorizontalBicolor(Color(0xFFFF0000), Color.White)
        "MYR" -> {
            val sh = size.height / 7f
            for (i in 0 until 7) {
                drawRect(if (i % 2 == 0) Color(0xFFCC0001) else Color.White, Offset(0f, i * sh), Size(size.width, sh + 0.5f))
            }
            drawRect(Color(0xFF010066), Offset.Zero, Size(size.width * 0.5f, size.height * 0.57f))
            drawCircle(Color(0xFFFFCC00), size.minDimension * 0.11f, Offset(size.width * 0.25f, size.height * 0.28f))
        }
        "THB" -> {
            val h = size.height / 6f
            drawRect(Color(0xFFA51931), Offset(0f, 0f), Size(size.width, h))
            drawRect(Color.White, Offset(0f, h), Size(size.width, h))
            drawRect(Color(0xFF2D2A4A), Offset(0f, h * 2f), Size(size.width, h * 2f))
            drawRect(Color.White, Offset(0f, h * 4f), Size(size.width, h))
            drawRect(Color(0xFFA51931), Offset(0f, h * 5f), Size(size.width, h + 1f))
        }
        "PHP" -> drawLeftTriangleOverHorizontal(Color(0xFF0038A8), null, Color(0xFFCE1126), Color.White, Color(0xFFFCD116))
        "VND" -> {
            drawRect(Color(0xFFDA251D))
            drawCircle(Color(0xFFFFFF00), size.minDimension * 0.20f, center)
        }
        "PKR" -> {
            drawRect(Color(0xFF01411C))
            drawRect(Color.White, Offset.Zero, Size(size.width * 0.26f, size.height))
            drawCircle(Color.White, size.minDimension * 0.20f, Offset(size.width * 0.60f, center.y))
            drawCircle(Color(0xFF01411C), size.minDimension * 0.16f, Offset(size.width * 0.65f, center.y - size.height * 0.04f))
        }
        "BDT" -> {
            drawRect(Color(0xFF006A4E))
            drawCircle(Color(0xFFF42A41), size.minDimension * 0.24f, Offset(size.width * 0.44f, center.y))
        }
        "LKR" -> {
            drawRect(Color(0xFFFFBE29))
            drawRect(Color(0xFF00534E), Offset(size.width * 0.08f, size.height * 0.10f), Size(size.width * 0.12f, size.height * 0.80f))
            drawRect(Color(0xFFEB7400), Offset(size.width * 0.20f, size.height * 0.10f), Size(size.width * 0.12f, size.height * 0.80f))
            drawRect(Color(0xFF8D153A), Offset(size.width * 0.36f, size.height * 0.10f), Size(size.width * 0.56f, size.height * 0.80f))
            drawCircle(Color(0xFFFFBE29), size.minDimension * 0.11f, Offset(size.width * 0.64f, center.y))
        }
        "NPR" -> {
            drawRect(Color(0xFF003893))
            val body = Path().apply {
                moveTo(size.width * 0.15f, size.height * 0.12f)
                lineTo(size.width * 0.85f, size.height * 0.45f)
                lineTo(size.width * 0.45f, size.height * 0.45f)
                lineTo(size.width * 0.88f, size.height * 0.88f)
                lineTo(size.width * 0.15f, size.height * 0.88f)
                close()
            }
            drawPath(body, Color(0xFFDC143C))
            drawCircle(Color.White, size.minDimension * 0.08f, Offset(size.width * 0.36f, size.height * 0.66f))
        }
        "BTN" -> {
            val top = Path().apply { moveTo(0f, 0f); lineTo(size.width, 0f); lineTo(0f, size.height); close() }
            val bot = Path().apply { moveTo(size.width, 0f); lineTo(size.width, size.height); lineTo(0f, size.height); close() }
            drawPath(top, Color(0xFFFFD520))
            drawPath(bot, Color(0xFFFF4E12))
            drawCircle(Color.White, size.minDimension * 0.15f, center)
        }
        "MVR" -> {
            drawRect(Color(0xFFD21034))
            drawRect(Color(0xFF007E3A), Offset(size.width * 0.18f, size.height * 0.20f), Size(size.width * 0.64f, size.height * 0.60f))
            drawCircle(Color.White, size.minDimension * 0.14f, Offset(center.x, center.y))
            drawCircle(Color(0xFF007E3A), size.minDimension * 0.12f, Offset(center.x + size.width * 0.06f, center.y))
        }
        "AFN" -> drawVerticalTricolor(Color.Black, Color(0xFFBF0000), Color(0xFF009900), Color.White)
        "MMK" -> drawHorizontalTricolor(Color(0xFFFECB00), Color(0xFF34B233), Color(0xFFEA2839), Color.White)
        "KHR" -> {
            drawRect(Color(0xFF032EA1))
            drawRect(Color(0xFFE00025), Offset(0f, size.height * 0.25f), Size(size.width, size.height * 0.50f))
            drawCircle(Color.White, size.minDimension * 0.14f, center)
        }
        "LAK" -> {
            drawRect(Color(0xFFCE1126))
            drawRect(Color(0xFF002868), Offset(0f, size.height * 0.25f), Size(size.width, size.height * 0.50f))
            drawCircle(Color.White, size.minDimension * 0.18f, center)
        }
        "BND" -> drawDiagonalBandFlag(Color(0xFFF7E017), Color.Black, Color.White, Color(0xFFCF1126))
        "MNT" -> drawVerticalTricolor(Color(0xFFDA2032), Color(0xFF0066B3), Color(0xFFDA2032))
        "KZT" -> drawRect(Color(0xFF00AFCA)).also {
            drawCircle(Color(0xFFFEC50C), size.minDimension * 0.18f, center)
        }
        "UZS" -> drawHorizontalTricolor(Color(0xFF0099B5), Color.White, Color(0xFF1EB53A))
        "KGS" -> {
            drawRect(Color(0xFFE8112D))
            drawCircle(Color(0xFFFFEF00), size.minDimension * 0.22f, center)
        }
        "TJS" -> drawHorizontalTricolor(Color(0xFFCC0000), Color.White, Color(0xFF006600), Color(0xFFF8C300))
        "TMT" -> {
            drawRect(Color(0xFF28AE60))
            drawRect(Color(0xFFD22630), Offset(size.width * 0.16f, 0f), Size(size.width * 0.16f, size.height))
            drawCircle(Color.White, size.minDimension * 0.10f, Offset(size.width * 0.56f, size.height * 0.34f))
        }

        // Middle East
        "AED" -> {
            drawHorizontalTricolor(Color(0xFF00732F), Color.White, Color.Black)
            drawRect(Color(0xFFFF0000), Offset.Zero, Size(size.width * 0.28f, size.height))
        }
        "SAR" -> {
            drawRect(Color(0xFF006C35))
            drawLine(Color.White, Offset(size.width * 0.22f, size.height * 0.64f), Offset(size.width * 0.78f, size.height * 0.64f), size.minDimension * 0.06f)
            drawLine(Color.White, Offset(size.width * 0.28f, size.height * 0.42f), Offset(size.width * 0.72f, size.height * 0.42f), size.minDimension * 0.07f)
        }
        "QAR" -> {
            drawRect(Color(0xFF8A1538))
            drawRect(Color.White, Offset.Zero, Size(size.width * 0.30f, size.height))
        }
        "KWD" -> {
            drawHorizontalTricolor(Color(0xFF007A3D), Color.White, Color(0xFFCE1126))
            val path = Path().apply {
                moveTo(0f, 0f); lineTo(size.width * 0.28f, size.height * 0.33f); lineTo(size.width * 0.28f, size.height * 0.67f); lineTo(0f, size.height); close()
            }
            drawPath(path, Color.Black)
        }
        "BHD" -> {
            drawRect(Color(0xFFCE1126))
            drawRect(Color.White, Offset.Zero, Size(size.width * 0.30f, size.height))
        }
        "OMR" -> {
            drawHorizontalTricolor(Color.White, Color(0xFFDB161B), Color(0xFF008000))
            drawRect(Color(0xFFDB161B), Offset.Zero, Size(size.width * 0.30f, size.height))
        }
        "JOD" -> drawLeftTriangleOverHorizontal(Color.Black, Color.White, Color(0xFF007A3D), Color(0xFFCE1126), Color.White)
        "ILS" -> {
            drawRect(Color.White)
            val blue = Color(0xFF0038B8)
            val bandH = size.height * 0.14f
            drawRect(blue, Offset(0f, size.height * 0.14f), Size(size.width, bandH))
            drawRect(blue, Offset(0f, size.height * 0.72f), Size(size.width, bandH))
            drawCircle(blue, size.minDimension * 0.12f, center, style = Stroke(width = size.minDimension * 0.03f))
        }
        "IQD" -> drawHorizontalTricolor(Color(0xFFCE1126), Color.White, Color.Black, Color(0xFF007A3D))
        "IRR" -> drawHorizontalTricolor(Color(0xFF239F40), Color.White, Color(0xFFDA0000), Color(0xFFDA0000))
        "LBP" -> drawHorizontalTricolor(Color(0xFFEE161F), Color.White, Color(0xFFEE161F), Color(0xFF00A651), midWeight = 2f)
        "SYP" -> drawHorizontalTricolor(Color(0xFFCE1126), Color.White, Color.Black, Color(0xFF007A3D))
        "YER" -> drawHorizontalTricolor(Color(0xFFCE1126), Color.White, Color.Black)

        // Africa & Oceania
        else -> return drawAfricaOrOceaniaFlag(code)
    }
    return true
}

private fun DrawScope.drawAfricaOrOceaniaFlag(code: String): Boolean {
    when (code) {
        // Africa
        "ZAR" -> drawSouthAfricaFlag()
        "EGP" -> drawHorizontalTricolor(Color(0xFFCE1126), Color.White, Color.Black, Color(0xFFC09300))
        "NGN" -> drawVerticalTricolor(Color(0xFF008751), Color.White, Color(0xFF008751))
        "KES" -> {
            drawHorizontalTricolor(Color.Black, Color(0xFFBB0000), Color(0xFF006600))
            drawRect(Color.White, Offset(0f, size.height * 0.30f), Size(size.width, size.height * 0.04f))
            drawRect(Color.White, Offset(0f, size.height * 0.66f), Size(size.width, size.height * 0.04f))
            drawCircle(Color(0xFFBB0000), size.minDimension * 0.12f, center)
        }
        "GHS" -> drawHorizontalTricolor(Color(0xFFCF0921), Color(0xFFFCD20F), Color(0xFF006B3D), Color.Black)
        "MAD" -> {
            drawRect(Color(0xFFC1272D))
            drawCircle(Color(0xFF006233), size.minDimension * 0.16f, center, style = Stroke(width = size.minDimension * 0.045f))
        }
        "DZD" -> {
            drawVerticalBicolor(Color(0xFF006233), Color.White)
            drawCircle(Color(0xFFD21034), size.minDimension * 0.20f, center)
            drawCircle(Color.White, size.minDimension * 0.15f, Offset(center.x + size.width * 0.05f, center.y))
        }
        "TND" -> {
            drawRect(Color(0xFFE70013))
            drawCircle(Color.White, size.minDimension * 0.26f, center)
            drawCircle(Color(0xFFE70013), size.minDimension * 0.16f, Offset(center.x - size.width * 0.02f, center.y))
            drawCircle(Color.White, size.minDimension * 0.12f, Offset(center.x + size.width * 0.03f, center.y))
        }
        "LYD" -> drawHorizontalTricolor(Color(0xFFE70013), Color.Black, Color(0xFF239E46), Color.White, midWeight = 2f)
        "ETB" -> {
            drawHorizontalTricolor(Color(0xFF078930), Color(0xFFFCDD09), Color(0xFFDA121A))
            drawCircle(Color(0xFF0F47AF), size.minDimension * 0.16f, center)
        }
        "TZS" -> drawDiagonalBandFlag(Color(0xFF1EB53A), Color.Black, Color(0xFFFCD116))
        "UGX" -> {
            val h = size.height / 6f
            val cols = listOf(Color.Black, Color(0xFFFCDC04), Color(0xFFD90000), Color.Black, Color(0xFFFCDC04), Color(0xFFD90000))
            cols.forEachIndexed { i, c -> drawRect(c, Offset(0f, i * h), Size(size.width, h + 0.5f)) }
            drawCircle(Color.White, size.minDimension * 0.14f, center)
        }
        "RWF" -> {
            drawRect(Color(0xFF00A1DE), Offset.Zero, Size(size.width, size.height * 0.50f))
            drawRect(Color(0xFFFAD201), Offset(0f, size.height * 0.50f), Size(size.width, size.height * 0.25f))
            drawRect(Color(0xFF20603D), Offset(0f, size.height * 0.75f), Size(size.width, size.height * 0.26f))
            drawCircle(Color(0xFFE5BE01), size.minDimension * 0.09f, Offset(size.width * 0.76f, size.height * 0.25f))
        }
        "BIF" -> {
            drawRect(Color(0xFFCE1126))
            drawLine(Color.White, Offset.Zero, Offset(size.width, size.height), size.minDimension * 0.14f)
            drawLine(Color.White, Offset(size.width, 0f), Offset(0f, size.height), size.minDimension * 0.14f)
            drawCircle(Color.White, size.minDimension * 0.20f, center)
            drawCircle(Color(0xFF1EB53A), size.minDimension * 0.07f, center)
        }
        "MUR" -> {
            val h = size.height / 4f
            drawRect(Color(0xFFEA2839), Offset(0f, 0f), Size(size.width, h))
            drawRect(Color(0xFF1A206D), Offset(0f, h), Size(size.width, h))
            drawRect(Color(0xFFFFD500), Offset(0f, h * 2), Size(size.width, h))
            drawRect(Color(0xFF00A551), Offset(0f, h * 3), Size(size.width, h + 1f))
        }
        "SCR" -> {
            drawRect(Color(0xFF003D88))
            val y = Path().apply { moveTo(0f, size.height); lineTo(size.width * 0.65f, 0f); lineTo(size.width, 0f); lineTo(size.width, size.height); close() }
            drawPath(y, Color(0xFFFCD955))
            val r = Path().apply { moveTo(0f, size.height); lineTo(size.width, size.height * 0.28f); lineTo(size.width, size.height); close() }
            drawPath(r, Color(0xFFD92223))
            val g = Path().apply { moveTo(0f, size.height); lineTo(size.width, size.height * 0.72f); lineTo(size.width, size.height); close() }
            drawPath(g, Color(0xFF007A3A))
        }
        "BWP" -> {
            drawRect(Color(0xFF6DA9D2))
            drawRect(Color.White, Offset(0f, size.height * 0.36f), Size(size.width, size.height * 0.28f))
            drawRect(Color.Black, Offset(0f, size.height * 0.42f), Size(size.width, size.height * 0.16f))
        }
        "NAD" -> drawDiagonalBandFlag(Color(0xFF003580), Color(0xFFD21034), Color.White, Color(0xFFFFCE00))
        "ZMW" -> {
            drawRect(Color(0xFF198A00))
            val w = size.width * 0.11f
            drawRect(Color(0xFFDE2010), Offset(size.width - w * 3f, size.height * 0.42f), Size(w, size.height * 0.58f))
            drawRect(Color.Black, Offset(size.width - w * 2f, size.height * 0.42f), Size(w, size.height * 0.58f))
            drawRect(Color(0xFFEF7D00), Offset(size.width - w, size.height * 0.42f), Size(w, size.height * 0.58f))
        }
        "MWK" -> drawHorizontalTricolor(Color.Black, Color(0xFFCE1126), Color(0xFF339E35), Color(0xFFCE1126))
        "MZN" -> drawLeftTriangleOverHorizontal(Color(0xFF007168), Color.Black, Color(0xFFFCE100), Color(0xFFD21034), Color(0xFFFCE100))
        "AOA" -> drawHorizontalBicolor(Color(0xFFCC092F), Color.Black, Color(0xFFFFCB00))
        "CDF" -> drawDiagonalBandFlag(Color(0xFF007FFF), Color(0xFFCE1021), Color(0xFFF7D618), Color(0xFFF7D618))
        "SDG" -> drawLeftTriangleOverHorizontal(Color(0xFFD21034), Color.White, Color.Black, Color(0xFF007229))
        "SSP" -> drawLeftTriangleOverHorizontal(Color.Black, Color(0xFFDA121A), Color(0xFF078930), Color(0xFF0F47AF), Color(0xFFFCDD09))
        "SOS" -> {
            drawRect(Color(0xFF4189DD))
            drawCircle(Color.White, size.minDimension * 0.19f, center)
        }
        "DJF" -> drawLeftTriangleOverHorizontal(Color(0xFF6AB2E7), null, Color(0xFF12AD2B), Color.White, Color(0xFFD7141A))
        "ERN" -> {
            drawRect(Color(0xFF12AD2B), Offset.Zero, Size(size.width, size.height * 0.5f))
            drawRect(Color(0xFF4189DD), Offset(0f, size.height * 0.5f), Size(size.width, size.height * 0.5f))
            val tri = Path().apply { moveTo(0f, 0f); lineTo(size.width * 0.72f, center.y); lineTo(0f, size.height); close() }
            drawPath(tri, Color(0xFFEA0437))
            drawCircle(Color(0xFFFFC726), size.minDimension * 0.09f, Offset(size.width * 0.22f, center.y))
        }
        "GMD" -> {
            drawRect(Color(0xFFCE1126), Offset.Zero, Size(size.width, size.height * 0.34f))
            drawRect(Color.White, Offset(0f, size.height * 0.34f), Size(size.width, size.height * 0.32f))
            drawRect(Color(0xFF0C1C8C), Offset(0f, size.height * 0.39f), Size(size.width, size.height * 0.22f))
            drawRect(Color(0xFF3A7728), Offset(0f, size.height * 0.66f), Size(size.width, size.height * 0.35f))
        }
        "GNF" -> drawVerticalTricolor(Color(0xFFCE1126), Color(0xFFFCD116), Color(0xFF009460))
        "SLE" -> drawHorizontalTricolor(Color(0xFF1EB53A), Color.White, Color(0xFF0072C6))
        "LRD" -> {
            val sh = size.height / 7f
            for (i in 0 until 7) {
                drawRect(if (i % 2 == 0) Color(0xFFBF0A30) else Color.White, Offset(0f, i * sh), Size(size.width, sh + 0.5f))
            }
            drawRect(Color(0xFF002868), Offset.Zero, Size(size.width * 0.45f, size.height * 0.50f))
            drawCircle(Color.White, size.minDimension * 0.10f, Offset(size.width * 0.22f, size.height * 0.25f))
        }
        "MRU" -> {
            drawRect(Color(0xFF00A95C))
            drawRect(Color(0xFFD01C1F), Offset.Zero, Size(size.width, size.height * 0.16f))
            drawRect(Color(0xFFD01C1F), Offset(0f, size.height * 0.84f), Size(size.width, size.height * 0.17f))
            drawCircle(Color(0xFFFFD700), size.minDimension * 0.18f, center)
            drawCircle(Color(0xFF00A95C), size.minDimension * 0.15f, Offset(center.x, center.y - size.height * 0.06f))
        }
        "CVE" -> {
            drawRect(Color(0xFF003893))
            drawRect(Color.White, Offset(0f, size.height * 0.52f), Size(size.width, size.height * 0.20f))
            drawRect(Color(0xFFCF2027), Offset(0f, size.height * 0.58f), Size(size.width, size.height * 0.08f))
            drawCircle(Color(0xFFF7D116), size.minDimension * 0.16f, Offset(size.width * 0.36f, size.height * 0.62f), style = Stroke(width = size.minDimension * 0.04f))
        }
        "STN" -> drawLeftTriangleOverHorizontal(Color(0xFF12AD2B), Color(0xFFFFCE00), Color(0xFF12AD2B), Color(0xFFD21034))
        "MGA" -> {
            drawRect(Color.White, Offset.Zero, Size(size.width * 0.34f, size.height))
            drawRect(Color(0xFFFC3D32), Offset(size.width * 0.34f, 0f), Size(size.width * 0.67f, size.height * 0.50f))
            drawRect(Color(0xFF007E3A), Offset(size.width * 0.34f, size.height * 0.50f), Size(size.width * 0.67f, size.height * 0.50f))
        }
        "KMF" -> {
            val h = size.height / 4f
            drawRect(Color(0xFFFFC61E), Offset(0f, 0f), Size(size.width, h))
            drawRect(Color.White, Offset(0f, h), Size(size.width, h))
            drawRect(Color(0xFFCE1126), Offset(0f, h * 2), Size(size.width, h))
            drawRect(Color(0xFF3A75C4), Offset(0f, h * 3), Size(size.width, h + 1f))
            val tri = Path().apply { moveTo(0f, 0f); lineTo(size.width * 0.45f, center.y); lineTo(0f, size.height); close() }
            drawPath(tri, Color(0xFF3D8E33))
            drawCircle(Color.White, size.minDimension * 0.08f, Offset(size.width * 0.16f, center.y))
        }
        "SZL" -> {
            drawRect(Color(0xFF3E5EB9))
            drawRect(Color(0xFFFFD900), Offset(0f, size.height * 0.18f), Size(size.width, size.height * 0.64f))
            drawRect(Color(0xFFB10C0C), Offset(0f, size.height * 0.25f), Size(size.width, size.height * 0.50f))
            drawCircle(Color.White, size.minDimension * 0.13f, center)
        }
        "LSL" -> drawHorizontalTricolor(Color(0xFF00209F), Color.White, Color(0xFF009543), Color.Black)
        "ZWG" -> {
            drawLeftTriangleOverHorizontal(Color(0xFF319208), Color(0xFFFFD200), Color(0xFFDE2010), Color.White, Color(0xFFDE2010))
        }
        "XOF" -> drawVerticalTricolor(Color(0xFF009E60), Color(0xFFFCD116), Color(0xFFCE1126))
        "XAF" -> drawVerticalTricolor(Color(0xFF007A5E), Color(0xFFCE1126), Color(0xFFFCD116))

        // Oceania
        "AUD" -> drawUnionCanton(Color(0xFF00008B), starColor = Color.White)
        "NZD" -> drawUnionCanton(Color(0xFF00008B), starColor = Color(0xFFCC142B))
        "FJD" -> drawUnionCanton(Color(0xFF68BFE5), fimbriated = true)
        "PGK" -> {
            val top = Path().apply { moveTo(0f, 0f); lineTo(size.width, 0f); lineTo(size.width, size.height); close() }
            val bot = Path().apply { moveTo(0f, 0f); lineTo(size.width, size.height); lineTo(0f, size.height); close() }
            drawPath(top, Color(0xFFCE1126))
            drawPath(bot, Color.Black)
            drawCircle(Color(0xFFFCD116), size.minDimension * 0.12f, Offset(size.width * 0.72f, size.height * 0.30f))
        }
        "WST" -> {
            drawRect(Color(0xFFCE1126))
            drawRect(Color(0xFF002B7F), Offset.Zero, Size(size.width * 0.50f, size.height * 0.50f))
            drawCircle(Color.White, size.minDimension * 0.05f, Offset(size.width * 0.25f, size.height * 0.16f))
            drawCircle(Color.White, size.minDimension * 0.05f, Offset(size.width * 0.25f, size.height * 0.36f))
            drawCircle(Color.White, size.minDimension * 0.05f, Offset(size.width * 0.16f, size.height * 0.25f))
        }
        "TOP" -> {
            drawRect(Color(0xFFC10000))
            drawRect(Color.White, Offset.Zero, Size(size.width * 0.44f, size.height * 0.48f))
            drawLine(Color(0xFFC10000), Offset(size.width * 0.22f, size.height * 0.10f), Offset(size.width * 0.22f, size.height * 0.38f), size.minDimension * 0.09f)
            drawLine(Color(0xFFC10000), Offset(size.width * 0.10f, size.height * 0.24f), Offset(size.width * 0.34f, size.height * 0.24f), size.minDimension * 0.09f)
        }
        "VUV" -> drawLeftTriangleOverHorizontal(Color(0xFFD21034), Color.Black, Color(0xFF009543), Color.Black, Color(0xFFFDCE12))
        "SBD" -> drawDiagonalBandFlag(Color(0xFF0051BA), Color(0xFFFCD116), null, Color.White)
        "XPF" -> drawVerticalTricolor(Color(0xFF002395), Color.White, Color(0xFFED2939))
        else -> return false
    }
    return true
}

private fun DrawScope.drawSwissFlag() {
    drawRect(Color(0xFFFF0000))
    val arm = size.minDimension * 0.28f
    val thick = size.minDimension * 0.17f
    drawLine(Color.White, Offset(center.x - arm, center.y), Offset(center.x + arm, center.y), thick)
    drawLine(Color.White, Offset(center.x, center.y - arm), Offset(center.x, center.y + arm), thick)
}

private fun DrawScope.drawChinaFlag() {
    drawRect(Color(0xFFDE2910))
    val gold = Color(0xFFFFDE00)
    drawCircle(gold, size.minDimension * 0.11f, Offset(size.width * 0.28f, size.height * 0.34f))
    val r = size.minDimension * 0.035f
    drawCircle(gold, r, Offset(size.width * 0.45f, size.height * 0.22f))
    drawCircle(gold, r, Offset(size.width * 0.50f, size.height * 0.32f))
    drawCircle(gold, r, Offset(size.width * 0.49f, size.height * 0.43f))
    drawCircle(gold, r, Offset(size.width * 0.43f, size.height * 0.52f))
}

private fun DrawScope.drawBrazilFlag() {
    drawRect(Color(0xFF009C3B))
    val diamond = Path().apply {
        moveTo(center.x, size.height * 0.18f)
        lineTo(size.width * 0.84f, center.y)
        lineTo(center.x, size.height * 0.82f)
        lineTo(size.width * 0.16f, center.y)
        close()
    }
    drawPath(diamond, Color(0xFFFFDF00))
    drawCircle(Color(0xFF002776), size.minDimension * 0.16f, center)
}

private fun DrawScope.drawSouthAfricaFlag() {
    drawHorizontalBicolor(Color(0xFFE03C31), Color(0xFF001489))
    drawLine(Color.White, Offset(0f, 0f), center, size.minDimension * 0.26f)
    drawLine(Color.White, Offset(0f, size.height), center, size.minDimension * 0.26f)
    drawLine(Color.White, center, Offset(size.width, center.y), size.minDimension * 0.26f)
    drawLine(Color(0xFF007749), Offset(0f, 0f), center, size.minDimension * 0.16f)
    drawLine(Color(0xFF007749), Offset(0f, size.height), center, size.minDimension * 0.16f)
    drawLine(Color(0xFF007749), center, Offset(size.width, center.y), size.minDimension * 0.16f)
}
