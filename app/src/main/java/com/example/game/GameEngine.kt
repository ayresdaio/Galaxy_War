package com.example.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import kotlin.random.Random

class GameEngine(
    val screenWidth: Float,
    val screenHeight: Float,
    val config: ShipConfig,
    val footerHeightPx: Float = 450f,
    val onVibrate: () -> Unit = {}
) {
    var playerX by mutableFloatStateOf(screenWidth / 2f)
    var playerY by mutableFloatStateOf(screenHeight - footerHeightPx - 90f) // SIT EXACTLY ABOVE THE FOOTER px
    var score by mutableIntStateOf(0)
    var level by mutableIntStateOf(config.selectedLevelNumber)
    var isGameOver by mutableStateOf(false)
    var isPaused by mutableStateOf(false)
    
    // Lives and Diamonds Systems
    var lives by mutableIntStateOf(3)
    var diamondsCount by mutableIntStateOf(0)
    val diamondsList = mutableStateListOf<GameObject>()
    var invincibilityRemaining by mutableFloatStateOf(0f)
    var movementDirection by mutableFloatStateOf(0f) // -1.0f to 1.0f for smooth steer
    
    // Boss Enemy Systems
    var lastSpawnedBossLevel by mutableIntStateOf(0)
    var activeBoss by mutableStateOf<GameObject?>(null)
    
    // Active Ship Ability Systems
    var abilityDurationRemaining by mutableFloatStateOf(0f)
    var abilityCharge by mutableFloatStateOf(1.0f) // 1.0f is fully ready, recharges over time
    
    val maxHealth = when (config.difficulty) {
        GameDifficulty.FACIL -> 4
        GameDifficulty.NORMAL -> 3
        GameDifficulty.EXTREMO -> 2
    } + (if (config.selectedShip.id == "titan") 1 else 0) + (if (config.selectedPilot.id == "vance") 1 else 0)
    var health by mutableIntStateOf(maxHealth) // Translates to 100% of the dynamic shield HUD
    
    // Weapon heat state - Right HUD vertical bar
    var weaponHeat by mutableFloatStateOf(0f)
    var isOverheated by mutableStateOf(false)
    
    // Plasma Cannon power-up state - Bottom action bar
    var plasmaCharge by mutableFloatStateOf(1.0f) // Starts fully loaded (1.0f)
    
    // Animated Combat Feed Events
    val combatLog = mutableStateListOf<String>()

    val enemies = mutableStateListOf<GameObject>()
    val bullets = mutableStateListOf<GameObject>()
    val particles = mutableStateListOf<Particle>()

    private var lastShotTime = 0L
    private var lastEnemySpawnTime = 0L

    init {
        GameSoundManager.isSoundEnabled = config.isSoundEnabled
        logCombat("SQUADRON LEADER JOINED MATCH")
        logCombat("SETOR INICIAL: ${config.selectedLevel.fieldName.uppercase()}")
        logCombat("ALL SYSTEMS OPERATIONAL // READY")
    }

    fun logCombat(message: String) {
        if (combatLog.size >= 4) {
            combatLog.removeAt(0)
        }
        combatLog.add(message)
    }

    fun update(dt: Float) {
        if (isGameOver || isPaused) return

        // 1. Class-based active speed dilation of time delta actualDt
        val actualDt = if (abilityDurationRemaining > 0f) {
            config.selectedShip.ability.modifyDeltaTime(this, dt)
        } else {
            dt
        }

        // Handle invincibility timing
        if (invincibilityRemaining > 0f) {
            invincibilityRemaining = (invincibilityRemaining - dt).coerceAtLeast(0f)
        }

        // Handle smooth analog/button player movement
        if (movementDirection != 0f) {
            val speed = 750f // pixels per second
            playerX = (playerX + movementDirection * speed * dt).coerceIn(50f, screenWidth - 50f)
        }

        // Process Level-ups based on score
        val newLevel = (score / 350) + config.selectedLevelNumber
        if (newLevel > level) {
            level = newLevel
            val lvlConfig = ALL_LEVELS[(level - 1) % ALL_LEVELS.size]
            logCombat("PROGRESSÃO DE SETOR: ${lvlConfig.name}")
            health = (health + 1).coerceAtMost(maxHealth)
            GameSoundManager.playShield()
            // Spark level-up visual feedback particles
            for (i in 0..20) {
                particles.add(
                    Particle(
                        position = Offset(screenWidth / 2f, screenHeight / 2f),
                        velocity = Offset(
                            ((Math.random() - 0.5) * 400).toFloat(),
                            ((Math.random() - 0.5) * 400).toFloat()
                        ),
                        color = lvlConfig.starColor,
                        size = (Math.random() * 8 + 4).toFloat()
                    )
                )
            }
        }

        // Process Boss arrival
        if (level % 5 == 0 && lastSpawnedBossLevel != level && activeBoss == null) {
            val bossMaxHealth = 20 + level * 6
            val boss = GameObject(
                position = Offset(screenWidth / 2f - 60f, -140f),
                size = Size(120f, 120f),
                velocity = Offset(140f, 0f),
                health = bossMaxHealth,
                maxHealth = bossMaxHealth,
                color = Color(0xFFBB86FC), // Cosmic metallic flagship
                isBoss = true
            )
            enemies.add(boss)
            activeBoss = boss
            lastSpawnedBossLevel = level
            logCombat("⚠️ ALERTA DE FLAGSHIP DETECTADO!")
            logCombat("COORDS CHAVE TRAVADAS // COMBATE INICIADO")
        }

        // Cool down active ability duration
        if (abilityDurationRemaining > 0f) {
            abilityDurationRemaining = (abilityDurationRemaining - dt).coerceAtLeast(0f)
            if (abilityDurationRemaining <= 0f) {
                logCombat("SYS LOG: ATIVAÇÃO DE ABILIDADE EXPIRADA")
            }
        }

        // Charge active ability
        if (abilityCharge < 1.0f && abilityDurationRemaining <= 0f) {
            // Recharges in about 18 seconds (1.0 / 18.0)
            val rechargeMultiplier = if (config.selectedShip.ability is PhantomTimeSlow) 1.4f else 1.0f
            abilityCharge = (abilityCharge + 0.055f * rechargeMultiplier * dt).coerceAtMost(1.0f)
        }

        // Smoothly cool down weapon
        if (weaponHeat > 0f) {
            val baseCool = if (isOverheated) 0.6f else 0.4f
            val cooldownRate = if (config.selectedShip.ability is ApolloBarrage) baseCool * 2.0f else baseCool
            weaponHeat = (weaponHeat - cooldownRate * dt).coerceAtLeast(0f)
            if (isOverheated && weaponHeat <= 0f) {
                isOverheated = false
                logCombat("SYS RECOVERY: CANNONS ARMED")
            }
        }

        // Recharge plasma blast slowly
        if (plasmaCharge < 1.0f) {
            val chargeSpeed = if (config.selectedShip.ability is PhantomTimeSlow) 0.24f else 0.12f
            plasmaCharge = (plasmaCharge + chargeSpeed * dt).coerceAtMost(1.0f)
        }

        // 2. OOP active ability update tick
        if (abilityDurationRemaining > 0f) {
            config.selectedShip.ability.update(this, dt)
        }

        // Auto move enemies downward (under actualDt speed dilation)
        val enemiesToRemove = mutableListOf<GameObject>()
        for (enemy in enemies) {
            if (enemy.isBoss) {
                // Boss entry + horizontal oscillation movement
                if (enemy.position.y < 120f) {
                    enemy.position += Offset(0f, 80f * actualDt)
                } else {
                    var vx = enemy.velocity.x
                    if (enemy.position.x < 20f && vx < 0f) {
                        vx = -vx
                    } else if (enemy.position.x > (screenWidth - enemy.size.width - 20f) && vx > 0f) {
                        vx = -vx
                    }
                    enemy.velocity = Offset(vx, 0f)
                    
                    // Sine-wave up and down hover effect
                    val waveY = 120f + 15f * Math.sin(System.currentTimeMillis() / 400.0).toFloat()
                    enemy.position = Offset(enemy.position.x + vx * actualDt, waveY)
                }

                // Boss firing logic! Periodic bursts of orange-hot plasma
                val curTime = System.currentTimeMillis()
                val bossFireRate = 1400L
                if (curTime % bossFireRate < (dt * 1000).coerceAtLeast(30f)) {
                    val centerBg = enemy.position + Offset(enemy.size.width / 2f, enemy.size.height - 10f)
                    val speeds = listOf(
                        Offset(-160f, 380f), // left spread
                        Offset(0f, 440f),    // center down
                        Offset(160f, 380f)   // right spread
                    )
                    for (vel in speeds) {
                        bullets.add(
                            GameObject(
                                position = centerBg,
                                size = Size(10f, 22f),
                                velocity = vel,
                                color = Color(0xFFFF5722), // Fiery plasma
                                isPlayer = false,
                                bulletType = BulletType.ENEMY
                            )
                        )
                    }
                    GameSoundManager.playLaser()
                }
            } else {
                enemy.position += enemy.velocity * actualDt
                if (enemy.position.y > (screenHeight - footerHeightPx)) { // Prevent slipping past the controls footer unpunished
                    enemiesToRemove.add(enemy)
                    val isTitanInvincible = abilityDurationRemaining > 0f && config.selectedShip.ability is TitanShield
                    if (isTitanInvincible) {
                        logCombat("AEGIS PROTEGEU O SENSOR DE BASE!")
                    } else {
                        damagePlayer(1, "Invasão de Inimigo")
                    }
                }
            }
        }
        enemies.removeAll(enemiesToRemove)

        // Move bullets (player bullets move at standard real time, enemy bullets at actualDt warp time)
        val bulletsToRemove = mutableListOf<GameObject>()
        for (bullet in bullets) {
            val bulletDt = if (bullet.isPlayer) dt else actualDt
            bullet.position += bullet.velocity * bulletDt
            if (bullet.position.y < 0 || bullet.position.y > screenHeight) {
                bulletsToRemove.add(bullet)
            }
        }
        bullets.removeAll(bulletsToRemove)

        // Move particles
        val particlesToRemove = mutableListOf<Particle>()
        for (p in particles) {
            p.position += p.velocity * dt
            p.life -= dt * p.decayRate
            if (p.life <= 0f) particlesToRemove.add(p)
        }
        particles.removeAll(particlesToRemove)

        // Move and collect falling diamonds
        val diamondsToRemove = mutableListOf<GameObject>()
        val playerBoundsForDiamonds = androidx.compose.ui.geometry.Rect(
            Offset(playerX - 30f, playerY - 35f),
            Size(60f, 70f)
        )
        for (d in diamondsList) {
            d.position += d.velocity * dt
            if (d.bounds.overlaps(playerBoundsForDiamonds)) {
                diamondsToRemove.add(d)
                diamondsCount += 1
                logCombat("💎 DIAMANTE COLETADO! TOTAL: $diamondsCount")
                GameSoundManager.playShield()
                // Sparkle collect effect
                for (i in 0..4) {
                    particles.add(
                        Particle(
                            position = d.position,
                            velocity = Offset((Random.nextFloat() - 0.5f) * 150f, (Random.nextFloat() - 0.5f) * 150f),
                            color = Color(0xFF00E5FF),
                            size = Random.nextFloat() * 4f + 1f
                        )
                    )
                }
            } else if (d.position.y > screenHeight) {
                diamondsToRemove.add(d)
            }
        }
        diamondsList.removeAll(diamondsToRemove)

        checkCollisions()
        spawnEnemies()
        autoFireWeapon()
    }

    private fun damagePlayer(amount: Int, sourceName: String) {
        if (invincibilityRemaining > 0f) return // Invincible!

        health -= amount
        if (config.isVibrationEnabled) onVibrate()
        
        if (health <= 0) {
            if (lives > 1) {
                lives -= 1
                health = maxHealth
                invincibilityRemaining = 2.5f // 2.5 seconds of recovery invincibility
                logCombat("💔 ESCUDO QUEBRADO! -$sourceName")
                logCombat("RESTAURANDO MATRIX // VIDAS RESTANTES: $lives")
                GameSoundManager.playShield()
            } else {
                lives = 0
                isGameOver = true
                logCombat("SINAL PERDIDO // VESSEL OBLITERATED")
            }
        } else {
            logCombat("ESCUDO IMPACTADO: -$sourceName [ESCUDO: ${health}/${maxHealth}]")
        }
    }

    fun spawnDiamonds(pos: Offset, count: Int) {
        for (i in 0 until count) {
            val offsetVal = if (count > 1) Offset((Random.nextFloat() - 0.5f) * 60f, (Random.nextFloat() - 0.5f) * 60f) else Offset.Zero
            val diamond = GameObject(
                position = pos + offsetVal,
                size = Size(20f, 20f),
                velocity = Offset((Random.nextFloat() - 0.5f) * 60f, 150f + Random.nextFloat() * 50f),
                color = Color(0xFF00E5FF), // Cyan cyan neon
                bulletType = BulletType.DIAMOND
            )
            diamondsList.add(diamond)
        }
    }

    private fun checkCollisions() {
        val playerBounds = androidx.compose.ui.geometry.Rect(
            Offset(playerX - 25f, playerY - 30f),
            Size(50f, 60f)
        )

        val hitEnemies = mutableSetOf<GameObject>()
        val hitBullets = mutableListOf<GameObject>()

        for (bullet in bullets) {
            if (bullet.isPlayer && !hitBullets.contains(bullet)) {
                for (enemy in enemies) {
                    if (!hitEnemies.contains(enemy) && bullet.bounds.overlaps(enemy.bounds)) {
                        hitBullets.add(bullet)
                        enemy.health -= 1
                        if (enemy.health <= 0) {
                            hitEnemies.add(enemy)
                            if (enemy.isBoss) {
                                score += 250
                                activeBoss = null
                                logCombat("🏆 ALERTA: BANDEIRA CHEFE DESTRUIDA!")
                                logCombat("SISTEMA DE ARMAS DA SQUAD ESTABILIZADO")
                                spawnDiamonds(enemy.position, 5)
                            } else {
                                score += 15
                                logCombat("HOSTILE INTERCEPTOR DESTROYED")
                                if (Random.nextFloat() < 0.45f) {
                                    spawnDiamonds(enemy.position, 1)
                                }
                            }
                            spawnExplosion(enemy.position + Offset(enemy.size.width / 2f, enemy.size.height / 2f), enemy.color)
                        } else {
                            // Secondary impact feedback: logs and active spark particles
                            if (enemy.isBoss) {
                                logCombat("CORE SHIELDS DO CHEFE IMPACTADOS: HP [${enemy.health}/${enemy.maxHealth}]")
                            } else {
                                logCombat("HOSTILE SHIELDS BRACED: HP REMAINING [${enemy.health}/${enemy.maxHealth}]")
                            }
                            GameSoundManager.playShield()
                            for (i in 0..4) {
                                val angle = Random.nextFloat() * 2 * Math.PI
                                val speed = Random.nextFloat() * 120f + 40f
                                particles.add(
                                    Particle(
                                        position = bullet.position,
                                        velocity = Offset(
                                            (Math.cos(angle) * speed).toFloat(),
                                            (Math.sin(angle) * speed).toFloat()
                                        ),
                                        color = enemy.color,
                                        size = Random.nextFloat() * 4f + 2f
                                    )
                                )
                            }
                        }
                        break // one bullet can hit at most one enemy
                    }
                }
            } else if (!bullet.isPlayer) {
                if (bullet.bounds.overlaps(playerBounds)) {
                    hitBullets.add(bullet)
                    val isTitanInvincible = abilityDurationRemaining > 0f && config.selectedShip.ability is TitanShield
                    val isVanguardPassiveDeflect = (config.selectedShip.ability is VanguardCelestialDrones && Random.nextFloat() < 0.25f)

                    if (isTitanInvincible) {
                        logCombat("ESCUDO AEGIS ABSOLVEU O IMPACTO!")
                        spawnInvincibilitySparkParticles(bullet.position)
                    } else if (isVanguardPassiveDeflect) {
                        logCombat("BARREIRA ESTELAR DEFLETIU O TIRO!")
                        spawnShieldDeflectionParticles(bullet.position)
                    } else {
                        spawnExplosion(bullet.position, Color(0xFFFF5722))
                        damagePlayer(1, "Projetil Inimigo")
                    }
                }
            }
        }

        // Check enemy hitting player space directly
        for (enemy in enemies) {
            if (enemy.bounds.overlaps(playerBounds)) {
                if (enemy.isBoss) {
                    val isTitanInvincible = abilityDurationRemaining > 0f && config.selectedShip.ability is TitanShield
                    val isVanguardPassiveDeflect = (config.selectedShip.ability is VanguardCelestialDrones && Random.nextFloat() < 0.25f)

                    if (isTitanInvincible) {
                        logCombat("ESCUDO AEGIS REPELIU IMPACTO DO CHEFE!")
                        spawnInvincibilitySparkParticles(enemy.position)
                    } else if (isVanguardPassiveDeflect) {
                        logCombat("BARREIRA INTEGRAL ABSORVEU CONTATO COM CHEFE!")
                        spawnShieldDeflectionParticles(enemy.position)
                    } else {
                        spawnExplosion(Offset(playerX, playerY), config.color)
                        damagePlayer(2, "Colisao com Chefe")
                    }
                } else {
                    hitEnemies.add(enemy)
                    val isTitanInvincible = abilityDurationRemaining > 0f && config.selectedShip.ability is TitanShield
                    val isVanguardPassiveDeflect = (config.selectedShip.ability is VanguardCelestialDrones && Random.nextFloat() < 0.25f)

                    if (isTitanInvincible) {
                        logCombat("ESCUDO AEGIS REPELIU COLISÃO!")
                        spawnInvincibilitySparkParticles(enemy.position)
                    } else if (isVanguardPassiveDeflect) {
                        logCombat("BARREIRA ESTELAR ABSORVEU COLISÃO!")
                        spawnShieldDeflectionParticles(enemy.position)
                    } else {
                        spawnExplosion(Offset(playerX, playerY), config.color)
                        damagePlayer(1, "Colisao com Inimigo")
                    }
                }
            }
        }

        enemies.removeAll(hitEnemies)
        bullets.removeAll(hitBullets)
    }

    private fun spawnEnemies() {
        if (activeBoss != null) return // No normal waves during boss flagship engagement!
        val curTime = System.currentTimeMillis()
        
        // 1. Calculate spawn interval dynamically based on difficulty & level
        val spawnInterval = when (config.difficulty) {
            GameDifficulty.FACIL -> {
                // Slower spawn rate (large interval)
                (2000 - (level * 150) - minOf(200, score)).coerceAtLeast(600).toLong()
            }
            GameDifficulty.NORMAL -> {
                // Balanced spawn rate
                (1400 - (level * 160) - minOf(300, score * 2)).coerceAtLeast(350).toLong()
            }
            GameDifficulty.EXTREMO -> {
                // Rapid/relentless spawn rate (small interval)
                (950 - (level * 120) - minOf(400, score * 3)).coerceAtLeast(200).toLong()
            }
        }

        if (curTime - lastEnemySpawnTime > spawnInterval) {
            lastEnemySpawnTime = curTime
            val xPos = Random.nextFloat() * (screenWidth - 80f)
            
            // 2. Faster and more unpredictable enemy movement based on difficulty & level
            val baseSpeed = when (config.difficulty) {
                GameDifficulty.FACIL -> 120f + level * 30f + (score * 0.2f)
                GameDifficulty.NORMAL -> 160f + level * 50f + (score * 0.4f)
                GameDifficulty.EXTREMO -> 220f + level * 80f + (score * 0.6f)
            }
            val finalSpeed = baseSpeed + Random.nextFloat() * 100f

            // 3. Enemy health scaling dynamically based on difficulty and progression
            val enemyMaxHealth = when (config.difficulty) {
                GameDifficulty.FACIL -> 1
                GameDifficulty.NORMAL -> {
                    // Level-based tougher enemies starting level 3
                    if (level >= 3 && Random.nextFloat() < 0.45f) 2 else 1
                }
                GameDifficulty.EXTREMO -> {
                    // Enemies can have up to 3 HP
                    when {
                        level >= 4 && Random.nextFloat() < 0.35f -> 3
                        level >= 2 && Random.nextFloat() < 0.6f -> 2
                        else -> 1
                    }
                }
            }
            
            val enemy = GameObject(
                position = Offset(xPos, -80f),
                size = Size(70f, 70f),
                velocity = Offset(0f, finalSpeed),
                health = enemyMaxHealth,
                maxHealth = enemyMaxHealth,
                // Soft elegant geometric alien colors mapping to design theme notes
                color = when (enemyMaxHealth) {
                    3 -> Color(0xFFCF6679) // Tough crimson alert
                    2 -> Color(0xFFFFB74D) // Semi-tough orange alert
                    else -> listOf(Color(0xFFF2B8B5), Color(0xFFA8C8FF), Color(0xFFD1E4FF), Color(0xFFFFEE66)).random()
                },
                isPlayer = false
            )
            enemies.add(enemy)
        }
    }

    private fun autoFireWeapon() {
        val isApolloPowerActive = abilityDurationRemaining > 0f && config.selectedShip.ability is ApolloBarrage
 
        if (isOverheated && !isApolloPowerActive) return
        val curTime = System.currentTimeMillis()
 
        val fireInterval = if (isApolloPowerActive) 115L else 180L
        if (curTime - lastShotTime > fireInterval) { // rapid fires
            lastShotTime = curTime
            
            // Increment heat gauge
            if (!isApolloPowerActive) {
                val heatIncrement = if (config.selectedShip.ability is SolarisSingularity) 0.035f else 0.055f
                val finalHeatIncrement = if (config.selectedPilot.id == "kinetic") heatIncrement * 0.8f else heatIncrement
                weaponHeat = (weaponHeat + finalHeatIncrement).coerceAtMost(1.0f)
                if (weaponHeat >= 1.0f) {
                    isOverheated = true
                    logCombat("CRITICAL TEMP: SILENCING CANNONS")
                }
            }
 
            val bulletSpeedY = if (config.selectedPilot.id == "mira") -1000f else -850f
 
            // Spawn double bullet symmetry!
            val bulletLeft = GameObject(
                position = Offset(playerX - 22f, playerY - 35f),
                size = Size(8f, 25f),
                velocity = Offset(0f, bulletSpeedY),
                color = config.color,
                isPlayer = true
            )
            val bulletRight = GameObject(
                position = Offset(playerX + 14f, playerY - 35f),
                size = Size(8f, 25f),
                velocity = Offset(0f, bulletSpeedY),
                color = config.color,
                isPlayer = true
            )
            bullets.add(bulletLeft)
            bullets.add(bulletRight)
 
            // Apollo rapid spreads
            if (isApolloPowerActive) {
                val bulletSpreadLeft = GameObject(
                    position = Offset(playerX - 35f, playerY - 20f),
                    size = Size(8f, 20f),
                    velocity = Offset(-250f, bulletSpeedY * 0.9f),
                    color = Color(0xFFD1E4FF),
                    isPlayer = true
                )
                val bulletSpreadRight = GameObject(
                    position = Offset(playerX + 27f, playerY - 20f),
                    size = Size(8f, 20f),
                    velocity = Offset(250f, bulletSpeedY * 0.9f),
                    color = Color(0xFFD1E4FF),
                    isPlayer = true
                )
                bullets.add(bulletSpreadLeft)
                bullets.add(bulletSpreadRight)
            }
 
            GameSoundManager.playLaser()
        }
    }
 
    // Activated Powers: Special spaceship ability!
    fun triggerSpecialAbility(): Boolean {
        if (abilityCharge < 1.0f || isGameOver) return false
 
        abilityCharge = 0.0f
        config.selectedShip.ability.activate(this)
        GameSoundManager.playShield()
 
        // Spawn beautiful triggering flares
        for (i in 0..18) {
            val angle = Random.nextFloat() * 2 * Math.PI
            val speed = Random.nextFloat() * 220f + 100f
            particles.add(
                Particle(
                    position = Offset(playerX, playerY),
                    velocity = Offset(
                        (Math.cos(angle) * speed).toFloat(),
                        (Math.sin(angle) * speed).toFloat()
                    ),
                    color = config.color,
                    size = Random.nextFloat() * 7f + 3f
                )
            )
        }
        return true
    }

    // Activated Powers: Plasma Blast sweeps everything!
    fun triggerPlasmaCannon(): Boolean {
        if (plasmaCharge < 1.0f || isGameOver) return false
        
        plasmaCharge = 0.0f
        logCombat("PLASMA OVERDRIVE DEPLOYED")
        GameSoundManager.playPlasma()
        
        // Spawn particles across screen
        for (enemy in enemies) {
            score += 10
            spawnExplosion(enemy.position + Offset(enemy.size.width / 2f, enemy.size.height / 2f), enemy.color)
        }
        enemies.clear()
        logCombat("HOSTILE FLEET VAPORIZED")
        
        // Create dramatic particle fields upwards
        for (i in 0..40) {
            particles.add(
                Particle(
                    position = Offset(Random.nextFloat() * screenWidth, screenHeight - 400f),
                    velocity = Offset(0f, -Random.nextFloat() * 800f - 200f),
                    color = Color(0xFFF2B8B5),
                    size = Random.nextFloat() * 12f + 6f
                )
            )
        }
        return true
    }

    // Activated Powers: Force shield recharge
    fun triggerShieldRecharge() {
        if (health < maxHealth && !isGameOver) {
            val healAmount = if (config.selectedShip.ability is TitanShield) 2 else 1
            health = (health + healAmount).coerceAtMost(maxHealth)
            logCombat("AUXILIARY SHIELDS RESTORED (+$healAmount HP)")
            GameSoundManager.playShield()
            // shield particles
            for (i in 1..10) {
                particles.add(
                    Particle(
                        position = Offset(playerX, playerY),
                        velocity = Offset((Random.nextFloat() - 0.5f) * 300f, (Random.nextFloat() - 0.5f) * 300f),
                        color = Color(0xFFD1E4FF),
                        size = Random.nextFloat() * 8f + 4f
                    )
                )
            }
        }
    }

    private fun spawnExplosion(pos: Offset, color: Color) {
        GameSoundManager.playExplosion()
        
        // 1. Double overlapping Shockwave Rings
        particles.add(
            Particle(
                position = pos,
                velocity = Offset.Zero,
                color = color.copy(alpha = 0.85f),
                size = 110f,
                decayRate = 2.0f,
                isRing = true,
                ringWidth = 5f
            )
        )
        particles.add(
            Particle(
                position = pos,
                velocity = Offset.Zero,
                color = Color.White.copy(alpha = 0.9f),
                size = 75f,
                decayRate = 3.3f,
                isRing = true,
                ringWidth = 3f
            )
        )

        // 2. High-velocity bright shrapnel sparks
        for (i in 0..12) {
            val angle = Random.nextFloat() * 2 * Math.PI
            val speed = Random.nextFloat() * 450f + 180f
            particles.add(
                Particle(
                    position = pos,
                    velocity = Offset(
                        (Math.cos(angle) * speed).toFloat(),
                        (Math.sin(angle) * speed).toFloat()
                    ),
                    color = Color.White,
                    size = Random.nextFloat() * 3.5f + 1.5f,
                    decayRate = Random.nextFloat() * 2f + 2.5f
                )
            )
        }

        // 3. Fire-to-smoke cloud embers (main color, bright hot-orange/yellow, and charcoal grey smoke)
        for (i in 0..16) {
            val angle = Random.nextFloat() * 2 * Math.PI
            val speed = Random.nextFloat() * 150f + 30f
            val pColor = when (Random.nextInt(4)) {
                0 -> color // Main representative tint of the enemy ship
                1 -> Color(0xFFFFB300) // Deep fiery amber
                2 -> Color(0xFFFF5722) // Hot red-orange flare
                else -> Color(0xFF4A4A4A) // Dark fading smoke cloud
            }
            particles.add(
                Particle(
                    position = pos,
                    velocity = Offset(
                        (Math.cos(angle) * speed).toFloat(),
                        (Math.sin(angle) * speed).toFloat()
                    ),
                    color = pColor,
                    size = Random.nextFloat() * 14f + 6f, // larger puff clouds
                    decayRate = Random.nextFloat() * 1.5f + 1.5f
                )
            )
        }

        // 4. Secondary energy debris trail spark loops
        for (i in 0..10) {
            val angle = Random.nextFloat() * 2 * Math.PI
            val speed = Random.nextFloat() * 280f + 90f
            particles.add(
                Particle(
                    position = pos,
                    velocity = Offset(
                        (Math.cos(angle) * speed).toFloat(),
                        (Math.sin(angle) * speed).toFloat()
                    ),
                    color = color.copy(alpha = 0.7f),
                    size = Random.nextFloat() * 5f + 2f,
                    decayRate = Random.nextFloat() * 2f + 1.2f
                )
            )
        }
    }

    private fun spawnInvincibilitySparkParticles(pos: Offset) {
        for (i in 0..6) {
            particles.add(
                Particle(
                    position = pos,
                    velocity = Offset((Random.nextFloat() - 0.5f) * 180f, (Random.nextFloat() - 0.5f) * 180f),
                    color = Color(0xFFD1E4FF),
                    size = Random.nextFloat() * 5f + 2f
                )
            )
        }
    }

    private fun spawnShieldDeflectionParticles(pos: Offset) {
        for (i in 0..6) {
            particles.add(
                Particle(
                    position = pos,
                    velocity = Offset((Random.nextFloat() - 0.5f) * 180f, (Random.nextFloat() - 0.5f) * 180f),
                    color = Color(0xFF66FFB2),
                    size = Random.nextFloat() * 5f + 2f
                )
            )
        }
    }

    fun spawnExplosionParticlesMicro(pos: Offset, color: Color) {
        for (i in 0..2) {
            particles.add(
                Particle(
                    position = pos,
                    velocity = Offset((Random.nextFloat() - 0.5f) * 100f, (Random.nextFloat() - 0.5f) * 100f),
                    color = color,
                    size = Random.nextFloat() * 3f + 1f
                )
            )
        }
    }

    fun handleTouch(x: Float) {
        // Guard rails
        playerX = x.coerceIn(50f, screenWidth - 50f)
    }
}
