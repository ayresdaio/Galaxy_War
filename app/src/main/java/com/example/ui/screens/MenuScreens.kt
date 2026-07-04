package com.example.ui.screens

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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.ShipConfig
import com.example.game.ShipShape
import com.example.game.ControlScheme
import com.example.game.ALL_SPACESHIPS
import com.example.game.ALL_PILOTS
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.example.ui.theme.GeoBackground
import com.example.ui.theme.GeoBorder
import com.example.ui.theme.GeoDarkPanel
import com.example.ui.theme.GeoHeaterRed
import com.example.ui.theme.GeoIceBlue
import com.example.ui.theme.GeoJoystickBg
import com.example.ui.theme.GeoSecondaryText
import com.example.ui.theme.GeoSlate
import com.example.ui.theme.GeoText

@Composable
fun StarryBackground(
    modifier: Modifier = Modifier,
    backgroundColor: Color = GeoBackground,
    starColor: Color = Color.White,
    nebulaColor: Color? = null
) {
    val infiniteTransition = rememberInfiniteTransition(label = "stars")
    val starAlpha by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "star_alpha"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height
        
        drawRect(color = backgroundColor)

        if (nebulaColor != null) {
            // Draw radial-like soft nebula clouds
            drawCircle(
                color = nebulaColor,
                radius = size.minDimension * 0.45f,
                center = Offset(width * 0.35f, height * 0.4f)
            )
            drawCircle(
                color = nebulaColor.copy(alpha = nebulaColor.alpha * 0.7f),
                radius = size.minDimension * 0.35f,
                center = Offset(width * 0.7f, height * 0.65f)
            )
        }

        val gridSize = 120f
        var x = 0f
        while (x < width) {
            var y = 0f
            while (y < height) {
                val offsetX = (x * 7 + y * 13) % 80
                val offsetY = (x * 11 + y * 5) % 80
                val radius = if ((x + y).toInt() % 7 == 0) 3f else 1.5f
                val color = if ((x + y).toInt() % 3 == 0) GeoIceBlue else starColor
                
                drawCircle(
                    color = color.copy(alpha = if (radius > 2f) starAlpha else 0.4f),
                    radius = radius,
                    center = Offset(x + offsetX, y + offsetY)
                )
                y += gridSize
            }
            x += gridSize
        }
    }
}

@Composable
fun MainMenuScreen(
    onPlayClick: () -> Unit,
    onCustomizeClick: () -> Unit,
    onMapClick: () -> Unit,
    shipConfig: ShipConfig,
    onConfigChange: (ShipConfig) -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        StarryBackground(modifier = Modifier.fillMaxSize())

        // Top Status Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "STATUS DO SISTEMA",
                    color = GeoSlate,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "PRONTO PARA DECOLAR",
                    color = GeoText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                val pulseColor = GeoIceBlue.copy(alpha = pulseAlpha)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .background(GeoDarkPanel)
                        .border(1.dp, GeoBorder, RoundedCornerShape(24.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "MULTIPLAYER: ON",
                        color = GeoText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(GeoDarkPanel)
                        .border(1.dp, GeoBorder, CircleShape)
                        .clickable { onCustomizeClick() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Configuração",
                        tint = GeoSlate,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Center logo and targeting HUD container
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .align(Alignment.Center)
                .widthIn(max = 500.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(240.dp)
                    .drawBehind {
                        drawCircle(
                            color = GeoSlate.copy(alpha = 0.15f),
                            radius = size.width / 2f,
                            style = Stroke(width = 1.5f)
                        )
                        drawCircle(
                            color = GeoSlate.copy(alpha = 0.3f),
                            radius = size.width * 0.35f,
                            style = Stroke(
                                width = 1f,
                                pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(
                                    floatArrayOf(10f, 10f),
                                    0f
                                )
                            )
                        )
                        drawLine(
                            color = GeoSlate.copy(alpha = 0.2f),
                            start = Offset(0f, size.height / 2f),
                            end = Offset(size.width * 0.15f, size.height / 2f),
                            strokeWidth = 1.5f
                        )
                        drawLine(
                            color = GeoSlate.copy(alpha = 0.2f),
                            start = Offset(size.width * 0.85f, size.height / 2f),
                            end = Offset(size.width, size.height / 2f),
                            strokeWidth = 1.5f
                        )
                        drawLine(
                            color = GeoSlate.copy(alpha = 0.2f),
                            start = Offset(size.width / 2f, 0f),
                            end = Offset(size.width / 2f, size.height * 0.15f),
                            strokeWidth = 1.5f
                        )
                        drawLine(
                            color = GeoSlate.copy(alpha = 0.2f),
                            start = Offset(size.width / 2f, size.height * 0.85f),
                            end = Offset(size.width / 2f, size.height),
                            strokeWidth = 1.5f
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "GALAXY",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = GeoIceBlue,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 8.sp,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    Text(
                        text = "WAR",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = GeoHeaterRed,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 12.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "SYSTEM READY",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = GeoSecondaryText,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.5.sp
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Canvas(modifier = Modifier.size(50.dp)) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        drawPreviewShip(cx, cy, shipConfig)
                    }
                }
            }

            Spacer(modifier = Modifier.height(48.dp))

            Button(
                onClick = onPlayClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = GeoIceBlue,
                    contentColor = GeoBackground
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .height(56.dp)
                    .border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
                    Text(
                        text = "LAUNCH EXCURSION",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        letterSpacing = 1.5.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onMapClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = GeoDarkPanel,
                    contentColor = GeoIceBlue
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .height(54.dp)
                    .border(1.dp, GeoBorder, RoundedCornerShape(12.dp))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "🗺️ MAPA DE NÍVEIS",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        letterSpacing = 1.5.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onCustomizeClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = GeoDarkPanel,
                    contentColor = GeoSlate
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .height(54.dp)
                    .border(1.dp, GeoBorder, RoundedCornerShape(12.dp))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(imageVector = Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(20.dp), tint = GeoSlate)
                    Text(
                        text = "CUSTOMIZE VESSEL",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        letterSpacing = 1.5.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        Text(
            text = "FIGHTER BUILD v2.4.1 // SECURE_NET",
            color = GeoSecondaryText.copy(alpha = 0.5f),
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace,
            letterSpacing = 1.sp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp)
        )
    }
}

@Composable
fun CustomizationScreen(
    currentConfig: ShipConfig,
    onConfigChange: (ShipConfig) -> Unit,
    onBack: () -> Unit
) {
    val scrollState = rememberScrollState()

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        StarryBackground(modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .verticalScroll(scrollState),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "HANGAR GALAXY DEFENSORES",
                    color = GeoIceBlue,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Reconfiguração de Sistemas, Pilotos & Opções de Áudio",
                    color = GeoSecondaryText,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            // Ship preview canvas
            Box(
                modifier = Modifier
                    .size(150.dp)
                    .border(1.dp, GeoBorder, RoundedCornerShape(16.dp))
                    .background(GeoDarkPanel.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                    .drawBehind {
                        drawCircle(
                            color = GeoBorder.copy(alpha = 0.2f),
                            radius = size.width * 0.4f,
                            style = Stroke(width = 1f)
                        )
                        drawLine(
                            color = GeoBorder,
                            start = Offset(10f, 10f),
                            end = Offset(25f, 10f),
                            strokeWidth = 2f
                        )
                        drawLine(
                            color = GeoBorder,
                            start = Offset(10f, 10f),
                            end = Offset(10f, 25f),
                            strokeWidth = 2f
                        )
                        drawLine(
                            color = GeoBorder,
                            start = Offset(size.width - 10f, 10f),
                            end = Offset(size.width - 25f, 10f),
                            strokeWidth = 2f
                        )
                        drawLine(
                            color = GeoBorder,
                            start = Offset(size.width - 10f, 10f),
                            end = Offset(size.width - 10f, 25f),
                            strokeWidth = 2f
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize(0.6f)) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    drawPreviewShip(cx, cy, currentConfig)
                }
            }

            // 1. Selector of 5 spaceships
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 500.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(GeoDarkPanel)
                    .border(1.dp, GeoBorder, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "⚓ SELEÇÃO DE SQUADRON (1 DE 5)",
                    color = GeoSecondaryText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                    fontFamily = FontFamily.Monospace
                )

                // Row of spaceships buttons
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ALL_SPACESHIPS.forEach { ship ->
                        val isSelected = currentConfig.selectedShip.id == ship.id
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) ship.color.copy(alpha = 0.15f) else Color.Transparent)
                                .border(1.dp, if (isSelected) ship.color else GeoBorder.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                .clickable { onConfigChange(currentConfig.copy(selectedShip = ship)) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = ship.name.split(" ")[0], // first word
                                color = if (isSelected) ship.color else GeoSlate,
                                fontWeight = FontWeight.Bold,
                                fontSize = 8.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }

                // Current ship detailed attributes card
                val sShip = currentConfig.selectedShip
                Column {
                    Text(
                        text = sShip.name,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = sShip.description,
                        color = GeoSlate,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }

                // Attributes rating
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AttributeBar(label = "VELOCIDADE", score = sShip.velocity)
                    AttributeBar(label = "BLINDAGEM", score = sShip.armor)
                    AttributeBar(label = "PODER DE FOGO", score = sShip.firepower)
                }

                // Habilidade Especial Box
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(sShip.color.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                        .border(1.dp, sShip.color.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                        .padding(8.dp)
                ) {
                    Text(
                        text = "⚡ ADICIONAL: ${sShip.specialAbility}",
                        color = sShip.color,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            // 2. Selectors of Pilots
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 500.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(GeoDarkPanel)
                    .border(1.dp, GeoBorder, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "🧑‍🚀 AVATAR DO PILOTO (1 DE 3)",
                    color = GeoSecondaryText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                    fontFamily = FontFamily.Monospace
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ALL_PILOTS.forEach { pilot ->
                        val isSelected = currentConfig.selectedPilot.id == pilot.id
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) GeoIceBlue.copy(alpha = 0.12f) else Color.Transparent)
                                .border(1.dp, if (isSelected) GeoIceBlue else GeoBorder.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                .clickable { onConfigChange(currentConfig.copy(selectedPilot = pilot)) }
                                .padding(10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(pilot.avatarEmoji, fontSize = 20.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = pilot.name,
                                    color = if (isSelected) GeoIceBlue else GeoSlate,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 8.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }

                // Details of Selected Pilot
                val sPilot = currentConfig.selectedPilot
                Column {
                    Text(
                        text = sPilot.description,
                        color = GeoSlate,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "🎁 BÔNUS HUD: ${sPilot.skillBonus}",
                        color = Color(0xFF66FFB2),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            // 3. Control Schemes Selection
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 500.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(GeoDarkPanel)
                    .border(1.dp, GeoBorder, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "🎮 ESQUEMA DE CONTROLE CONSOLE",
                    color = GeoSecondaryText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                    fontFamily = FontFamily.Monospace
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf(
                        ControlScheme.JOYSTICK to "JOYSTICK",
                        ControlScheme.TOUCH_DRAG to "ARRASTE",
                        ControlScheme.TAP_BUTTONS to "BOTÕES"
                    ).forEach { (scheme, label) ->
                        val isSelected = currentConfig.controlScheme == scheme
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) GeoIceBlue.copy(alpha = 0.12f) else Color.Transparent)
                                .border(1.dp, if (isSelected) GeoIceBlue else GeoBorder.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                .clickable { onConfigChange(currentConfig.copy(controlScheme = scheme)) }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (isSelected) GeoIceBlue else GeoSlate,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }

                val schemeDesc = when (currentConfig.controlScheme) {
                    ControlScheme.JOYSTICK -> "Joystick analógico tátil no canto esquerdo da barra de comandos."
                    ControlScheme.TOUCH_DRAG -> "Toque direto livre! O caça segue seu arrasto onde tocar na tela de combate."
                    ControlScheme.TAP_BUTTONS -> "Botões direcionais simplificados das laterais para navegação."
                }
                Text(
                    text = schemeDesc,
                    color = GeoSlate,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            // 4. Difficulty Scheme Selectors
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 500.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(GeoDarkPanel)
                    .border(1.dp, GeoBorder, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "☠️ DIFICULDADE INICIAL DO COMBATE",
                    color = GeoSecondaryText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                    fontFamily = FontFamily.Monospace
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf(
                        com.example.game.GameDifficulty.FACIL to "FÁCIL",
                        com.example.game.GameDifficulty.NORMAL to "NORMAL",
                        com.example.game.GameDifficulty.EXTREMO to "EXTREMO"
                    ).forEach { (diff, label) ->
                        val isSelected = currentConfig.difficulty == diff
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) GeoIceBlue.copy(alpha = 0.12f) else Color.Transparent)
                                .border(1.dp, if (isSelected) GeoIceBlue else GeoBorder.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                .clickable { onConfigChange(currentConfig.copy(difficulty = diff)) }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (isSelected) GeoIceBlue else GeoSlate,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }

                val diffDesc = when (currentConfig.difficulty) {
                    com.example.game.GameDifficulty.FACIL -> "Navegação amigável: velocidade inicial menor e menor spawn rate."
                    com.example.game.GameDifficulty.NORMAL -> "Desafio padrão: ritmo estelar balanceado e progressivo."
                    com.example.game.GameDifficulty.EXTREMO -> "Perigo real! Invasão alienígena massiva de alta velocidade."
                }
                Text(
                    text = diffDesc,
                    color = GeoSlate,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            // 5. Sound & System configuration block
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 500.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(GeoDarkPanel)
                    .border(1.dp, GeoBorder, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "⚙️ AUDIO, HÁPTICA & TELEMETRIA",
                    color = GeoSecondaryText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                    fontFamily = FontFamily.Monospace
                )

                // Row for Sounds
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "🔊 EFEITOS SONOROS (SFX)",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "Tiros de plasma e alertas de nível",
                            color = GeoSlate,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    // Toggle Sound
                    Box(
                        modifier = Modifier
                            .height(32.dp)
                            .width(105.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (currentConfig.isSoundEnabled) Color(0xFF66FFB2).copy(alpha = 0.15f) else GeoSlate.copy(alpha = 0.12f))
                            .border(1.dp, if (currentConfig.isSoundEnabled) Color(0xFF66FFB2) else GeoSlate, RoundedCornerShape(16.dp))
                            .clickable { onConfigChange(currentConfig.copy(isSoundEnabled = !currentConfig.isSoundEnabled)) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (currentConfig.isSoundEnabled) "ATIVADO" else "SILENCIADO",
                            color = if (currentConfig.isSoundEnabled) Color(0xFF66FFB2) else GeoSlate,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                // Row for Haptic Vibration
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "📳 VIBRAÇÃO HÁPTICA",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "Respostas físicas durante impacto",
                            color = GeoSlate,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    // Toggle Vibration
                    Box(
                        modifier = Modifier
                            .height(32.dp)
                            .width(105.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (currentConfig.isVibrationEnabled) Color(0xFF66FFB2).copy(alpha = 0.15f) else GeoSlate.copy(alpha = 0.12f))
                            .border(1.dp, if (currentConfig.isVibrationEnabled) Color(0xFF66FFB2) else GeoSlate, RoundedCornerShape(16.dp))
                            .clickable { onConfigChange(currentConfig.copy(isVibrationEnabled = !currentConfig.isVibrationEnabled)) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (currentConfig.isVibrationEnabled) "ATIVADO" else "SILENCIADO",
                            color = if (currentConfig.isVibrationEnabled) Color(0xFF66FFB2) else GeoSlate,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                // Row for Telemetry
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "📡 TELEMETRIA DE SQUADRON",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "Estatísticas em tempo real no HUD",
                            color = GeoSlate,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    // Toggle Telemetry
                    Box(
                        modifier = Modifier
                            .height(32.dp)
                            .width(105.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (currentConfig.multiplayerMode) Color(0xFF3DDC84).copy(alpha = 0.15f) else GeoSlate.copy(alpha = 0.12f))
                            .border(1.dp, if (currentConfig.multiplayerMode) Color(0xFF3DDC84) else GeoSlate, RoundedCornerShape(16.dp))
                            .clickable { onConfigChange(currentConfig.copy(multiplayerMode = !currentConfig.multiplayerMode)) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (currentConfig.multiplayerMode) "ATIVADA" else "DESATIVADA",
                            color = if (currentConfig.multiplayerMode) Color(0xFF3DDC84) else GeoSlate,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            // Lock-in button
            Button(
                onClick = onBack,
                colors = ButtonDefaults.buttonColors(
                    containerColor = GeoIceBlue,
                    contentColor = GeoBackground
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .height(54.dp)
                    .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
            ) {
                Text(
                    text = "CONFIRMAR LOCK-IN",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    letterSpacing = 1.5.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

@Composable
fun AttributeBar(label: String, score: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = GeoSecondaryText,
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.width(90.dp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (i in 1..5) {
                Box(
                    modifier = Modifier
                        .size(height = 6.dp, width = 24.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (i <= score) GeoIceBlue else GeoSlate.copy(alpha = 0.2f))
                )
            }
        }
    }
}

private fun DrawScope.drawPreviewShip(cx: Float, cy: Float, config: ShipConfig) {
    val path = Path()
    when (config.shape) {
        ShipShape.FIGHTER -> {
            path.moveTo(cx, cy - 40f)
            path.lineTo(cx + 40f, cy + 40f)
            path.lineTo(cx, cy + 20f)
            path.lineTo(cx - 40f, cy + 40f)
            path.close()
        }
        ShipShape.CRUISER -> {
            path.moveTo(cx, cy - 50f)
            path.lineTo(cx + 25f, cy)
            path.lineTo(cx + 25f, cy + 40f)
            path.lineTo(cx - 25f, cy + 40f)
            path.lineTo(cx - 25f, cy)
            path.close()
        }
        ShipShape.INTERCEPTOR -> {
            path.moveTo(cx, cy - 50f)
            path.lineTo(cx + 15f, cy - 15f)
            path.lineTo(cx + 50f, cy + 30f)
            path.lineTo(cx + 15f, cy + 40f)
            path.lineTo(cx - 15f, cy + 40f)
            path.lineTo(cx - 50f, cy + 30f)
            path.lineTo(cx - 15f, cy - 15f)
            path.close()
        }
    }
    
    drawCircle(
        color = GeoHeaterRed,
        radius = 16f,
        center = Offset(cx, cy + 35f)
    )
    
    drawPath(path, color = config.color)
    
    drawPath(
        path = path,
        color = Color.White.copy(alpha = 0.4f),
        style = Stroke(width = 2f)
    )
}

@Composable
fun LevelMapScreen(
    currentConfig: ShipConfig,
    onConfigChange: (ShipConfig) -> Unit,
    onBack: () -> Unit,
    onPlayClick: () -> Unit
) {
    val selectedQuadrantState = androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val selectedLevel = com.example.game.ALL_LEVELS.firstOrNull { it.number == currentConfig.selectedLevelNumber } ?: com.example.game.ALL_LEVELS[0]
    
    // Synchronize selected quadrant tab with the active level number
    androidx.compose.runtime.LaunchedEffect(currentConfig.selectedLevelNumber) {
        val q = (currentConfig.selectedLevelNumber - 1) / 30
        selectedQuadrantState.intValue = q.coerceIn(0, 3)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(GeoBackground)
    ) {
        StarryBackground(modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(modifier = Modifier.height(28.dp))
            
            // Modernized Tactical Map Header
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "MAPA TÁTICO DA GALÁXIA",
                    color = GeoIceBlue,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 2.5.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Selecione o setor tático para mobilização de sensores",
                    color = GeoSecondaryText,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Premium Selected Sector Information & Visual Preview Panel
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(GeoDarkPanel.copy(alpha = 0.85f))
                    .border(1.dp, GeoBorder, RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Interactive Space Field Preview Canvas
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.5.dp, GeoBorder, RoundedCornerShape(12.dp))
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRect(color = selectedLevel.fieldColor)
                            selectedLevel.nebulaColor?.let { nebColor ->
                                drawCircle(
                                    color = nebColor,
                                    radius = size.minDimension * 0.45f,
                                    center = Offset(size.width * 0.35f, size.height * 0.5f)
                                )
                            }
                            // Twinkling miniature star coordination map
                            drawCircle(color = selectedLevel.starColor, radius = 2.5f, center = Offset(size.width * 0.25f, size.height * 0.25f))
                            drawCircle(color = selectedLevel.starColor, radius = 3.5f, center = Offset(size.width * 0.75f, size.height * 0.3f))
                            drawCircle(color = selectedLevel.starColor, radius = 1.8f, center = Offset(size.width * 0.5f, size.height * 0.75f))
                        }
                    }

                    // Level Details Text Area
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "SETOR ${selectedLevel.number}",
                                color = GeoIceBlue,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 1.sp
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(GeoHeaterRed)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "ATIVO",
                                    color = Color.White,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(2.dp))
                        
                        Text(
                            text = selectedLevel.name.substringAfter(": "),
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        
                        Text(
                            text = selectedLevel.fieldName,
                            color = GeoSlate,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        
                        Spacer(modifier = Modifier.height(4.dp))
                        
                        Text(
                            text = selectedLevel.description,
                            color = GeoSecondaryText,
                            fontSize = 11.sp,
                            lineHeight = 14.sp
                        )
                    }
                }
            }

            // High-Tech Pill Tabs for Quadrant Navigation (120 levels divided into 4 sets of 30)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(GeoDarkPanel)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val quadrants = listOf("ALFA (1-30)", "BETA (31-60)", "GAMA (61-90)", "DELTA (91-120)")
                quadrants.forEachIndexed { index, systemName ->
                    val isTabSelected = selectedQuadrantState.intValue == index
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isTabSelected) GeoIceBlue else Color.Transparent)
                            .clickable { selectedQuadrantState.intValue = index }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = systemName,
                            color = if (isTabSelected) GeoBackground else GeoSlate,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            // Beautiful Matrix Coordinate Level Grid Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(GeoDarkPanel.copy(alpha = 0.5f))
                    .border(1.dp, GeoBorder, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "MATRIZ DE COORDENADAS COORBITAIS",
                    color = GeoSlate,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(bottom = 4.dp)
                )

                val startLvl = selectedQuadrantState.intValue * 30 + 1
                val quadrantLevels = com.example.game.ALL_LEVELS.filter { it.number in startLvl..(startLvl + 29) }

                quadrantLevels.chunked(5).forEach { rowLevels ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        rowLevels.forEach { level ->
                            val isSelected = currentConfig.selectedLevelNumber == level.number
                            val isLevelActive = level.number == currentConfig.selectedLevelNumber
                            
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) GeoIceBlue 
                                        else GeoDarkPanel.copy(alpha = 0.8f)
                                    )
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) GeoIceBlue else GeoBorder.copy(alpha = 0.4f),
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        onConfigChange(currentConfig.copy(selectedLevelNumber = level.number))
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${level.number}",
                                    color = if (isSelected) GeoBackground else GeoText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                        if (rowLevels.size < 5) {
                            repeat(5 - rowLevels.size) {
                                Spacer(modifier = Modifier.size(44.dp))
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Action Navigation Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onBack,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = GeoDarkPanel),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "VOLTAR",
                        color = GeoText,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Button(
                    onClick = onPlayClick,
                    modifier = Modifier.weight(1.4f),
                    colors = ButtonDefaults.buttonColors(containerColor = GeoIceBlue),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "LANÇAR NAVE 🚀",
                        color = GeoBackground,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}
