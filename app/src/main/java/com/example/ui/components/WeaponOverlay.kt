package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import com.example.game.GunsmithLoadout
import com.example.game.WeaponSilhouette
import com.example.game.WeaponSpec
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldHeal
import com.example.ui.theme.GoldRank
import kotlin.math.min

@Composable
fun FirstPersonWeaponAndReticle(
    weapon: WeaponSpec,
    recoilAmount: Float,
    muzzleFlashAlpha: Float,
    hitMarkerAlpha: Float,
    isTargetLocked: Boolean,
    isHeadshotLocked: Boolean,
    isAdsActive: Boolean,
    isReloading: Boolean,
    isHealingLocked: Boolean,
    loadout: GunsmithLoadout = GunsmithLoadout(),
    tracerAlpha: Float = 0f,
    isHeadshotHit: Boolean = false,
    modifier: Modifier = Modifier
) {
    val smoothRecoil by animateFloatAsState(
        targetValue = recoilAmount,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 480f),
        label = "recoil"
    )
    val smoothReloadTilt by animateFloatAsState(
        targetValue = if (isReloading) 26f else if (isHealingLocked) 36f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "reload_tilt"
    )
    val smoothAdsScale by animateFloatAsState(
        targetValue = if (isAdsActive) 1.0f else 0.0f,
        animationSpec = tween(durationMillis = 160),
        label = "ads"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height / 2f

        val adsShiftX = smoothAdsScale * (size.width * 0.14f)
        val adsShiftY = smoothAdsScale * (size.height * 0.08f)
        val weaponOriginX = size.width * 0.67f - adsShiftX + (smoothRecoil * 16f)
        val weaponOriginY = size.height * 0.96f + adsShiftY + (smoothRecoil * 22f)

        // Tactical Laser Sight beam from muzzle directly to center reticle
        val laserColor = loadout.laser.beamColor
        if (laserColor != null && !isReloading && !isHealingLocked) {
            val laserStart = Offset(weaponOriginX - 210f, weaponOriginY - 195f)
            drawLine(
                color = laserColor.copy(alpha = 0.42f),
                start = laserStart,
                end = Offset(cx, cy),
                strokeWidth = 3f,
                cap = StrokeCap.Round
            )
            drawCircle(
                color = laserColor,
                radius = 5f,
                center = Offset(cx, cy)
            )
        }

        // Dynamic Bullet Tracer streak
        if (tracerAlpha > 0.04f) {
            val start = Offset(weaponOriginX - 235f, weaponOriginY - 215f)
            drawLine(
                color = weapon.muzzleColor.copy(alpha = tracerAlpha * 0.85f),
                start = start,
                end = Offset(cx, cy),
                strokeWidth = 7f * tracerAlpha,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White.copy(alpha = tracerAlpha),
                start = start,
                end = Offset(cx, cy),
                strokeWidth = 2.8f * tracerAlpha,
                cap = StrokeCap.Round
            )
        }

        if (tracerAlpha > 0.01f) {
            // Bullet head travels muzzle -> exact crosshair centre, no spread.
            val bulletStart = Offset(weaponOrigin.x - 235f, weaponOrigin.y - 215f)
            val exactCrosshair = Offset(cx, cy)
            val bulletProgress = ((1f - tracerAlpha) * 2.2f).coerceIn(0f, 1f)
            val bulletHead = Offset(
                bulletStart.x + (exactCrosshair.x - bulletStart.x) * bulletProgress,
                bulletStart.y + (exactCrosshair.y - bulletStart.y) * bulletProgress
            )
            val trailProgress = maxOf(0f, bulletProgress - 0.22f)
            val trailStart = Offset(
                bulletStart.x + (exactCrosshair.x - bulletStart.x) * trailProgress,
                bulletStart.y + (exactCrosshair.y - bulletStart.y) * trailProgress
            )
            drawLine(weapon.muzzleColor.copy(alpha = 0.95f), trailStart, bulletHead, strokeWidth = 7f, cap = StrokeCap.Round)
            drawCircle(Color.White, radius = 7f, center = bulletHead)
            drawCircle(weapon.muzzleColor, radius = 11f, center = bulletHead, alpha = 0.55f)
            if (bulletProgress > 0.92f) {
                drawCircle(weapon.muzzleColor, radius = 16f, center = exactCrosshair, style = Stroke(width = 3f))
            }
        }

        // Sniper / ADS tactical optic vignette
        if (isAdsActive && weapon.silhouette == WeaponSilhouette.SNIPER_BOLT) {
            drawSniperScopeOverlay(cx, cy, size)
        } else {
            drawCrosshairReticle(
                cx = cx,
                cy = cy,
                spreadPx = (weapon.spreadDeg * 5.2f) + (smoothRecoil * 24f) - (smoothAdsScale * 8f),
                isTargetLocked = isTargetLocked,
                isHeadshotLocked = isHeadshotLocked,
                isHealingLocked = isHealingLocked,
                hitMarkerAlpha = hitMarkerAlpha,
                isHeadshotHit = isHeadshotHit,
                accentColor = weapon.accentColor
            )
        }

        rotate(degrees = smoothReloadTilt + (-smoothRecoil * 9f), pivot = Offset(weaponOriginX, weaponOriginY)) {
            translate(left = weaponOriginX, top = weaponOriginY) {
                if (muzzleFlashAlpha > 0.05f) {
                    drawMuzzleFlash(
                        muzzleColor = weapon.muzzleColor,
                        alpha = muzzleFlashAlpha,
                        silhouette = weapon.silhouette,
                        isPlasma = weapon.silhouette == WeaponSilhouette.PLASMA_BLASTER,
                        isSilenced = loadout.barrel.silenced
                    )
                }
                drawWeaponModel(
                    silhouette = weapon.silhouette,
                    bodyTint = loadout.skin.bodyTint,
                    accent = weapon.accentColor,
                    isAds = isAdsActive,
                    hasSuppressor = loadout.barrel.silenced
                )
            }
        }
    }
}

private fun DrawScope.drawSniperScopeOverlay(cx: Float, cy: Float, canvasSize: Size) {
    val radius = min(canvasSize.width, canvasSize.height) * 0.42f
    drawRect(color = Color.Black.copy(alpha = 0.72f))
    drawCircle(color = Color.Transparent, radius = radius, center = Offset(cx, cy))
    drawCircle(
        color = ElectricCyan.copy(alpha = 0.85f),
        radius = radius,
        center = Offset(cx, cy),
        style = Stroke(width = 4f)
    )
    drawLine(Color.Black.copy(alpha = 0.9f), Offset(cx - radius, cy), Offset(cx + radius, cy), 3f)
    drawLine(Color.Black.copy(alpha = 0.9f), Offset(cx, cy - radius), Offset(cx, cy + radius), 3f)
    for (i in -3..3) {
        if (i == 0) continue
        drawCircle(ElectricCyan, radius = 4f, center = Offset(cx + i * 38f, cy))
        drawCircle(ElectricCyan, radius = 4f, center = Offset(cx, cy + i * 38f))
    }
    drawCircle(CrimsonAlert, radius = 6f, center = Offset(cx, cy))
}

private fun DrawScope.drawCrosshairReticle(
    cx: Float,
    cy: Float,
    spreadPx: Float,
    isTargetLocked: Boolean,
    isHeadshotLocked: Boolean,
    isHealingLocked: Boolean,
    hitMarkerAlpha: Float,
    isHeadshotHit: Boolean,
    accentColor: Color
) {
    val gap = spreadPx.coerceIn(10f, 54f)
    val lineLen = 16f
    val color = when {
        isHealingLocked -> EmeraldHeal.copy(alpha = 0.7f)
        isHeadshotLocked -> GoldRank
        isTargetLocked -> ElectricCyan
        else -> accentColor.copy(alpha = 0.92f)
    }

    if (isTargetLocked && !isHealingLocked) {
        drawCircle(
            color = color.copy(alpha = 0.6f),
            radius = gap + 14f,
            center = Offset(cx, cy),
            style = Stroke(width = if (isHeadshotLocked) 3.5f else 2.5f)
        )
    }

    drawLine(color, Offset(cx - gap - lineLen, cy), Offset(cx - gap, cy), strokeWidth = 3.5f, cap = StrokeCap.Round)
    drawLine(color, Offset(cx + gap, cy), Offset(cx + gap + lineLen, cy), strokeWidth = 3.5f, cap = StrokeCap.Round)
    drawLine(color, Offset(cx, cy - gap - lineLen), Offset(cx, cy - gap), strokeWidth = 3.5f, cap = StrokeCap.Round)
    drawLine(color, Offset(cx, cy + gap), Offset(cx, cy + gap + lineLen), strokeWidth = 3.5f, cap = StrokeCap.Round)

    drawCircle(color = Color.White, radius = 3.5f, center = Offset(cx, cy))
    drawCircle(color = color, radius = 2.2f, center = Offset(cx, cy))

    if (hitMarkerAlpha > 0.04f) {
        val hmColor = if (isHeadshotHit) GoldRank.copy(alpha = hitMarkerAlpha) else Color.White.copy(alpha = hitMarkerAlpha)
        val inner = 8f
        val outer = if (isHeadshotHit) 28f else 22f
        val stroke = if (isHeadshotHit) 5.5f else 4f
        drawLine(hmColor, Offset(cx - outer, cy - outer), Offset(cx - inner, cy - inner), stroke, StrokeCap.Round)
        drawLine(hmColor, Offset(cx + outer, cy - outer), Offset(cx + inner, cy - inner), stroke, StrokeCap.Round)
        drawLine(hmColor, Offset(cx - outer, cy + outer), Offset(cx - inner, cy + inner), stroke, StrokeCap.Round)
        drawLine(hmColor, Offset(cx + outer, cy + outer), Offset(cx + inner, cy + inner), stroke, StrokeCap.Round)
    }
}

private fun DrawScope.drawMuzzleFlash(
    muzzleColor: Color,
    alpha: Float,
    silhouette: WeaponSilhouette,
    isPlasma: Boolean,
    isSilenced: Boolean
) {
    val barrelTip = when (silhouette) {
        WeaponSilhouette.PISTOL, WeaponSilhouette.HEAVY_PISTOL -> Offset(-195f, -185f)
        WeaponSilhouette.SNIPER_BOLT -> Offset(-300f, -265f)
        WeaponSilhouette.PLASMA_BLASTER -> Offset(-250f, -225f)
        else -> Offset(-265f, -240f)
    }
    val flashRadius = when {
        isSilenced -> 42f
        isPlasma -> 95f
        else -> 78f
    }
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = alpha), muzzleColor.copy(alpha = alpha * 0.7f), Color.Transparent),
            center = barrelTip,
            radius = flashRadius
        ),
        radius = flashRadius,
        center = barrelTip
    )
    if (isPlasma) {
        drawLine(
            color = ElectricCyan.copy(alpha = alpha * 0.85f),
            start = barrelTip,
            end = Offset(barrelTip.x - 190f, barrelTip.y - 165f),
            strokeWidth = 10f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawWeaponModel(
    silhouette: WeaponSilhouette,
    bodyTint: Color,
    accent: Color,
    isAds: Boolean,
    hasSuppressor: Boolean
) {
    val scale = if (isAds) 0.9f else 1.0f
    val gunMid = Color(0xFF2B3A4E)
    val gunMetal = Color(0xFF475B75)

    val body = Path().apply {
        when (silhouette) {
            WeaponSilhouette.PISTOL, WeaponSilhouette.HEAVY_PISTOL -> {
                moveTo(20f, 10f)
                lineTo(-40f, -135f)
                lineTo(-195f, -195f)
                lineTo(-180f, -155f)
                lineTo(-105f, -120f)
                lineTo(-55f, 10f)
                close()
            }
            WeaponSilhouette.PLASMA_BLASTER -> {
                moveTo(60f, 20f)
                lineTo(-20f, -120f)
                lineTo(-245f, -245f)
                lineTo(-265f, -210f)
                lineTo(-175f, -130f)
                lineTo(-130f, -130f)
                lineTo(-60f, 20f)
                close()
            }
            else -> {
                moveTo(85f * scale, 20f)
                lineTo(-25f * scale, -110f * scale)
                lineTo(-270f * scale, -250f * scale)
                lineTo(-285f * scale, -222f * scale)
                lineTo(-120f * scale, -110f * scale)
                lineTo(-45f * scale, 20f)
                close()
            }
        }
    }

    drawPath(body, color = bodyTint)
    drawPath(body, color = gunMetal, style = Stroke(width = 4f))

    // Suppressor cylinder extension when equipped
    if (hasSuppressor) {
        drawLine(
            color = Color(0xFF141E2B),
            start = Offset(-240f * scale, -236f * scale),
            end = Offset(-315f * scale, -278f * scale),
            strokeWidth = 24f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = accent.copy(alpha = 0.7f),
            start = Offset(-295f * scale, -267f * scale),
            end = Offset(-310f * scale, -276f * scale),
            strokeWidth = 10f,
            cap = StrokeCap.Round
        )
    }

    drawLine(
        color = gunMid,
        start = Offset(-35f * scale, -118f * scale),
        end = Offset(-240f * scale, -236f * scale),
        strokeWidth = 14f,
        cap = StrokeCap.Round
    )

    drawRoundRect(
        color = accent.copy(alpha = 0.92f),
        topLeft = Offset(-165f * scale, -172f * scale),
        size = Size(58f, 12f),
        cornerRadius = CornerRadius(6f, 6f)
    )

    if (silhouette == WeaponSilhouette.SNIPER_BOLT || silhouette == WeaponSilhouette.ASSAULT_MODERN || silhouette == WeaponSilhouette.BATTLE_RIFLE) {
        drawCircle(
            color = gunMetal,
            radius = if (silhouette == WeaponSilhouette.SNIPER_BOLT) 26f else 18f,
            center = Offset(-105f * scale, -162f * scale),
            style = Stroke(width = 6f)
        )
        drawCircle(
            color = accent.copy(alpha = 0.45f),
            radius = 10f,
            center = Offset(-105f * scale, -162f * scale)
        )
    }

    if (silhouette == WeaponSilhouette.PLASMA_BLASTER) {
        for (i in 0..3) {
            drawCircle(
                color = accent.copy(alpha = 0.92f),
                radius = 9f,
                center = Offset(-140f - i * 28f, -155f - i * 18f)
            )
        }
    }
}

@Composable
fun WeaponSilhouettePreview(
    weapon: WeaponSpec,
    loadout: GunsmithLoadout = GunsmithLoadout(),
    modifier: Modifier = Modifier
) {
    val accent = loadout.skin.accentOverride ?: weapon.accentColor
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val gunBase = loadout.skin.bodyTint
        val gunEdge = Color(0xFF4F6B8F)
        val midY = h * 0.52f

        val barrelStart = when (weapon.silhouette) {
            WeaponSilhouette.PISTOL, WeaponSilhouette.HEAVY_PISTOL -> w * 0.35f
            else -> w * 0.12f
        }
        drawRoundRect(
            color = gunBase,
            topLeft = Offset(barrelStart, midY - h * 0.14f),
            size = Size(w * 0.78f - barrelStart * 0.25f, h * 0.24f),
            cornerRadius = CornerRadius(8f, 8f)
        )
        if (weapon.silhouette != WeaponSilhouette.PISTOL && weapon.silhouette != WeaponSilhouette.HEAVY_PISTOL) {
            drawLine(
                color = if (loadout.barrel.silenced) Color(0xFF0F1824) else gunEdge,
                start = Offset(w * 0.74f, midY - h * 0.05f),
                end = Offset(w * 0.96f, midY - h * 0.05f),
                strokeWidth = if (loadout.barrel.silenced || weapon.silhouette == WeaponSilhouette.SMG_SILENCED) 14f else 6f,
                cap = StrokeCap.Round
            )
        }
        // Laser dot on preview
        loadout.laser.beamColor?.let { lColor ->
            drawLine(
                color = lColor.copy(alpha = 0.65f),
                start = Offset(w * 0.76f, midY + h * 0.06f),
                end = Offset(w * 0.99f, midY + h * 0.06f),
                strokeWidth = 3f
            )
        }

        val gripPath = Path().apply {
            moveTo(w * 0.34f, midY + h * 0.08f)
            lineTo(w * 0.44f, midY + h * 0.08f)
            lineTo(w * 0.40f, h * 0.86f)
            lineTo(w * 0.28f, h * 0.86f)
            close()
        }
        drawPath(gripPath, gunBase)
        drawPath(gripPath, gunEdge, style = Stroke(width = 2.5f))

        if (weapon.silhouette != WeaponSilhouette.PISTOL && weapon.silhouette != WeaponSilhouette.SHOTGUN_PUMP) {
            val magW = if (weapon.silhouette == WeaponSilhouette.LMG_BELT) w * 0.14f else w * 0.075f
            drawRoundRect(
                color = gunEdge,
                topLeft = Offset(w * 0.50f, midY + h * 0.08f),
                size = Size(magW, h * 0.36f),
                cornerRadius = CornerRadius(5f, 5f)
            )
        }

        drawRoundRect(
            color = accent,
            topLeft = Offset(w * 0.42f, midY - h * 0.06f),
            size = Size(w * 0.24f, h * 0.08f),
            cornerRadius = CornerRadius(4f, 4f)
        )

        if (loadout.optic != com.example.game.WeaponOptic.STANDARD ||
            weapon.silhouette == WeaponSilhouette.SNIPER_BOLT ||
            weapon.silhouette == WeaponSilhouette.ASSAULT_MODERN
        ) {
            drawRoundRect(
                color = gunEdge,
                topLeft = Offset(w * 0.38f, midY - h * 0.32f),
                size = Size(w * 0.24f, h * 0.14f),
                cornerRadius = CornerRadius(6f, 6f)
            )
            drawCircle(
                color = accent,
                radius = 5f,
                center = Offset(w * 0.60f, midY - h * 0.25f)
            )
        }
    }
}
