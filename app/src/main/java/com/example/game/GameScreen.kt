package com.example.game

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.screens.StarryBackground
import com.example.ui.theme.GeoBackground
import com.example.ui.theme.GeoBorder
import com.example.ui.theme.GeoDarkPanel
import com.example.ui.theme.GeoHeaterRed
import com.example.ui.theme.GeoIceBlue
import com.example.ui.theme.GeoJoystickBg
import com.example.ui.theme.GeoSecondaryText
import com.example.ui.theme.GeoSlate
import com.example.ui.theme.GeoText
import kotlinx.coroutines.isActive
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import com.example.game.ALL_LEVELS

@Composable
fun GameScreen(config: ShipConfig, onBack: () -> Unit) {
    var engine by remember { mutableStateOf<GameEngine?>(null) }
    var soundEnabled by remember { mutableStateOf(config.isSoundEnabled) }
    val haptic = LocalHapticFeedback.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    var screenWidth by remember { mutableStateOf(0f) }
    var screenHeight by remember { mutableStateOf(0f) }

    // Physical Joystick dynamic delta track
    var joystickOffset by remember { mutableStateOf(Offset.Zero) }

    val infiniteTransition = rememberInfiniteTransition(label = "hud_glow")
    val hudPulse by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hud_pulse"
    )

    LaunchedEffect(engine) {
        var lastFrameTime = System.nanoTime()
        while (isActive) {
            androidx.compose.runtime.withFrameNanos { frameTimeNanos ->
                val dt = ((frameTimeNanos - lastFrameTime) / 1_000_000_000f).coerceAtMost(0.1f)
                lastFrameTime = frameTimeNanos
                engine?.update(dt)
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(GeoBackground)
            .onSizeChanged {
                screenWidth = it.width.toFloat()
                screenHeight = it.height.toFloat()
                if (engine == null && screenWidth > 0 && screenHeight > 0) {
                    val footerHeightPx = with(density) { 180.dp.toPx() }
                    engine = GameEngine(
                        screenWidth = screenWidth,
                        screenHeight = screenHeight,
                        config = config,
                        footerHeightPx = footerHeightPx,
                        onVibrate = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    )
                }
            }
    ) {
        val currentEngine = engine
        if (currentEngine != null) {
            
            // 1. Procedural stars background (behind game canvas)
            val currentLevelConfig = ALL_LEVELS[(currentEngine.level - 1) % ALL_LEVELS.size]
            StarryBackground(
                modifier = Modifier.fillMaxSize(),
                backgroundColor = currentLevelConfig.fieldColor,
                starColor = currentLevelConfig.starColor,
                nebulaColor = currentLevelConfig.nebulaColor
            )

            // 2. Main tactical canvas
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(config.controlScheme) {
                        detectTapGestures { offset ->
                            if (config.controlScheme == ControlScheme.TOUCH_DRAG) {
                                currentEngine.handleTouch(offset.x)
                            }
                        }
                    }
                    .pointerInput(config.controlScheme) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            if (config.controlScheme == ControlScheme.TOUCH_DRAG) {
                                currentEngine.handleTouch(change.position.x)
                            }
                        }
                    }
            ) {
                // Symmetrical Targeting Reticle surrounding the current fighter ship
                if (!currentEngine.isGameOver) {
                    val rx = currentEngine.playerX
                    val ry = currentEngine.playerY
                    
                    // Rotating Reticle glow
                    drawCircle(
                        color = GeoIceBlue.copy(alpha = 0.12f),
                        radius = 80f,
                        center = Offset(rx, ry),
                        style = Stroke(width = 1.5f)
                    )
                    drawCircle(
                        color = GeoIceBlue.copy(alpha = 0.25f),
                        radius = 60f,
                        center = Offset(rx, ry),
                        style = Stroke(
                            width = 1f,
                            pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(6f, 10f), 0f)
                        )
                    )
                    // Core target center point
                    drawCircle(
                        color = GeoIceBlue,
                        radius = 3f,
                        center = Offset(rx, ry - 70f)
                    )
                }

                // Draw enemies + their Active Target tracking boxes
                for (enemy in currentEngine.enemies) {
                    drawEnemy(enemy)
                    
                    // Draw outer geometrical tracker indicator around oncoming spacecrafts
                    val ex = enemy.position.x + enemy.size.width / 2f
                    val ey = enemy.position.y + enemy.size.height / 2f
                    val rSize = enemy.size.width * 0.75f
                    
                    val trackerPath = Path()
                    // Rotated 45-degree tactical pointer
                    trackerPath.moveTo(ex, ey - rSize)
                    trackerPath.lineTo(ex + rSize, ey)
                    trackerPath.lineTo(ex, ey + rSize)
                    trackerPath.lineTo(ex - rSize, ey)
                    trackerPath.close()
                    
                    drawPath(
                        path = trackerPath,
                        color = GeoHeaterRed.copy(alpha = hudPulse),
                        style = Stroke(width = 1.5f)
                    )
                    
                    // Tiny target corners
                    drawCircle(
                        color = GeoHeaterRed,
                        radius = 2.5f,
                        center = Offset(ex, ey)
                    )
                }

                // Draw laser beams
                for (bullet in currentEngine.bullets) {
                    drawRect(
                        color = bullet.color,
                        topLeft = bullet.position,
                        size = bullet.size
                    )
                }

                // Draw falling collectible diamonds
                for (d in currentEngine.diamondsList) {
                    val dPath = Path()
                    val cx = d.position.x + d.size.width / 2f
                    val cy = d.position.y + d.size.height / 2f
                    val hw = d.size.width / 2f
                    val hh = d.size.height / 2f
                    
                    dPath.moveTo(cx, cy - hh)
                    dPath.lineTo(cx + hw, cy)
                    dPath.lineTo(cx, cy + hh)
                    dPath.lineTo(cx - hw, cy)
                    dPath.close()
                    
                    drawPath(
                        path = dPath,
                        color = Color(0xFF00E5FF).copy(alpha = 0.4f),
                        style = Stroke(width = 6f)
                    )
                    drawPath(
                        path = dPath,
                        color = Color(0xFFE0F7FA)
                    )
                    drawPath(
                        path = dPath,
                        color = Color(0xFF00E5FF),
                        style = Stroke(width = 2f)
                    )
                }

                // Draw particles
                for (p in currentEngine.particles) {
                    val lifeFactor = p.life.coerceIn(0f, 1f)
                    if (p.isRing) {
                        val progress = 1f - lifeFactor
                        drawCircle(
                            color = p.color.copy(alpha = lifeFactor),
                            radius = p.size * progress,
                            center = p.position,
                            style = Stroke(width = p.ringWidth * lifeFactor)
                        )
                    } else {
                        drawCircle(
                            color = p.color.copy(alpha = lifeFactor),
                            radius = p.size * lifeFactor,
                            center = p.position
                        )
                    }
                }

                // Draw tactical vessel configuration
                if (!currentEngine.isGameOver) {
                    drawPlayerShip(
                        x = currentEngine.playerX,
                        y = currentEngine.playerY,
                        config = config,
                        invincible = currentEngine.invincibilityRemaining > 0f
                    )

                    // Draw Titan Aegis Invincibility Shield Ring
                    if (currentEngine.abilityDurationRemaining > 0f && currentEngine.config.selectedShip.ability is TitanShield) {
                        val pulseFactor = 1.0f + 0.10f * Math.sin(System.currentTimeMillis() / 80.0).toFloat()
                        drawCircle(
                            color = Color(0xFF8BA4C8).copy(alpha = 0.35f),
                            radius = 65f * pulseFactor,
                            center = Offset(currentEngine.playerX, currentEngine.playerY),
                            style = Stroke(width = 4f)
                        )
                        drawCircle(
                            color = Color(0xFFD1E4FF).copy(alpha = 0.15f),
                            radius = 65f * pulseFactor,
                            center = Offset(currentEngine.playerX, currentEngine.playerY)
                        )
                    }

                    // Draw Vanguard celestial helper drones
                    if (currentEngine.abilityDurationRemaining > 0f && currentEngine.config.selectedShip.ability is VanguardCelestialDrones) {
                        val hoverY = currentEngine.playerY + 12f * Math.sin(System.currentTimeMillis() / 150.0).toFloat()
                        val droneLeftPos = Offset(currentEngine.playerX - 60f, hoverY)
                        val droneRightPos = Offset(currentEngine.playerX + 60f, hoverY)
                        
                        // Draw drone Left
                        drawCircle(
                            color = Color(0xFF66FFB2),
                            radius = 12f,
                            center = droneLeftPos,
                            style = Stroke(width = 2f)
                        )
                        drawCircle(
                            color = Color(0xFF66FFB2).copy(alpha = 0.3f),
                            radius = 6f,
                            center = droneLeftPos
                        )
                        
                        // Draw drone Right
                        drawCircle(
                            color = Color(0xFF66FFB2),
                            radius = 12f,
                            center = droneRightPos,
                            style = Stroke(width = 2f)
                        )
                        drawCircle(
                            color = Color(0xFF66FFB2).copy(alpha = 0.3f),
                            radius = 6f,
                            center = droneRightPos
                        )
                    }

                    // Draw Solaris singularity grav-well
                    if (currentEngine.abilityDurationRemaining > 0f && currentEngine.config.selectedShip.ability is SolarisSingularity) {
                        val bhPos = Offset(size.width / 2f, currentEngine.playerY - 260f)
                        val flashPulse = (0.75f + 0.25f * Math.sin(System.currentTimeMillis() / 60.0).toFloat()).coerceIn(0.2f, 1f)
                        
                        // Singular core
                        drawCircle(
                            color = Color(0xFFFFEE66),
                            radius = 24f,
                            center = bhPos
                        )
                        drawCircle(
                            color = Color(0xFFFF9800).copy(alpha = 0.35f),
                            radius = 45f * flashPulse,
                            center = bhPos,
                            style = Stroke(width = 3f)
                        )
                        // Rotating spiral tracers
                        drawCircle(
                            color = Color(0xFFFFEE66).copy(alpha = 0.15f),
                            radius = 90f + 30f * flashPulse,
                            center = bhPos,
                            style = Stroke(
                                width = 1.5f,
                                pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(15f, 25f), System.currentTimeMillis() / 4f)
                            )
                        )
                    }

                    // Apollo Barrage firing flares under the ship
                    if (currentEngine.abilityDurationRemaining > 0f && currentEngine.config.selectedShip.ability is ApolloBarrage) {
                        drawCircle(
                            color = Color(0xFFD1E4FF).copy(alpha = 0.4f),
                            radius = 28f,
                            center = Offset(currentEngine.playerX, currentEngine.playerY + 25f)
                        )
                    }

                    // Phantom speed lines
                    if (currentEngine.abilityDurationRemaining > 0f && currentEngine.config.selectedShip.ability is PhantomTimeSlow) {
                        val offsetFactor = (System.currentTimeMillis() % 400) / 400f
                        drawLine(
                            color = Color(0xFFF2B8B5).copy(alpha = 0.5f),
                            start = Offset(currentEngine.playerX - 25f, currentEngine.playerY + 20f),
                            end = Offset(currentEngine.playerX - 25f, currentEngine.playerY + 80f + offsetFactor * 40f),
                            strokeWidth = 3f
                        )
                        drawLine(
                            color = Color(0xFFF2B8B5).copy(alpha = 0.5f),
                            start = Offset(currentEngine.playerX + 25f, currentEngine.playerY + 20f),
                            end = Offset(currentEngine.playerX + 25f, currentEngine.playerY + 80f + offsetFactor * 40f),
                            strokeWidth = 3f
                        )
                    }
                }
            }

            // 3. Top Header Status HUD
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // First Row: Pilot credentials on left, Action Buttons on right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "SQUADRON LEADER",
                            color = GeoSlate,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = config.pilotName.ifEmpty { "PILOT_COOPER" },
                            color = GeoText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    // Action buttons (Pause & Exit) with explicit Box layout to fix overlapping
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Pause/Play Button represented as a compact Box
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(GeoDarkPanel)
                                .border(1.dp, GeoBorder, CircleShape)
                                .clickable { currentEngine.isPaused = !currentEngine.isPaused },
                            contentAlignment = Alignment.Center
                        ) {
                            if (currentEngine.isPaused) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Retomar",
                                    tint = GeoIceBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                // Two vertical lines representing Pause action
                                Box(modifier = Modifier.size(12.dp)) {
                                    Box(modifier = Modifier.align(Alignment.CenterStart).size(3.dp, 10.dp).background(GeoIceBlue))
                                    Box(modifier = Modifier.align(Alignment.CenterEnd).size(3.dp, 10.dp).background(GeoIceBlue))
                                }
                            }
                        }

                        // Sound Toggle Button represented as a compact Box
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(GeoDarkPanel)
                                .border(1.dp, GeoBorder, CircleShape)
                                .clickable {
                                    GameSoundManager.isSoundEnabled = !GameSoundManager.isSoundEnabled
                                    soundEnabled = GameSoundManager.isSoundEnabled
                                    currentEngine.logCombat(if (soundEnabled) "🔊 ÁUDIO: CONECTADO" else "🔇 ÁUDIO: SILENCIADO")
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (soundEnabled) "🔊" else "🔇",
                                fontSize = 14.sp
                            )
                        }

                        // Close/Exit Button represented as a compact Box
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(GeoDarkPanel)
                                .border(1.dp, GeoBorder, CircleShape)
                                .clickable { onBack() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Fechar",
                                tint = GeoHeaterRed,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Second Row: Game status pills (Score, Level, Lives, Diamonds)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Points / Score Pill
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(24.dp))
                            .background(GeoDarkPanel)
                            .border(1.dp, GeoBorder, RoundedCornerShape(24.dp))
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "PTS: ${currentEngine.score}",
                            color = GeoText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 0.5.sp
                        )
                    }

                    // Level Pill
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(24.dp))
                            .background(GeoDarkPanel)
                            .border(1.dp, GeoBorder.copy(alpha = 0.8f), RoundedCornerShape(24.dp))
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "SETOR: ${currentEngine.level}",
                            color = Color(0xFFFFEE66),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 0.5.sp
                        )
                    }

                    // Lives Pill
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(24.dp))
                            .background(GeoDarkPanel)
                            .border(1.dp, GeoBorder.copy(alpha = 0.8f), RoundedCornerShape(24.dp))
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "💚 ${currentEngine.lives}",
                            color = Color(0xFF4CAF50),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 0.5.sp
                        )
                    }

                    // Diamonds Pill
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(24.dp))
                            .background(GeoDarkPanel)
                            .border(1.dp, GeoBorder.copy(alpha = 0.8f), RoundedCornerShape(24.dp))
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "💎 ${currentEngine.diamondsCount}",
                            color = Color(0xFF00E5FF),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 0.5.sp
                        )
                    }
                }
            }

            // 3b. Boss Health Bar Overlay
            currentEngine.activeBoss?.let { boss ->
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = 100.dp)
                        .widthIn(max = 350.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(GeoDarkPanel.copy(alpha = 0.9f))
                        .border(1.dp, GeoHeaterRed.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
                        .padding(12.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "⚠️ CHEFE DETECTADO: NAU ALMIRANTE",
                                color = GeoHeaterRed,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "${boss.health} / ${boss.maxHealth} HP",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        // Crimson glowing health bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .background(Color.White.copy(alpha = 0.1f), RoundedCornerShape(4.dp))
                                .border(0.5.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                        ) {
                            val ratio = (boss.health.toFloat() / boss.maxHealth.toFloat()).coerceIn(0f, 1f)
                            if (ratio > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(ratio)
                                        .background(GeoHeaterRed, RoundedCornerShape(4.dp))
                                )
                            }
                        }
                    }
                }
            }

            // 4. Left HUD: Shield Metrics (Vertical Bar Layout)
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = 16.dp)
                    .width(40.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Vertical visual bar
                    Box(
                        modifier = Modifier
                            .width(6.dp)
                            .height(130.dp)
                            .background(GeoDarkPanel, RoundedCornerShape(3.dp))
                            .border(1.dp, GeoBorder, RoundedCornerShape(3.dp)),
                        contentAlignment = Alignment.BottomStart
                    ) {
                        val shieldRatio = (currentEngine.health / currentEngine.maxHealth.toFloat()).coerceIn(0f, 1f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(shieldRatio)
                                .background(GeoSlate, RoundedCornerShape(3.dp))
                                .drawBehind {
                                    // glowing glow
                                    drawRect(
                                        color = GeoSlate.copy(alpha = 0.3f),
                                        size = size
                                    )
                                }
                        )
                    }
                    
                    // Vertical labels
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        "SHIELD".forEach { char ->
                            Text(
                                text = char.toString(),
                                color = GeoSlate,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 1.sp
                            )
                        }
                    }
                }
            }

            // 5. Right HUD: Weapon Overheat Tempeture (Vertical Bar Layout)
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .offset(x = (-16).dp)
                    .width(40.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Vertical visual heat bar
                    Box(
                        modifier = Modifier
                            .width(6.dp)
                            .height(130.dp)
                            .background(GeoDarkPanel, RoundedCornerShape(3.dp))
                            .border(1.dp, GeoBorder, RoundedCornerShape(3.dp)),
                        contentAlignment = Alignment.BottomStart
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(currentEngine.weaponHeat)
                                .background(GeoHeaterRed, RoundedCornerShape(3.dp))
                                .drawBehind {
                                    if (currentEngine.isOverheated) {
                                        drawRect(
                                            color = Color.White.copy(alpha = hudPulse),
                                            size = size
                                        )
                                    }
                                }
                        )
                    }

                    // Vertical labels
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        "HEAT".forEach { char ->
                            Text(
                                text = char.toString(),
                                color = if (currentEngine.isOverheated) GeoHeaterRed else GeoHeaterRed.copy(alpha = 0.6f),
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 1.sp
                            )
                        }
                    }
                }
            }

            // 6. Real-time Combat Log Console (Overlay above keyboard footer)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = 24.dp, y = (-275).dp)
                    .width(280.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                currentEngine.combatLog.forEach { log ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val bulletColor = if (log.contains("CRITICAL") || log.contains("TEMP") || log.contains("WARNING")) GeoHeaterRed else GeoIceBlue
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .height(12.dp)
                                .background(bulletColor)
                        )
                        Text(
                            text = log,
                            color = GeoText.copy(alpha = 0.82f),
                            fontSize = 8.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                    }
                }
            }

            // 7. Tactical Commands Base Grid (Integrated Design HTML Footer)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(GeoDarkPanel.copy(alpha = 0.95f))
                    .border(1.dp, GeoBorder)
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    
                    // Touch Joystick Area for smooth glide mechanics
                    if (config.controlScheme == ControlScheme.JOYSTICK) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(bottom = 6.dp)
                        ) {
                            Text(
                                text = "NAVIGATION",
                                color = GeoSecondaryText,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.5.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )

                            Box(
                                modifier = Modifier
                                    .size(105.dp)
                                    .clip(CircleShape)
                                    .background(GeoJoystickBg)
                                    .border(1.dp, GeoBorder, CircleShape)
                                    .pointerInput(Unit) {
                                        detectDragGestures(
                                            onDragEnd = { 
                                                joystickOffset = Offset.Zero
                                                currentEngine.movementDirection = 0f
                                            },
                                            onDragCancel = { 
                                                joystickOffset = Offset.Zero
                                                currentEngine.movementDirection = 0f
                                            }
                                        ) { change, dragAmount ->
                                            change.consume()
                                            // Gliding controls mapping
                                            val limit = 40f
                                            val newX = (joystickOffset.x + dragAmount.x).coerceIn(-limit, limit)
                                            val newY = (joystickOffset.y + dragAmount.y).coerceIn(-limit, limit)
                                            joystickOffset = Offset(newX, newY)
                                            
                                            currentEngine.movementDirection = newX / limit
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                // Target inside ring visual
                                Box(
                                    modifier = Modifier
                                        .size(75.dp)
                                        .border(1.dp, GeoBorder.copy(alpha = 0.3f), CircleShape)
                                )

                                // Responsive Joystick Cap
                                Box(
                                    modifier = Modifier
                                        .offset { IntOffset(joystickOffset.x.toInt(), joystickOffset.y.toInt()) }
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(GeoIceBlue)
                                        .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                                )
                            }
                        }
                    } else if (config.controlScheme == ControlScheme.TAP_BUTTONS) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(bottom = 6.dp)
                        ) {
                            Text(
                                text = "TAP TO STEER",
                                color = GeoSecondaryText,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.5.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Steer Left Button
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(GeoJoystickBg)
                                        .border(1.dp, GeoBorder, RoundedCornerShape(12.dp))
                                        .pointerInput(Unit) {
                                            awaitPointerEventScope {
                                                while (true) {
                                                    awaitFirstDown()
                                                    currentEngine.movementDirection = -1.0f
                                                    waitForUpOrCancellation()
                                                    currentEngine.movementDirection = 0f
                                                }
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("<", color = GeoIceBlue, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Monospace)
                                }

                                // Steer Right Button
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(GeoJoystickBg)
                                        .border(1.dp, GeoBorder, RoundedCornerShape(12.dp))
                                        .pointerInput(Unit) {
                                            awaitPointerEventScope {
                                                while (true) {
                                                    awaitFirstDown()
                                                    currentEngine.movementDirection = 1.0f
                                                    waitForUpOrCancellation()
                                                    currentEngine.movementDirection = 0f
                                                }
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(">", color = GeoIceBlue, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Monospace)
                                }
                            }
                        }
                    } else {
                        // Direct touch/drag config. Show minimalist stats label keeping screen super clean
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(bottom = 6.dp)
                        ) {
                            Text(
                                text = "SCREEN CONTROL",
                                color = GeoSecondaryText,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.5.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .height(52.dp)
                                    .width(114.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(GeoDarkPanel)
                                    .border(1.dp, GeoBorder, RoundedCornerShape(12.dp))
                                    .padding(8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "DRAG DIRECTLY",
                                    color = GeoIceBlue,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }

                    // Action Grid: Boost / Repairs and Core Plasma cannons
                    Column(
                        modifier = Modifier.width(170.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Sub-Action: Restore Barrier Matrix
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(GeoDarkPanel)
                                    .border(1.dp, GeoBorder, RoundedCornerShape(10.dp))
                                    .clickable { currentEngine.triggerShieldRecharge() }
                                    .padding(4.dp),
                                contentAlignment = Alignment.Center
                              ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Default.Favorite,
                                        contentDescription = null,
                                        tint = GeoSlate,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.height(1.dp))
                                    Text(
                                        text = "REBUILD",
                                        color = GeoSlate,
                                        fontSize = 7.5.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // Sub-Action: Turbo Supercharge Matrix
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(GeoIceBlue)
                                    .clickable {
                                        // Rapid cooldown cooling of the weapons heater
                                        currentEngine.weaponHeat = 0f
                                        currentEngine.isOverheated = false
                                        currentEngine.logCombat("WEAPON REFRIGERANT FLUSHED")
                                    }
                                    .padding(4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = null,
                                        tint = GeoBackground,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.height(1.dp))
                                    Text(
                                        text = "COOL",
                                        color = GeoBackground,
                                        fontSize = 7.5.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // Super Massive Plasma Cannons Button (Full Wide Row in HTML)
                        val isFullyCharged = currentEngine.plasmaCharge >= 1.0f
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isFullyCharged) GeoHeaterRed else GeoHeaterRed.copy(alpha = 0.25f))
                                .border(
                                    1.dp,
                                    if (isFullyCharged) Color.White.copy(alpha = 0.6f) else GeoBorder,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable(enabled = isFullyCharged) {
                                    currentEngine.triggerPlasmaCannon()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isFullyCharged) "PLASMA CANNON" else "RECHARGING ${(currentEngine.plasmaCharge * 100).toInt()}%",
                                color = if (isFullyCharged) GeoDarkPanel else GeoHeaterRed,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 0.5.sp
                            )
                        }

                        // SPECIAL SPACESHIP ABILITY BUTTON
                        val isAbilityReady = currentEngine.abilityCharge >= 1.0f
                        val isAbilityActive = currentEngine.abilityDurationRemaining > 0f
                        val shipColor = currentEngine.config.color
                        
                        val activeSkillName = currentEngine.config.selectedShip.ability.name
                        
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    when {
                                        isAbilityActive -> Color(0xFF66FFB2).copy(alpha = 0.85f)
                                        isAbilityReady -> shipColor
                                        else -> shipColor.copy(alpha = 0.22f)
                                    }
                                )
                                .border(
                                    1.dp,
                                    if (isAbilityReady || isAbilityActive) Color.White.copy(alpha = 0.6f) else GeoBorder,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable(enabled = isAbilityReady && !isAbilityActive) {
                                    currentEngine.triggerSpecialAbility()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when {
                                    isAbilityActive -> "ATIVO: ${String.format("%.1f", currentEngine.abilityDurationRemaining)}s"
                                    isAbilityReady -> activeSkillName
                                    else -> "REMOUNTING ${(currentEngine.abilityCharge * 100).toInt()}%"
                                },
                                color = if (isAbilityReady || isAbilityActive) GeoDarkPanel else shipColor,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 0.5.sp
                            )
                        }
                    }
                }
            }

            // Fullscreen Pause Menu Overlay Card
            if (currentEngine.isPaused && !currentEngine.isGameOver) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(GeoBackground.copy(alpha = 0.85f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .widthIn(max = 400.dp)
                            .padding(24.dp)
                            .background(GeoDarkPanel, RoundedCornerShape(16.dp))
                            .border(1.dp, GeoBorder, RoundedCornerShape(16.dp))
                            .padding(32.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "JOGO PAUSADO",
                            color = GeoIceBlue,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 2.sp
                        )
                        Text(
                            text = "COMM LINK SUSPENDED // SIMULATOR ARMED",
                            color = GeoSecondaryText,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "SCORE ACUMULADO:", color = GeoText, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                            Text(text = "${currentEngine.score}", color = GeoIceBlue, fontWeight = FontWeight.Bold, fontSize = 16.sp, fontFamily = FontFamily.Monospace)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "ESTÁGIO ATUAL:", color = GeoText, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                            Text(text = "NÍVEL ${currentEngine.level}", color = Color(0xFFFFEE66), fontWeight = FontWeight.Bold, fontSize = 16.sp, fontFamily = FontFamily.Monospace)
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = { currentEngine.isPaused = false },
                            colors = ButtonDefaults.buttonColors(containerColor = GeoIceBlue, contentColor = GeoBackground),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("RETOMAR COMBATE", fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                        }

                        Button(
                            onClick = onBack,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = GeoSlate),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .border(1.dp, GeoBorder, RoundedCornerShape(10.dp))
                        ) {
                            Text("RETORNAR AO PORTIL", fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                        }
                    }
                }
            }

            // 8. Fullscreen Game Over Overlay Card
            if (currentEngine.isGameOver) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(GeoBackground.copy(alpha = 0.9f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .widthIn(max = 420.dp)
                            .padding(24.dp)
                            .background(GeoDarkPanel, RoundedCornerShape(16.dp))
                            .border(1.dp, GeoBorder, RoundedCornerShape(16.dp))
                            .padding(32.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "GAME OVER",
                            color = GeoHeaterRed,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 2.sp
                        )
                        Text(
                            text = "EXCURSION ABORTED // CRITICAL DAMAGE",
                            color = GeoSecondaryText,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "ACCUMULATED SCORE:", color = GeoText, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                            Text(text = "${currentEngine.score}", color = GeoIceBlue, fontWeight = FontWeight.Bold, fontSize = 18.sp, fontFamily = FontFamily.Monospace)
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = {
                                engine = GameEngine(screenWidth, screenHeight, config, onVibrate = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                })
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = GeoIceBlue, contentColor = GeoBackground),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("DEPLOY ANOTHER FIGHTER", fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                        }

                        Button(
                            onClick = onBack,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = GeoSlate),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .border(1.dp, GeoBorder, RoundedCornerShape(10.dp))
                        ) {
                            Text("RETURN TO DOCK", fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawPlayerShip(x: Float, y: Float, config: ShipConfig, invincible: Boolean = false) {
    if (invincible && (System.currentTimeMillis() / 120) % 2 == 0L) {
        return // blink
    }
    val path = Path()
    when (config.shape) {
        ShipShape.FIGHTER -> {
            path.moveTo(x, y - 35f)
            path.lineTo(x + 28f, y + 25f)
            path.lineTo(x, y + 10f)
            path.lineTo(x - 28f, y + 25f)
            path.close()
            
            // Slate wings
            drawCircle(color = GeoSlate, radius = 6f, center = Offset(x - 24f, y + 15f))
            drawCircle(color = GeoSlate, radius = 6f, center = Offset(x + 24f, y + 15f))
        }
        ShipShape.CRUISER -> {
            path.moveTo(x, y - 45f)
            path.lineTo(x + 22f, y)
            path.lineTo(x + 22f, y + 30f)
            path.lineTo(x - 22f, y + 30f)
            path.lineTo(x - 22f, y)
            path.close()
            
            // Slate heavy blocks
            drawRect(color = GeoSlate, topLeft = Offset(x - 26f, y + 10f), size = Size(8f, 20f))
            drawRect(color = GeoSlate, topLeft = Offset(x + 18f, y + 10f), size = Size(8f, 20f))
        }
        ShipShape.INTERCEPTOR -> {
            path.moveTo(x, y - 45f)
            path.lineTo(x + 12f, y - 12f)
            path.lineTo(x + 42f, y + 22f)
            path.lineTo(x + 12f, y + 32f)
            path.lineTo(x - 12f, y + 32f)
            path.lineTo(x - 42f, y + 22f)
            path.lineTo(x - 12f, y - 12f)
            path.close()
        }
    }
    
    // Draw Engine fire glow at cockpit base
    drawCircle(
        color = GeoHeaterRed,
        radius = 12f,
        center = Offset(x, y + 20f)
    )
    
    // Fill main pilot wing
    drawPath(path, color = config.color)
    
    // Glowing accent frame border
    drawPath(
        path = path,
        color = Color.White.copy(alpha = 0.45f),
        style = Stroke(width = 1.5f)
    )
}

private fun DrawScope.drawEnemy(enemy: GameObject) {
    val x = enemy.position.x + enemy.size.width / 2f
    val y = enemy.position.y + enemy.size.height / 2f
    val w = enemy.size.width / 2f
    val h = enemy.size.height / 2f
    
    if (enemy.isBoss) {
        // Draw deep space heavy boss dreadnought
        val bodyPath = Path()
        // Broad heavy wings + primary nose
        bodyPath.moveTo(x, y + h) // nose pointing down
        bodyPath.lineTo(x + w, y - h / 4f) // right wing tip bottom
        bodyPath.lineTo(x + w * 0.8f, y - h / 2f) // right stabilizer inner indent
        bodyPath.lineTo(x + w * 0.4f, y - h) // right engine shield
        bodyPath.lineTo(x - w * 0.4f, y - h) // left engine shield
        bodyPath.lineTo(x - w * 0.8f, y - h / 2f) // left stabilizer inner indent
        bodyPath.lineTo(x - w, y - h / 4f) // left wing tip bottom
        bodyPath.close()

        drawPath(bodyPath, color = enemy.color)
        
        // Heavy glowing outer border
        drawPath(
            path = bodyPath,
            color = Color.White.copy(alpha = 0.5f),
            style = Stroke(width = 2.5f)
        )
        
        // Dual engine reactor cores
        drawCircle(
            color = Color(0xFFFF5722),
            radius = 12f,
            center = Offset(x - w * 0.3f, y - h * 0.7f)
        )
        drawCircle(
            color = Color(0xFFFF5722),
            radius = 12f,
            center = Offset(x + w * 0.3f, y - h * 0.7f)
        )

        // Glowing white/green power core reactor in center
        val pulseIntensity = (0.7f + 0.3f * Math.sin(System.currentTimeMillis() / 150.0).toFloat())
        drawCircle(
            color = Color(0xFF00E676).copy(alpha = pulseIntensity),
            radius = 20f,
            center = Offset(x, y - h * 0.1f),
            style = Stroke(width = 3f)
        )
        drawCircle(
            color = Color.White,
            radius = 8f,
            center = Offset(x, y - h * 0.1f)
        )
    } else {
        // Clean Symmetrical hostile aircraft geometry
        val path = Path()
        path.moveTo(x, y + h)
        path.lineTo(x + w, y)
        path.lineTo(x + w / 2f, y - h)
        path.lineTo(x - w / 2f, y - h)
        path.lineTo(x - w, y)
        path.close()
        
        drawPath(path, color = enemy.color)
        
        // Thin accent line inside enemy core
        drawCircle(
            color = Color.White.copy(alpha = 0.5f),
            radius = 4f,
            center = Offset(x, y - h / 3f)
        )
    }

    // Dynamic health bar indicator for stronger, multi-HP hostiles
    // For Boss, we already show the large top screen HUD health bar so we can skip or show this miniature bar
    if (enemy.maxHealth > 1) {
        val barW = enemy.size.width * 0.8f
        val barH = 3f
        val barX = x - barW / 2f
        val barY = y - h - 14f
        
        // Semi-transparent background track
        drawRect(
            color = Color.Red.copy(alpha = 0.35f),
            topLeft = Offset(barX, barY),
            size = Size(barW, barH)
        )
        // Green foreground fill proportional to remaining health
        val healthRatio = (enemy.health.toFloat() / enemy.maxHealth.toFloat()).coerceIn(0f, 1f)
        if (healthRatio > 0f) {
            drawRect(
                color = Color(0xFF66FFB2),
                topLeft = Offset(barX, barY),
                size = Size(barW * healthRatio, barH)
            )
        }
    }
}
