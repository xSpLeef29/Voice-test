package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.model.ArabDialect
import com.example.model.VoiceArchetype
import com.example.ui.theme.ObsidianDeep
import kotlin.math.abs

private data class CartoonPalette(
    val bgTop: Color,
    val bgBottom: Color,
    val skin: Color,
    val skinShadow: Color,
    val hair: Color,
    val outfit: Color,
    val outfitAccent: Color,
    val cheekTint: Color
)

@Composable
fun CartoonCharacterAvatar(
    archetype: VoiceArchetype,
    dialect: ArabDialect = ArabDialect.MSA,
    seedKey: String = archetype.name,
    accentColor: Color = Color(0xFFF5B041),
    modifier: Modifier = Modifier
) {
    val hash = remember(seedKey) { abs(seedKey.hashCode()) }

    val isGulf = dialect == ArabDialect.SA ||
        dialect == ArabDialect.AE ||
        dialect == ArabDialect.KW ||
        dialect == ArabDialect.QA ||
        dialect == ArabDialect.BH ||
        dialect == ArabDialect.OM

    val isSudanOrDeepBronze = dialect == ArabDialect.SD || dialect == ArabDialect.YE

    val palette = remember(archetype, dialect, hash, accentColor) {
        val skinTones = if (isSudanOrDeepBronze) {
            listOf(
                Color(0xFFC58C64) to Color(0xFFA86F4B),
                Color(0xFFB47852) to Color(0xFF945E3D)
            )
        } else {
            listOf(
                Color(0xFFF4C9A7) to Color(0xFFE0AC86),
                Color(0xFFE8B994) to Color(0xFFD09C74),
                Color(0xFFDFAB83) to Color(0xFFC48C64)
            )
        }
        val (skin, skinShadow) = skinTones[hash % skinTones.size]

        val hairColor = when (archetype) {
            VoiceArchetype.ELDER_MAN, VoiceArchetype.ELDER_WOMAN -> Color(0xFFD6DAE2)
            else -> when (hash % 3) {
                0 -> Color(0xFF1F1B24)
                1 -> Color(0xFF2D221E)
                else -> Color(0xFF3A2921)
            }
        }

        val outfitColor = when (archetype) {
            VoiceArchetype.BOY -> Color(0xFF1E293B)
            VoiceArchetype.GIRL -> Color(0xFF331D2C)
            VoiceArchetype.ELDER_MAN, VoiceArchetype.ELDER_WOMAN -> Color(0xFF1C1917)
            else -> Color(0xFF131926)
        }

        CartoonPalette(
            bgTop = accentColor.copy(alpha = 0.28f),
            bgBottom = ObsidianDeep,
            skin = skin,
            skinShadow = skinShadow,
            hair = hairColor,
            outfit = outfitColor,
            outfitAccent = accentColor,
            cheekTint = Color(0xFFE57373)
        )
    }

    val hairPath = remember { Path() }
    val beardPath = remember { Path() }
    val smilePath = remember { Path() }
    val shawlPath = remember { Path() }

    Box(
        modifier = modifier.background(
            Brush.radialGradient(listOf(palette.bgTop, palette.bgBottom))
        )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f

            // Ambient backdrop aura behind character
            drawCircle(
                color = palette.outfitAccent.copy(alpha = 0.14f),
                radius = w * 0.40f,
                center = Offset(cx, h * 0.48f)
            )

            // 1. Shoulders & outfit silhouette
            val shoulderW = when (archetype) {
                VoiceArchetype.BOY, VoiceArchetype.GIRL -> w * 0.54f
                else -> w * 0.66f
            }
            val shoulderTop = when (archetype) {
                VoiceArchetype.BOY, VoiceArchetype.GIRL -> h * 0.72f
                else -> h * 0.69f
            }
            drawRoundRect(
                color = palette.outfit,
                topLeft = Offset(cx - shoulderW / 2f, shoulderTop),
                size = Size(shoulderW, h * 0.36f),
                cornerRadius = CornerRadius(w * 0.22f, w * 0.22f)
            )
            // Gold collar/bisht V-trim
            drawLine(
                color = palette.outfitAccent.copy(alpha = 0.85f),
                start = Offset(cx - shoulderW * 0.18f, shoulderTop + h * 0.02f),
                end = Offset(cx, h * 0.88f),
                strokeWidth = w * 0.028f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = palette.outfitAccent.copy(alpha = 0.85f),
                start = Offset(cx + shoulderW * 0.18f, shoulderTop + h * 0.02f),
                end = Offset(cx, h * 0.88f),
                strokeWidth = w * 0.028f,
                cap = StrokeCap.Round
            )

            // 2. Back hair / Hijab / Ghutra drape layer (behind face)
            val useGulfGhutra = isGulf && (archetype == VoiceArchetype.ELDER_MAN || (archetype == VoiceArchetype.YOUNG_MAN && hash % 2 == 0))
            val useHijabOrShawl = archetype == VoiceArchetype.ELDER_WOMAN ||
                (archetype == VoiceArchetype.YOUNG_WOMAN && (isGulf || hash % 2 == 0))

            if (useGulfGhutra) {
                shawlPath.reset()
                shawlPath.moveTo(cx - w * 0.26f, h * 0.24f)
                shawlPath.quadraticTo(cx, h * 0.13f, cx + w * 0.26f, h * 0.24f)
                shawlPath.lineTo(cx + w * 0.31f, h * 0.78f)
                shawlPath.lineTo(cx - w * 0.31f, h * 0.78f)
                shawlPath.close()
                drawPath(path = shawlPath, color = Color(0xFFF3EFE6))
            } else if (useHijabOrShawl) {
                shawlPath.reset()
                shawlPath.moveTo(cx - w * 0.28f, h * 0.26f)
                shawlPath.quadraticTo(cx, h * 0.14f, cx + w * 0.28f, h * 0.26f)
                shawlPath.lineTo(cx + w * 0.32f, h * 0.82f)
                shawlPath.lineTo(cx - w * 0.32f, h * 0.82f)
                shawlPath.close()
                val hijabColor = if (archetype == VoiceArchetype.ELDER_WOMAN) {
                    Color(0xFF28202E)
                } else {
                    Color(0xFF1F2738)
                }
                drawPath(path = shawlPath, color = hijabColor)
                drawPath(
                    path = shawlPath,
                    color = palette.outfitAccent.copy(alpha = 0.60f),
                    style = Stroke(width = w * 0.020f)
                )
            } else if (archetype == VoiceArchetype.GIRL || archetype == VoiceArchetype.YOUNG_WOMAN || archetype == VoiceArchetype.HOST_PRO) {
                // Stylish twin buns or flowing back hair
                if (archetype == VoiceArchetype.GIRL) {
                    drawCircle(
                        color = palette.hair,
                        radius = w * 0.105f,
                        center = Offset(cx - w * 0.22f, h * 0.24f)
                    )
                    drawCircle(
                        color = palette.hair,
                        radius = w * 0.105f,
                        center = Offset(cx + w * 0.22f, h * 0.24f)
                    )
                    // Gold hair ribbons
                    drawCircle(
                        color = palette.outfitAccent,
                        radius = w * 0.036f,
                        center = Offset(cx - w * 0.17f, h * 0.28f)
                    )
                    drawCircle(
                        color = palette.outfitAccent,
                        radius = w * 0.036f,
                        center = Offset(cx + w * 0.17f, h * 0.28f)
                    )
                } else {
                    drawRoundRect(
                        color = palette.hair,
                        topLeft = Offset(cx - w * 0.26f, h * 0.24f),
                        size = Size(w * 0.52f, h * 0.42f),
                        cornerRadius = CornerRadius(w * 0.24f, w * 0.24f)
                    )
                }
            }

            // 3. Neck
            drawRoundRect(
                color = palette.skinShadow,
                topLeft = Offset(cx - w * 0.075f, h * 0.58f),
                size = Size(w * 0.15f, h * 0.15f),
                cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
            )

            // 4. Ears
            val earY = h * 0.47f
            val earRx = w * 0.048f
            if (!useHijabOrShawl && !useGulfGhutra) {
                drawCircle(color = palette.skinShadow, radius = earRx, center = Offset(cx - w * 0.21f, earY))
                drawCircle(color = palette.skinShadow, radius = earRx, center = Offset(cx + w * 0.21f, earY))
            }

            // 5. Head contour (larger rounder head for kids, sleeker oval for adults)
            val headW = when (archetype) {
                VoiceArchetype.BOY, VoiceArchetype.GIRL -> w * 0.44f
                else -> w * 0.41f
            }
            val headH = when (archetype) {
                VoiceArchetype.BOY, VoiceArchetype.GIRL -> h * 0.40f
                else -> h * 0.43f
            }
            val headTop = when (archetype) {
                VoiceArchetype.BOY, VoiceArchetype.GIRL -> h * 0.24f
                else -> h * 0.22f
            }
            drawOval(
                color = palette.skin,
                topLeft = Offset(cx - headW / 2f, headTop),
                size = Size(headW, headH)
            )

            // 6. Rosy cheeks (especially cute on kids & warm grandmas)
            val cheekAlpha = when (archetype) {
                VoiceArchetype.BOY, VoiceArchetype.GIRL -> 0.34f
                VoiceArchetype.GIRL, VoiceArchetype.ELDER_WOMAN -> 0.26f
                else -> 0.14f
            }
            val cheekY = headTop + headH * 0.62f
            drawCircle(
                color = palette.cheekTint.copy(alpha = cheekAlpha),
                radius = w * 0.05f,
                center = Offset(cx - w * 0.12f, cheekY)
            )
            drawCircle(
                color = palette.cheekTint.copy(alpha = cheekAlpha),
                radius = w * 0.05f,
                center = Offset(cx + w * 0.12f, cheekY)
            )

            // 7. Eyes & Catchlights + Eyebrows
            val eyeY = headTop + headH * 0.47f
            val eyeOffset = w * 0.088f
            val eyeRadius = when (archetype) {
                VoiceArchetype.BOY, VoiceArchetype.GIRL -> w * 0.036f
                else -> w * 0.028f
            }
            // Eye whites & dark iris
            drawCircle(color = Color(0xFF1A1619), radius = eyeRadius, center = Offset(cx - eyeOffset, eyeY))
            drawCircle(color = Color(0xFF1A1619), radius = eyeRadius, center = Offset(cx + eyeOffset, eyeY))
            // Sparkle catchlight
            drawCircle(
                color = Color.White,
                radius = eyeRadius * 0.36f,
                center = Offset(cx - eyeOffset + eyeRadius * 0.28f, eyeY - eyeRadius * 0.28f)
            )
            drawCircle(
                color = Color.White,
                radius = eyeRadius * 0.36f,
                center = Offset(cx + eyeOffset + eyeRadius * 0.28f, eyeY - eyeRadius * 0.28f)
            )

            // Eyebrows
            val browY = eyeY - w * 0.068f
            val browColor = if (archetype == VoiceArchetype.ELDER_MAN || archetype == VoiceArchetype.ELDER_WOMAN) {
                Color(0xFFC9CDD6)
            } else palette.hair
            drawLine(
                color = browColor,
                start = Offset(cx - eyeOffset - w * 0.042f, browY),
                end = Offset(cx - eyeOffset + w * 0.038f, browY - h * 0.01f),
                strokeWidth = w * 0.024f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = browColor,
                start = Offset(cx + eyeOffset - w * 0.038f, browY - h * 0.01f),
                end = Offset(cx + eyeOffset + w * 0.042f, browY),
                strokeWidth = w * 0.024f,
                cap = StrokeCap.Round
            )

            // Subtle eyelashes on female characters
            if (archetype == VoiceArchetype.GIRL || archetype == VoiceArchetype.YOUNG_WOMAN ||
                archetype == VoiceArchetype.ELDER_WOMAN || archetype == VoiceArchetype.HOST_PRO
            ) {
                drawLine(
                    color = Color(0xFF1A1619),
                    start = Offset(cx - eyeOffset - eyeRadius, eyeY - eyeRadius * 0.4f),
                    end = Offset(cx - eyeOffset - eyeRadius * 1.45f, eyeY - eyeRadius * 0.9f),
                    strokeWidth = w * 0.014f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFF1A1619),
                    start = Offset(cx + eyeOffset + eyeRadius, eyeY - eyeRadius * 0.4f),
                    end = Offset(cx + eyeOffset + eyeRadius * 1.45f, eyeY - eyeRadius * 0.9f),
                    strokeWidth = w * 0.014f,
                    cap = StrokeCap.Round
                )
            }

            // Nose dot
            drawCircle(
                color = palette.skinShadow,
                radius = w * 0.018f,
                center = Offset(cx, headTop + headH * 0.62f)
            )

            // 8. Elder Glasses (gold thin rims)
            if (archetype == VoiceArchetype.ELDER_MAN || archetype == VoiceArchetype.ELDER_WOMAN) {
                val glassR = w * 0.068f
                drawCircle(
                    color = palette.outfitAccent,
                    radius = glassR,
                    center = Offset(cx - eyeOffset, eyeY),
                    style = Stroke(width = w * 0.016f)
                )
                drawCircle(
                    color = palette.outfitAccent,
                    radius = glassR,
                    center = Offset(cx + eyeOffset, eyeY),
                    style = Stroke(width = w * 0.016f)
                )
                drawLine(
                    color = palette.outfitAccent,
                    start = Offset(cx - eyeOffset + glassR, eyeY),
                    end = Offset(cx + eyeOffset - glassR, eyeY),
                    strokeWidth = w * 0.016f
                )
            }

            // 9. Facial Hair (Beard / Mustache for Young Men, Narrators, Elders)
            if (archetype == VoiceArchetype.ELDER_MAN) {
                beardPath.reset()
                beardPath.moveTo(cx - headW * 0.44f, headTop + headH * 0.58f)
                beardPath.quadraticTo(cx, headTop + headH * 1.18f, cx + headW * 0.44f, headTop + headH * 0.58f)
                beardPath.quadraticTo(cx, headTop + headH * 0.78f, cx - headW * 0.44f, headTop + headH * 0.58f)
                beardPath.close()
                drawPath(path = beardPath, color = Color(0xFFE0E4EC))
            } else if ((archetype == VoiceArchetype.YOUNG_MAN || archetype == VoiceArchetype.NARRATOR_PRO) && hash % 4 != 3) {
                beardPath.reset()
                beardPath.moveTo(cx - headW * 0.42f, headTop + headH * 0.62f)
                beardPath.quadraticTo(cx, headTop + headH * 1.04f, cx + headW * 0.42f, headTop + headH * 0.62f)
                beardPath.quadraticTo(cx, headTop + headH * 0.86f, cx - headW * 0.42f, headTop + headH * 0.62f)
                beardPath.close()
                drawPath(path = beardPath, color = palette.hair.copy(alpha = 0.82f))
            }

            // 10. Expressive Smile
            val mouthY = headTop + headH * 0.75f
            val mouthSpan = when (archetype) {
                VoiceArchetype.BOY, VoiceArchetype.GIRL -> w * 0.075f
                else -> w * 0.062f
            }
            smilePath.reset()
            smilePath.moveTo(cx - mouthSpan, mouthY)
            smilePath.quadraticTo(cx, mouthY + h * 0.06f, cx + mouthSpan, mouthY)
            drawPath(
                path = smilePath,
                color = if (archetype == VoiceArchetype.ELDER_MAN) Color(0xFF4A2C2A) else Color(0xFF6B2D2B),
                style = Stroke(width = w * 0.022f, cap = StrokeCap.Round)
            )

            // 11. Front Hair / Iqal / Cap Crown
            if (useGulfGhutra) {
                // Crisp black Iqal double ring resting on white Ghutra
                drawRoundRect(
                    color = Color(0xFF141418),
                    topLeft = Offset(cx - w * 0.22f, headTop - h * 0.055f),
                    size = Size(w * 0.44f, h * 0.075f),
                    cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
                )
                drawLine(
                    color = palette.outfitAccent.copy(alpha = 0.65f),
                    start = Offset(cx - w * 0.19f, headTop - h * 0.02f),
                    end = Offset(cx + w * 0.19f, headTop - h * 0.02f),
                    strokeWidth = w * 0.012f
                )
            } else if (!useHijabOrShawl) {
                hairPath.reset()
                when (archetype) {
                    VoiceArchetype.BOY -> {
                        // Playful ruffled cartoon hair tuft
                        hairPath.moveTo(cx - w * 0.21f, headTop + h * 0.12f)
                        hairPath.quadraticTo(cx - w * 0.14f, headTop - h * 0.09f, cx - w * 0.02f, headTop - h * 0.04f)
                        hairPath.quadraticTo(cx + w * 0.06f, headTop - h * 0.12f, cx + w * 0.18f, headTop + h * 0.04f)
                        hairPath.quadraticTo(cx + w * 0.24f, headTop + h * 0.12f, cx + w * 0.19f, headTop + h * 0.16f)
                        hairPath.quadraticTo(cx, headTop + h * 0.07f, cx - w * 0.21f, headTop + h * 0.12f)
                        hairPath.close()
                    }
                    VoiceArchetype.GIRL, VoiceArchetype.YOUNG_WOMAN, VoiceArchetype.HOST_PRO -> {
                        // Smooth curved side-parted bangs
                        hairPath.moveTo(cx - w * 0.22f, headTop + h * 0.17f)
                        hairPath.quadraticTo(cx - w * 0.16f, headTop - h * 0.06f, cx, headTop - h * 0.04f)
                        hairPath.quadraticTo(cx + w * 0.18f, headTop - h * 0.06f, cx + w * 0.22f, headTop + h * 0.17f)
                        hairPath.quadraticTo(cx + w * 0.05f, headTop + h * 0.07f, cx - w * 0.22f, headTop + h * 0.17f)
                        hairPath.close()
                    }
                    else -> {
                        // Stylish adult male hair wave
                        hairPath.moveTo(cx - w * 0.21f, headTop + h * 0.14f)
                        hairPath.quadraticTo(cx - w * 0.18f, headTop - h * 0.07f, cx, headTop - h * 0.05f)
                        hairPath.quadraticTo(cx + w * 0.18f, headTop - h * 0.07f, cx + w * 0.21f, headTop + h * 0.14f)
                        hairPath.quadraticTo(cx, headTop + h * 0.06f, cx - w * 0.21f, headTop + h * 0.14f)
                        hairPath.close()
                    }
                }
                drawPath(path = hairPath, color = palette.hair)
            }

            // 12. Studio Headphones & Boom Mic for Pro Narrators & Hosts
            if (archetype == VoiceArchetype.NARRATOR_PRO || archetype == VoiceArchetype.HOST_PRO) {
                drawArc(
                    color = palette.outfitAccent,
                    startAngle = 190f,
                    sweepAngle = 160f,
                    useCenter = false,
                    topLeft = Offset(cx - w * 0.25f, headTop - h * 0.06f),
                    size = Size(w * 0.50f, h * 0.36f),
                    style = Stroke(width = w * 0.032f, cap = StrokeCap.Round)
                )
                // Ear cups
                drawRoundRect(
                    color = Color(0xFF1A1E29),
                    topLeft = Offset(cx - w * 0.28f, earY - h * 0.075f),
                    size = Size(w * 0.075f, h * 0.15f),
                    cornerRadius = CornerRadius(w * 0.035f, w * 0.035f)
                )
                drawRoundRect(
                    color = Color(0xFF1A1E29),
                    topLeft = Offset(cx + w * 0.205f, earY - h * 0.075f),
                    size = Size(w * 0.075f, h * 0.15f),
                    cornerRadius = CornerRadius(w * 0.035f, w * 0.035f)
                )
                // Gold mic boom curving toward mouth
                drawLine(
                    color = palette.outfitAccent,
                    start = Offset(cx - w * 0.23f, earY + h * 0.04f),
                    end = Offset(cx - w * 0.08f, mouthY + h * 0.02f),
                    strokeWidth = w * 0.018f,
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = palette.outfitAccent,
                    radius = w * 0.026f,
                    center = Offset(cx - w * 0.07f, mouthY + h * 0.02f)
                )
            }
        }
    }
}
