package com.example.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import java.util.UUID
import kotlin.random.Random

enum class ControlScheme {
    JOYSTICK,
    TOUCH_DRAG,
    TAP_BUTTONS
}

// OOP Special Ability hierarchy
sealed class SpecialAbility(
    val id: String,
    val name: String,
    val description: String,
    val duration: Float, // logic duration in seconds
    val baseCooldown: Float = 18.0f // standard recharge time
) {
    abstract fun activate(engine: GameEngine)
    open fun update(engine: GameEngine, dt: Float) {}
    open fun modifyDeltaTime(engine: GameEngine, dt: Float): Float = dt
    open fun onDeactivate(engine: GameEngine) {}
}

class ApolloBarrage : SpecialAbility(
    id = "apollo_barrage",
    name = "BARRAGEM MÍSSEIS",
    description = "Dispara canhões laterais adicionais em leque de plasma azul.",
    duration = 5.5f
) {
    override fun activate(engine: GameEngine) {
        engine.abilityDurationRemaining = duration
        engine.logCombat("APOLLO: BARRAGEM DE MÍSSEIS ATIVADA")
    }
}

class TitanShield : SpecialAbility(
    id = "titan_shield",
    name = "ESCUDO AEGIS",
    description = "Absorve todo o dano por colisão ou fogo inimigo por 6 segundos.",
    duration = 6.0f
) {
    override fun activate(engine: GameEngine) {
        engine.abilityDurationRemaining = duration
        engine.logCombat("TITAN: ESCUDO AEGIS CONECTADO")
    }
}

class PhantomTimeSlow : SpecialAbility(
    id = "phantom_time_slow",
    name = "TEMPO WARP",
    description = "Inimigos e projéteis desaceleram em 70% pelo desvio dimensional.",
    duration = 7.0f
) {
    override fun activate(engine: GameEngine) {
        engine.abilityDurationRemaining = duration
        engine.logCombat("PHANTOM: DILATAÇÃO DE TEMPO ATIVADA")
    }

    override fun modifyDeltaTime(engine: GameEngine, dt: Float): Float {
        return dt * 0.30f
    }
}

class VanguardCelestialDrones : SpecialAbility(
    id = "vanguard_drones",
    name = "DRONES CELESTIAIS",
    description = "Drones duplos autônomos equipados com canhões verdes tracer de repetição.",
    duration = 8.0f
) {
    override fun activate(engine: GameEngine) {
        engine.abilityDurationRemaining = duration
        engine.logCombat("NEBULA: DRONES AUXILIARES ATIVADOS")
    }

    override fun update(engine: GameEngine, dt: Float) {
        val curTime = System.currentTimeMillis()
        if (curTime % 320 < (dt * 1000).coerceAtLeast(30f)) {
            val leftDronePos = Offset(engine.playerX - 60f, engine.playerY)
            val rightDronePos = Offset(engine.playerX + 60f, engine.playerY)
            val droneBulletL = GameObject(
                position = leftDronePos,
                size = Size(6f, 18f),
                velocity = Offset(0f, -900f),
                color = Color(0xFF66FFB2),
                isPlayer = true
            )
            val droneBulletR = GameObject(
                position = rightDronePos,
                size = Size(6f, 18f),
                velocity = Offset(0f, -900f),
                color = Color(0xFF66FFB2),
                isPlayer = true
            )
            engine.bullets.add(droneBulletL)
            engine.bullets.add(droneBulletR)
            GameSoundManager.playLaser()
        }
    }
}

class SolarisSingularity : SpecialAbility(
    id = "solaris_singularity",
    name = "BURACO NEGRO",
    description = "Gera um abismo magnético centralizado que atrai e oblitera oponentes.",
    duration = 5.5f
) {
    override fun activate(engine: GameEngine) {
        engine.abilityDurationRemaining = duration
        engine.logCombat("SOLARIS: GRAVIDADE QUANTICA EMITIDA")
    }

    override fun update(engine: GameEngine, dt: Float) {
        val blackholePos = Offset(engine.screenWidth / 2f, engine.playerY - 260f)
        for (enemy in engine.enemies) {
            val toBh = blackholePos - enemy.position
            val dist = Math.hypot(toBh.x.toDouble(), toBh.y.toDouble()).toFloat()
            if (dist > 12f) {
                val pullForce = (280f / dist).coerceIn(15f, 320f)
                enemy.position += Offset(
                    (toBh.x / dist * pullForce * dt),
                    (toBh.y / dist * pullForce * dt)
                )
            }
            if (dist < 130f) {
                if (Random.nextFloat() < 0.10f) {
                    enemy.health -= 1
                    engine.spawnExplosionParticlesMicro(enemy.position, Color(0xFFFFEE66))
                    if (enemy.health <= 0) {
                        engine.score += 15
                        engine.logCombat("SINGULARITY COLLAPSED OPPONENT")
                    }
                }
            }
        }
        engine.enemies.removeAll { it.health <= 0 }

        if (Random.nextFloat() < 0.4f) {
            val angle = Random.nextFloat() * 2 * Math.PI
            val r = 110f + Random.nextFloat() * 40f
            engine.particles.add(
                Particle(
                    position = blackholePos + Offset((Math.cos(angle) * r).toFloat(), (Math.sin(angle) * r).toFloat()),
                    velocity = Offset(
                        (-Math.sin(angle) * 160f - Math.cos(angle) * 120f).toFloat(),
                        (Math.cos(angle) * 160f - Math.sin(angle) * 120f).toFloat()
                    ),
                    color = Color(0xFFFFEE66),
                    size = Random.nextFloat() * 4.5f + 2f
                )
            )
        }
    }
}

data class Spaceship(
    val id: String,
    val name: String,
    val description: String,
    val velocity: Int,    // 1 to 5
    val armor: Int,       // 1 to 5
    val firepower: Int,   // 1 to 5
    val specialAbility: String,
    val ability: SpecialAbility,
    val shape: ShipShape,
    val color: Color
)

data class PilotAvatar(
    val id: String,
    val name: String,
    val description: String,
    val avatarEmoji: String,
    val skillBonus: String
)

val ALL_SPACESHIPS = listOf(
    Spaceship(
        id = "apollo",
        name = "APOLLO FIGHTER",
        description = "Caça de patrulha ágil e dinâmico. Possui canhões de plasma duplos calibrados.",
        velocity = 4,
        armor = 3,
        firepower = 3,
        specialAbility = "Resfriamento Rápido (Armas resfriam mais rápido)",
        ability = ApolloBarrage(),
        shape = ShipShape.FIGHTER,
        color = Color(0xFFD1E4FF) // GeoIceBlue
    ),
    Spaceship(
        id = "titan",
        name = "TITAN CRUISER",
        description = "Fortaleza blindada estelar de combate pesado. Absolve impactos enormes.",
        velocity = 2,
        armor = 5,
        firepower = 4,
        specialAbility = "Matriz Reforçada (+Escudo Inicial e reparo turbinado)",
        ability = TitanShield(),
        shape = ShipShape.CRUISER,
        color = Color(0xFF8BA4C8) // GeoSlate / Gray
    ),
    Spaceship(
        id = "phantom",
        name = "PHANTOM FAST",
        description = "Interceptor experimental leve capaz de desferir ataques surpresa velozes.",
        velocity = 5,
        armor = 2,
        firepower = 3,
        specialAbility = "Super Carga Plasma (Canhão carrega ultra rápido)",
        ability = PhantomTimeSlow(),
        shape = ShipShape.INTERCEPTOR,
        color = Color(0xFFF2B8B5) // GeoHeaterRed / Coral pink
    ),
    Spaceship(
        id = "vanguard",
        name = "NEBULA COBALT",
        description = "Nave vanguardista e equilibrada com liga eletromagnética reflexiva.",
        velocity = 3,
        armor = 4,
        firepower = 3,
        specialAbility = "Barreira Estelar (Resistência passiva extra de casco)",
        ability = VanguardCelestialDrones(),
        shape = ShipShape.FIGHTER,
        color = Color(0xFF66FFB2) // Neon green
    ),
    Spaceship(
        id = "solaris",
        name = "SOLARIS ECLIPSE",
        description = "Protótipo dotado de canhão térmico instável movido por fusão solar.",
        velocity = 4,
        armor = 2,
        firepower = 5,
        specialAbility = "Pulso de Antimatéria (Amplo limite de calor de laser)",
        ability = SolarisSingularity(),
        shape = ShipShape.INTERCEPTOR,
        color = Color(0xFFFFEE66) // Neon yellow
    )
)

val ALL_PILOTS = listOf(
    PilotAvatar(
        id = "vance",
        name = "CAPT. VANCE",
        description = "Piloto lendário com reflexos aprimorados ciberneticamente.",
        avatarEmoji = "👨‍🚀",
        skillBonus = "+15% Escudo"
    ),
    PilotAvatar(
        id = "mira",
        name = "MIRA METEOR",
        description = "Estrategista ágil do cinturão orbital externo de Orion.",
        avatarEmoji = "🧑‍🚀",
        skillBonus = "+15% Velocidade"
    ),
    PilotAvatar(
        id = "kinetic",
        name = "KAI KINETIC",
        description = "Navegador de inteligência artificial de silício avançada.",
        avatarEmoji = "🤖",
        skillBonus = "-20% Aquecimento"
    )
)

data class GameLevel(
    val number: Int,
    val name: String,
    val fieldName: String,
    val description: String,
    val fieldColor: Color,
    val starColor: Color,
    val nebulaColor: Color?,
    val scoreThreshold: Int
)

val ALL_LEVELS: List<GameLevel> = run {
    val list = mutableListOf<GameLevel>()
    val baseSectors = listOf(
        Triple("CINTURÃO DE ASTEROIDES", "Cinturão de Asteroides", "Setor primário denso. Poeira interestelar padrão e detritos cósmicos."),
        Triple("NÉVOA DE NÉON", "Névoa de Néon", "Tempestades iônicas de plasma fluorescente e anomalias de poeira cósmica."),
        Triple("ABISMO DE ANTIMATÉRIA", "Abismo de Antimatéria", "Radiação roxa de pulsares distantes e perturbações no espaço-tempo."),
        Triple("TEMPESTADE SOLAR", "Tempestade Solar", "Calor térmico e ventos iônicos intensos sob influência de uma gigante vermelha."),
        Triple("NÚCLEO DA GALÁXIA", "Núcleo da Galáxia", "O centro magnético galáctico. Radiação cósmica instável e horizonte de eventos."),
        Triple("VÓRTICE COBALTO", "Vórtice Cobalto", "Nuvem de gás eletromagnético azulado com ventos solares carregados."),
        Triple("NEBULOSA DA FÊNIX", "Nebulosa da Fênix", "Berçário estelar com densas nuvens infravermelhas e energia de fusão."),
        Triple("HORIZONTE ESMERALDA", "Horizonte Esmeralda", "Anomalias de radiação gama verde gerando campos gravitacionais instáveis."),
        Triple("CANYON DE QUANTUM", "Canyon de Quantum", "Fendas subatômicas abertas no espaço profundo com dobra espacial."),
        Triple("FALHA HIPERESPAÇO", "Falha Hiperespaço", "Setor de fenda temporal onde a velocidade da luz é distorcida.")
    )

    val baseColors = listOf(
        Color(0xFF030712) to Color.White,
        Color(0xFF021B10) to Color(0xFF66FFB2),
        Color(0xFF13021E) to Color(0xFFBB86FC),
        Color(0xFF1F0D02) to Color(0xFFFFEE66),
        Color(0xFF1A0105) to Color(0xFFF2B8B5),
        Color(0xFF011627) to Color(0xFF00E5FF),
        Color(0xFF100E17) to Color(0xFFFF8906),
        Color(0xFF0D2519) to Color(0xFF50E3C2),
        Color(0xFF1E1035) to Color(0xFFF45B69),
        Color(0xFF001F3F) to Color(0xFF7FDBFF)
    )

    val nebulaColors = listOf(
        null,
        Color(0x1A00E676),
        Color(0x1ABB86FC),
        Color(0x1AFF9800),
        Color(0x1ACF6679),
        Color(0x1A00E5FF),
        Color(0x1AFF7043),
        Color(0x1A2ECC71),
        Color(0x1AE91E63),
        Color(0x1A39CCCC)
    )

    for (i in 1..120) {
        val baseIndex = (i - 1) % baseSectors.size
        val (baseName, baseField, baseDesc) = baseSectors[baseIndex]
        val (bgColor, starColor) = baseColors[baseIndex]
        val nebColor = nebulaColors[baseIndex]
        
        list.add(
            GameLevel(
                number = i,
                name = "SETOR $i: $baseName",
                fieldName = baseField,
                description = "$baseDesc Nível de perigo $i.",
                fieldColor = bgColor,
                starColor = starColor,
                nebulaColor = nebColor,
                scoreThreshold = (i - 1) * 350
            )
        )
    }
    list
}

enum class GameDifficulty {
    FACIL,
    NORMAL,
    EXTREMO
}

data class ShipConfig(
    val selectedShip: Spaceship = ALL_SPACESHIPS[0],
    val selectedPilot: PilotAvatar = ALL_PILOTS[0],
    val controlScheme: ControlScheme = ControlScheme.JOYSTICK,
    val isSoundEnabled: Boolean = true,
    val shieldCapacity: Float = 100f,
    val multiplayerMode: Boolean = true,
    val difficulty: GameDifficulty = GameDifficulty.NORMAL,
    val isVibrationEnabled: Boolean = true,
    val selectedLevelNumber: Int = 1
) {
    // Computes legacy fields to provide full source level compatibility
    val color: Color get() = selectedShip.color
    val shape: ShipShape get() = selectedShip.shape
    val pilotName: String get() = selectedPilot.name
    val selectedLevel: GameLevel get() = ALL_LEVELS.firstOrNull { it.number == selectedLevelNumber } ?: ALL_LEVELS[0]
}

enum class ShipShape {
    FIGHTER,
    CRUISER,
    INTERCEPTOR
}

enum class BulletType {
    NORMAL,
    PLASMA,
    ENEMY,
    ALLIED,
    DIAMOND
}

data class GameObject(
    val id: String = UUID.randomUUID().toString(),
    var position: Offset,
    var size: Size,
    var velocity: Offset = Offset.Zero,
    var health: Int = 1,
    val color: Color = Color.White,
    val isPlayer: Boolean = false,
    val isAlly: Boolean = false,
    val bulletType: BulletType = BulletType.NORMAL,
    val maxHealth: Int = 1,
    val isBoss: Boolean = false
) {
    val bounds: androidx.compose.ui.geometry.Rect
        get() = androidx.compose.ui.geometry.Rect(position, size)
}

data class Particle(
    val id: String = UUID.randomUUID().toString(),
    var position: Offset,
    var velocity: Offset,
    var life: Float = 1f,
    val color: Color,
    val size: Float,
    val decayRate: Float = 2.5f,
    val isRing: Boolean = false,
    val ringWidth: Float = 4f
)

data class CombatLog(
    val text: String,
    val color: Color,
    val timestamp: Long = System.currentTimeMillis()
)

