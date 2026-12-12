package com.example.ui.graphics3d

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.min

/**
 * Shared lighting and 3D perspective utilities for Whack-A-Peak's stylized 3D Compose diorama.
 * Uses a consistent top-left warm key light and bottom-right ambient occlusion bounce shadow.
 */
object Graphics3D {

    /**
     * Decodes a large drawable resource asynchronously on Dispatchers.IO with power-of-two downsampling,
     * eliminating Main Thread stalls and oversized GPU texture uploads during initial composition or Dialog transitions.
     */
    @Composable
    fun rememberSampledImageBitmap(
        @DrawableRes resId: Int,
        maxDimensionPx: Int = 720
    ): ImageBitmap? {
        val context = LocalContext.current
        val bitmapState by produceState<ImageBitmap?>(initialValue = null, resId, maxDimensionPx) {
            value = withContext(Dispatchers.IO) {
                try {
                    val res = context.resources
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeResource(res, resId, bounds)
                    var sampleSize = 1
                    while (
                        bounds.outWidth / sampleSize > maxDimensionPx ||
                        bounds.outHeight / sampleSize > maxDimensionPx
                    ) {
                        sampleSize *= 2
                    }
                    val opts = BitmapFactory.Options().apply {
                        inSampleSize = sampleSize
                        inPreferredConfig = Bitmap.Config.RGB_565
                    }
                    BitmapFactory.decodeResource(res, resId, opts)?.asImageBitmap()
                } catch (_: Throwable) {
                    null
                }
            }
        }
        return bitmapState
    }

    /**
     * Applies 3D perspective projection to any Compose container.
     * Uses device-density-scaled cameraDistance to avoid near-plane clipping on large tablets.
     */
    fun Modifier.perspective3D(
        rotationX: Float = 0f,
        rotationY: Float = 0f,
        rotationZ: Float = 0f,
        cameraDistanceFactor: Float = 16f,
        translationY: Float = 0f,
        scaleX: Float = 1f,
        scaleY: Float = 1f
    ): Modifier = this.graphicsLayer {
        this.rotationX = rotationX
        this.rotationY = rotationY
        this.rotationZ = rotationZ
        this.cameraDistance = cameraDistanceFactor * density
        this.translationY = translationY
        this.scaleX = scaleX
        this.scaleY = scaleY
    }

    /**
     * Draws a spherically shaded 3D ellipsoid (mole body, snout, nose, or gem) with:
     * 1. Soft ambient occlusion drop shadow
     * 2. Radial key-lit body gradient (top-left highlight -> base -> deep underside shadow)
     * 3. Warm rim highlight arc along top-left edge
     * 4. Crisp specular catchlight
     */
    fun DrawScope.draw3DEllipsoid(
        topLeft: Offset,
        size: Size,
        highlightColor: Color,
        baseColor: Color,
        shadowColor: Color,
        rimColor: Color = Color.White.copy(alpha = 0.28f),
        drawDropShadow: Boolean = true,
        specularAlpha: Float = 0.35f
    ) {
        val center = Offset(topLeft.x + size.width * 0.5f, topLeft.y + size.height * 0.5f)
        val lightCenter = Offset(topLeft.x + size.width * 0.34f, topLeft.y + size.height * 0.28f)
        val radius = min(size.width, size.height) * 0.72f

        // 1. Soft ground/contact occlusion shadow
        if (drawDropShadow) {
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x66000000), Color.Transparent),
                    center = Offset(center.x + size.width * 0.04f, topLeft.y + size.height * 0.92f),
                    radius = size.width * 0.58f
                ),
                topLeft = Offset(topLeft.x + size.width * 0.04f, topLeft.y + size.height * 0.72f),
                size = Size(size.width * 0.96f, size.height * 0.36f)
            )
        }

        // 2. Spherical body shading from top-left key light
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(highlightColor, baseColor, shadowColor),
                center = lightCenter,
                radius = radius.coerceAtLeast(1f)
            ),
            topLeft = topLeft,
            size = size
        )

        // 3. Subtle top-left rim light arc
        drawArc(
            color = rimColor,
            startAngle = 195f,
            sweepAngle = 95f,
            useCenter = false,
            topLeft = Offset(topLeft.x + size.width * 0.06f, topLeft.y + size.height * 0.06f),
            size = Size(size.width * 0.88f, size.height * 0.88f),
            style = Stroke(width = (size.width * 0.035f).coerceIn(1.5f, 4f))
        )

        // 4. Glossy specular catchlight
        if (specularAlpha > 0f) {
            drawOval(
                color = Color.White.copy(alpha = specularAlpha),
                topLeft = Offset(topLeft.x + size.width * 0.24f, topLeft.y + size.height * 0.16f),
                size = Size(size.width * 0.22f, size.height * 0.14f)
            )
        }
    }

    /**
     * Draws a spherically shaded 3D sphere (noses, jewels, studs, bells, rivets).
     */
    fun DrawScope.draw3DSphere(
        center: Offset,
        radius: Float,
        highlightColor: Color,
        baseColor: Color,
        shadowColor: Color,
        specularAlpha: Float = 0.55f
    ) {
        if (radius <= 0.5f) return
        val lightCenter = Offset(center.x - radius * 0.32f, center.y - radius * 0.35f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(highlightColor, baseColor, shadowColor),
                center = lightCenter,
                radius = radius * 1.35f
            ),
            radius = radius,
            center = center
        )
        if (specularAlpha > 0f) {
            drawCircle(
                color = Color.White.copy(alpha = specularAlpha),
                radius = radius * 0.26f,
                center = Offset(center.x - radius * 0.32f, center.y - radius * 0.34f)
            )
        }
    }

    /**
     * Draws an extruded 3D card/tile thickness base underneath a card face,
     * plus an ambient ground shadow for floating elevation depth.
     */
    fun DrawScope.draw3DCardExtrusion(
        extrudeDepthPx: Float,
        cornerRadiusPx: Float,
        edgeColorTop: Color,
        edgeColorBottom: Color,
        shadowAlpha: Float = 0.42f
    ) {
        val w = size.width
        val h = size.height
        val cr = CornerRadius(cornerRadiusPx, cornerRadiusPx)

        // Soft cast drop shadow underneath extruded base
        drawRoundRect(
            color = Color.Black.copy(alpha = shadowAlpha),
            topLeft = Offset(2f, extrudeDepthPx + 3f),
            size = Size(w, (h - extrudeDepthPx).coerceAtLeast(1f)),
            cornerRadius = cr
        )

        // Extruded 3D bottom & side cardboard thickness wall
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(edgeColorTop, edgeColorBottom)),
            topLeft = Offset(0f, extrudeDepthPx),
            size = Size(w, (h - extrudeDepthPx).coerceAtLeast(1f)),
            cornerRadius = cr
        )
    }

    /**
     * Draws a volumetric 3D recessed burrow mound with inner pit ambient occlusion,
     * torus-shaded sunlit dirt rim, pebbles, and layered grass tufts.
     */
    fun DrawScope.draw3DBurrowMound(
        isCleared: Boolean,
        dirtLight: Color,
        dirtDark: Color,
        pitColor: Color,
        grassLight: Color,
        grassDark: Color
    ) {
        val w = size.width
        val h = size.height

        // 1. Ground contact ambient occlusion shadow beneath mound
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x77000000), Color.Transparent),
                center = Offset(w * 0.50f, h * 0.72f),
                radius = w * 0.54f
            ),
            topLeft = Offset(0f, h * 0.40f),
            size = Size(w, h * 0.60f)
        )

        // 2. Raised 3D Dirt/Grass Torus Rim (Extruded side wall + sunlit top lip)
        drawOval(
            brush = Brush.verticalGradient(
                colors = if (isCleared) {
                    listOf(grassLight, grassDark)
                } else {
                    listOf(dirtLight, dirtDark)
                }
            ),
            topLeft = Offset(w * 0.03f, h * 0.30f),
            size = Size(w * 0.94f, h * 0.64f)
        )

        // Top-left sunlit rim highlight
        drawArc(
            color = Color.White.copy(alpha = if (isCleared) 0.25f else 0.16f),
            startAngle = 195f,
            sweepAngle = 120f,
            useCenter = false,
            topLeft = Offset(w * 0.06f, h * 0.33f),
            size = Size(w * 0.88f, h * 0.55f),
            style = Stroke(width = (h * 0.07f).coerceAtLeast(1.5f))
        )

        // 3. Recessed Underground Cavity Pit (with inner depth shadow)
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF070301), pitColor, dirtDark),
                center = Offset(w * 0.50f, h * 0.56f),
                radius = (w * 0.42f).coerceAtLeast(1f)
            ),
            topLeft = Offset(w * 0.11f, h * 0.22f),
            size = Size(w * 0.78f, h * 0.56f)
        )

        // 4. 3D Shaded Grass Tufts & Earth Pebbles
        val leftGrass = Path().apply {
            moveTo(w * 0.12f, h * 0.48f)
            lineTo(w * 0.19f, h * 0.08f)
            lineTo(w * 0.28f, h * 0.48f)
            close()
        }
        val rightGrass = Path().apply {
            moveTo(w * 0.72f, h * 0.48f)
            lineTo(w * 0.80f, h * 0.10f)
            lineTo(w * 0.88f, h * 0.46f)
            close()
        }
        drawPath(leftGrass, brush = Brush.verticalGradient(listOf(grassLight, grassDark)))
        drawPath(rightGrass, brush = Brush.verticalGradient(listOf(grassLight, grassDark)))

        if (!isCleared) {
            draw3DSphere(
                center = Offset(w * 0.25f, h * 0.78f),
                radius = (w * 0.032f).coerceAtLeast(1.5f),
                highlightColor = Color(0xFFD7CCC8),
                baseColor = dirtLight,
                shadowColor = dirtDark,
                specularAlpha = 0.25f
            )
            draw3DSphere(
                center = Offset(w * 0.74f, h * 0.80f),
                radius = (w * 0.028f).coerceAtLeast(1.5f),
                highlightColor = Color(0xFFD7CCC8),
                baseColor = dirtLight,
                shadowColor = dirtDark,
                specularAlpha = 0.25f
            )
        }
    }

    class CachedEllipsoid(
        val topLeft: Offset,
        val size: Size,
        val shadowBrush: Brush?,
        val shadowTopLeft: Offset,
        val shadowSize: Size,
        val bodyBrush: Brush,
        val rimColor: Color,
        val rimTopLeft: Offset,
        val rimSize: Size,
        val rimStroke: Stroke,
        val specularAlpha: Float,
        val specTopLeft: Offset,
        val specSize: Size
    )

    class CachedSphere(
        val center: Offset,
        val radius: Float,
        val bodyBrush: Brush,
        val specularAlpha: Float,
        val specCenter: Offset,
        val specRadius: Float
    )

    fun prepare3DEllipsoid(
        topLeft: Offset,
        size: Size,
        highlightColor: Color,
        baseColor: Color,
        shadowColor: Color,
        rimColor: Color = Color.White.copy(alpha = 0.28f),
        drawDropShadow: Boolean = true,
        specularAlpha: Float = 0.35f
    ): CachedEllipsoid {
        val center = Offset(topLeft.x + size.width * 0.5f, topLeft.y + size.height * 0.5f)
        val lightCenter = Offset(topLeft.x + size.width * 0.34f, topLeft.y + size.height * 0.28f)
        val radius = min(size.width, size.height) * 0.72f

        val shadowBrush = if (drawDropShadow) {
            Brush.radialGradient(
                colors = listOf(Color(0x66000000), Color.Transparent),
                center = Offset(center.x + size.width * 0.04f, topLeft.y + size.height * 0.92f),
                radius = (size.width * 0.58f).coerceAtLeast(1f)
            )
        } else null

        val bodyBrush = Brush.radialGradient(
            colors = listOf(highlightColor, baseColor, shadowColor),
            center = lightCenter,
            radius = radius.coerceAtLeast(1f)
        )

        return CachedEllipsoid(
            topLeft = topLeft,
            size = size,
            shadowBrush = shadowBrush,
            shadowTopLeft = Offset(topLeft.x + size.width * 0.04f, topLeft.y + size.height * 0.72f),
            shadowSize = Size(size.width * 0.96f, size.height * 0.36f),
            bodyBrush = bodyBrush,
            rimColor = rimColor,
            rimTopLeft = Offset(topLeft.x + size.width * 0.06f, topLeft.y + size.height * 0.06f),
            rimSize = Size(size.width * 0.88f, size.height * 0.88f),
            rimStroke = Stroke(width = (size.width * 0.035f).coerceIn(1.5f, 4f)),
            specularAlpha = specularAlpha,
            specTopLeft = Offset(topLeft.x + size.width * 0.24f, topLeft.y + size.height * 0.16f),
            specSize = Size(size.width * 0.22f, size.height * 0.14f)
        )
    }

    fun DrawScope.drawCachedEllipsoid(cached: CachedEllipsoid) {
        if (cached.shadowBrush != null) {
            drawOval(
                brush = cached.shadowBrush,
                topLeft = cached.shadowTopLeft,
                size = cached.shadowSize
            )
        }
        drawOval(
            brush = cached.bodyBrush,
            topLeft = cached.topLeft,
            size = cached.size
        )
        drawArc(
            color = cached.rimColor,
            startAngle = 195f,
            sweepAngle = 95f,
            useCenter = false,
            topLeft = cached.rimTopLeft,
            size = cached.rimSize,
            style = cached.rimStroke
        )
        if (cached.specularAlpha > 0f) {
            drawOval(
                color = Color.White.copy(alpha = cached.specularAlpha),
                topLeft = cached.specTopLeft,
                size = cached.specSize
            )
        }
    }

    fun prepare3DSphere(
        center: Offset,
        radius: Float,
        highlightColor: Color,
        baseColor: Color,
        shadowColor: Color,
        specularAlpha: Float = 0.55f
    ): CachedSphere? {
        if (radius <= 0.5f) return null
        val lightCenter = Offset(center.x - radius * 0.32f, center.y - radius * 0.35f)
        return CachedSphere(
            center = center,
            radius = radius,
            bodyBrush = Brush.radialGradient(
                colors = listOf(highlightColor, baseColor, shadowColor),
                center = lightCenter,
                radius = (radius * 1.35f).coerceAtLeast(1f)
            ),
            specularAlpha = specularAlpha,
            specCenter = Offset(center.x - radius * 0.32f, center.y - radius * 0.34f),
            specRadius = radius * 0.26f
        )
    }

    fun DrawScope.drawCachedSphere(cached: CachedSphere?) {
        if (cached == null) return
        drawCircle(
            brush = cached.bodyBrush,
            radius = cached.radius,
            center = cached.center
        )
        if (cached.specularAlpha > 0f) {
            drawCircle(
                color = Color.White.copy(alpha = cached.specularAlpha),
                radius = cached.specRadius,
                center = cached.specCenter
            )
        }
    }

    @Composable
    fun Cached3DCardExtrusion(
        extrudeDepth: Dp,
        cornerRadius: Dp,
        edgeColorTop: Color,
        edgeColorBottom: Color,
        shadowAlpha: Float = 0.42f,
        modifier: Modifier = Modifier
    ) {
        val drawMod = remember(extrudeDepth, cornerRadius, edgeColorTop, edgeColorBottom, shadowAlpha) {
            Modifier.drawWithCache {
                val w = size.width
                val h = size.height
                val depthPx = extrudeDepth.toPx()
                val crPx = cornerRadius.toPx()
                val cr = CornerRadius(crPx, crPx)
                val rectSize = Size(w, (h - depthPx).coerceAtLeast(1f))
                val shadowColor = Color.Black.copy(alpha = shadowAlpha)
                val shadowTopLeft = Offset(2f, depthPx + 3f)
                val edgeTopLeft = Offset(0f, depthPx)
                val edgeBrush = Brush.verticalGradient(listOf(edgeColorTop, edgeColorBottom))

                onDrawBehind {
                    drawRoundRect(
                        color = shadowColor,
                        topLeft = shadowTopLeft,
                        size = rectSize,
                        cornerRadius = cr
                    )
                    drawRoundRect(
                        brush = edgeBrush,
                        topLeft = edgeTopLeft,
                        size = rectSize,
                        cornerRadius = cr
                    )
                }
            }
        }
        Box(modifier = modifier.then(drawMod))
    }

    @Composable
    fun Cached3DBurrowMound(
        isCleared: Boolean,
        dirtLight: Color,
        dirtDark: Color,
        pitColor: Color,
        grassLight: Color,
        grassDark: Color,
        rimHighlightAlpha: Float = if (isCleared) 0.25f else 0.16f,
        rimTintColor: Color = Color.White,
        modifier: Modifier = Modifier
    ) {
        val drawMod = remember(isCleared, dirtLight, dirtDark, pitColor, grassLight, grassDark, rimHighlightAlpha, rimTintColor) {
            Modifier.drawWithCache {
                val w = size.width
                val h = size.height

                val groundShadowBrush = Brush.radialGradient(
                    colors = listOf(Color(0x77000000), Color.Transparent),
                    center = Offset(w * 0.50f, h * 0.72f),
                    radius = (w * 0.54f).coerceAtLeast(1f)
                )
                val rimBrush = Brush.verticalGradient(
                    colors = if (isCleared) listOf(grassLight, grassDark) else listOf(dirtLight, dirtDark)
                )
                val rimHighlightColor = rimTintColor.copy(alpha = rimHighlightAlpha.coerceIn(0.04f, 0.45f))
                val rimHighlightStroke = Stroke(width = (h * 0.07f).coerceAtLeast(1.5f))
                val pitBrush = Brush.radialGradient(
                    colors = listOf(Color(0xFF070301), pitColor, dirtDark),
                    center = Offset(w * 0.50f, h * 0.56f),
                    radius = (w * 0.42f).coerceAtLeast(1f)
                )
                val grassBrush = Brush.verticalGradient(listOf(grassLight, grassDark))
                val leftGrass = Path().apply {
                    moveTo(w * 0.12f, h * 0.48f)
                    lineTo(w * 0.19f, h * 0.08f)
                    lineTo(w * 0.28f, h * 0.48f)
                    close()
                }
                val rightGrass = Path().apply {
                    moveTo(w * 0.72f, h * 0.48f)
                    lineTo(w * 0.80f, h * 0.10f)
                    lineTo(w * 0.88f, h * 0.46f)
                    close()
                }
                val pebble1 = if (!isCleared) {
                    prepare3DSphere(
                        center = Offset(w * 0.25f, h * 0.78f),
                        radius = (w * 0.032f).coerceAtLeast(1.5f),
                        highlightColor = Color(0xFFD7CCC8),
                        baseColor = dirtLight,
                        shadowColor = dirtDark,
                        specularAlpha = 0.25f
                    )
                } else null
                val pebble2 = if (!isCleared) {
                    prepare3DSphere(
                        center = Offset(w * 0.74f, h * 0.80f),
                        radius = (w * 0.028f).coerceAtLeast(1.5f),
                        highlightColor = Color(0xFFD7CCC8),
                        baseColor = dirtLight,
                        shadowColor = dirtDark,
                        specularAlpha = 0.25f
                    )
                } else null

                onDrawBehind {
                    drawOval(
                        brush = groundShadowBrush,
                        topLeft = Offset(0f, h * 0.40f),
                        size = Size(w, h * 0.60f)
                    )
                    drawOval(
                        brush = rimBrush,
                        topLeft = Offset(w * 0.03f, h * 0.30f),
                        size = Size(w * 0.94f, h * 0.64f)
                    )
                    drawArc(
                        color = rimHighlightColor,
                        startAngle = 195f,
                        sweepAngle = 120f,
                        useCenter = false,
                        topLeft = Offset(w * 0.06f, h * 0.33f),
                        size = Size(w * 0.88f, h * 0.55f),
                        style = rimHighlightStroke
                    )
                    drawOval(
                        brush = pitBrush,
                        topLeft = Offset(w * 0.11f, h * 0.22f),
                        size = Size(w * 0.78f, h * 0.56f)
                    )
                    drawPath(leftGrass, brush = grassBrush)
                    drawPath(rightGrass, brush = grassBrush)
                    drawCachedSphere(pebble1)
                    drawCachedSphere(pebble2)
                }
            }
        }
        Box(modifier = modifier.then(drawMod))
    }
}
