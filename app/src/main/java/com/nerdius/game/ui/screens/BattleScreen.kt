package com.nerdius.game.ui.screens

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.text.style.TextOverflow
import com.nerdius.game.audio.LocalSound
import com.nerdius.game.audio.Sfx
import com.nerdius.game.data.model.BattleReward
import com.nerdius.game.data.model.GameItem
import com.nerdius.game.data.model.gradeArt
import com.nerdius.game.data.model.gradeForPercent
import com.nerdius.game.data.model.Question
import com.nerdius.game.ui.components.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import kotlin.math.ceil
import kotlin.math.roundToInt

// ---------------------------------------------------------------------------
// Tuning — mirrors the web PhaserWorld / BattleQuiz constants
// ---------------------------------------------------------------------------

private const val QUESTION_TIME_MS = 15_000L
private const val WORLD_WIDTH = 360f            // logical world width
private const val PLAYER_X = 92f                // logical x of Olan
private const val ENEMY_X = 262f                // logical x of the enemy
private const val GROUND_Y = 0.74f              // savannah ground line, fraction of stage height
private const val WALK_SPEED = 96f              // logical units / s
private const val ACTOR_GROUND_SPEED = 0.76f    // speed of the layer the actors stand on
private const val BACKGROUND_ASPECT = 3973f / 3000f
private val ACTOR_SIZE = ((1.95f / 2.54f) * 96f * 1.5f).dp
private const val PLAYER_MAX_HP = 3
private const val PLAYER_MAX_ARMOR = 2
private const val ENEMY_MAX_HP = 5

/** Savannah parallax: 11 layers, far → near. Layers at index >= 8 render in front of the actors. */
private val SAVANNAH_LAYERS = listOf(0f, 0.04f, 0.07f, 0.1f, 0.14f, 0.2f, 0.68f, 0.76f, 0.95f, 1.05f, 1.2f)
    .mapIndexed { i, speed -> "savannah parallax/Savannah Parallax/compressed/${i + 1}.webp" to speed }
private const val FOREGROUND_FROM = 8
private val RAY_COLOR = Color(0xFFFFF5D6).copy(alpha = 0.045f)

private val SNARGER_CORRECT = listOf(
    "Hisssss... My battery is draining...",
    "Hissss... cut me some slack, they're gonna do this to me at work tomorrow.",
)
private val SNARGER_WRONG = listOf("Hissssssss... Focus!", "Hisssss... Pay attention!")
private val SNARGER_IDLE = listOf(
    "Japan is turning footsteps into electricity.",
    "Quick, I don't have all day.",
    "I'm hungry...",
    "Hiss.",
)

private fun seedOf(value: String) = value.fold(7L) { acc, c -> (acc * 31 + c.code) and 0xFFFFFFFFL }

private fun snargerPrompt(question: Question): String {
    val seed = seedOf(question.id)
    var text = "Hiss${"s".repeat(5 + (seed % 12).toInt())}... ${question.prompt}"
    when ((seed % 4).toInt()) {
        0 -> text = "$text Ssssspeak fast."
        1 -> text = "${SNARGER_IDLE[((seed ushr 2) % SNARGER_IDLE.size).toInt()]} $text"
    }
    return text
}

private fun snargerFeedback(question: Question, correct: Boolean): String {
    val seed = seedOf("${question.id}:feedback")
    val lines = if (correct) SNARGER_CORRECT else SNARGER_WRONG
    return lines[(seed % lines.size).toInt()]
}

private fun gradeFor(correct: Int, total: Int) = gradeForPercent(if (total > 0) correct * 100 / total else 0)


// ---------------------------------------------------------------------------
// Sprite sheets
// ---------------------------------------------------------------------------

private class SpriteSheet(val image: ImageBitmap, val frames: List<IntRect>) {
    data class IntRect(val x: Int, val y: Int, val w: Int, val h: Int)
}

private fun loadSpriteSheet(context: Context, dir: String): SpriteSheet? = runCatching {
    val json = JSONObject(context.assets.open("$dir/spritesheet.webp.json").bufferedReader().use { it.readText() })
    val framesJson = json.getJSONObject("frames")
    val frames = framesJson.keys().asSequence().toList().sorted().map { key ->
        val f = framesJson.getJSONObject(key).getJSONObject("frame")
        SpriteSheet.IntRect(f.getInt("x"), f.getInt("y"), f.getInt("w"), f.getInt("h"))
    }
    val bitmap = context.assets.open("$dir/spritesheet.webp").use { android.graphics.BitmapFactory.decodeStream(it) }
    bitmap.prepareToDraw()
    SpriteSheet(bitmap.asImageBitmap(), frames)
}.getOrNull()

/** Decoded sheets are kept for the process lifetime so retries / later battles start instantly. */
private val spriteSheetCache = java.util.concurrent.ConcurrentHashMap<String, SpriteSheet>()

private val battleSheets = listOf("character/olan-idle", "character/olan-attack", "character/snarger-idle")

/** Decodes the battle sprites ahead of time; the door transition runs this while the doors are shut. */
suspend fun preloadBattleArt(context: Context) = withContext(Dispatchers.IO) {
    for (dir in battleSheets) {
        if (!spriteSheetCache.containsKey(dir)) loadSpriteSheet(context.applicationContext, dir)?.let { spriteSheetCache[dir] = it }
    }
}

@Composable
private fun rememberSpriteSheet(dir: String): SpriteSheet? {
    val context = LocalContext.current
    val sheet by produceState(spriteSheetCache[dir], dir) {
        if (value == null) {
            value = withContext(Dispatchers.IO) {
                loadSpriteSheet(context.applicationContext, dir)?.also { spriteSheetCache[dir] = it }
            }
        }
    }
    return sheet
}

/** Draws [frame] with its bottom-centre at ([x], [bottom]), scaled to [size] px square. */
private fun DrawScope.drawFrame(
    sheet: SpriteSheet,
    frame: Int,
    x: Float,
    bottom: Float,
    size: Float,
    alpha: Float = 1f,
    colorFilter: ColorFilter? = null,
) {
    val f = sheet.frames[frame.mod(sheet.frames.size)]
    val s = size.roundToInt()
    drawImage(
        sheet.image,
        srcOffset = IntOffset(f.x, f.y),
        srcSize = IntSize(f.w, f.h),
        dstOffset = IntOffset((x - size / 2).roundToInt(), (bottom - size).roundToInt()),
        dstSize = IntSize(s, s),
        alpha = alpha,
        colorFilter = colorFilter,
        filterQuality = FilterQuality.Medium,
    )
}

// ---------------------------------------------------------------------------
// Battle state
// ---------------------------------------------------------------------------

private enum class Phase { Walking, Question, Feedback, Result }

private data class Feedback(val question: Question, val selected: Int?, val correct: Boolean)

/**
 * The battle scene (web: BattleScreen.tsx + BattleQuiz.tsx + PhaserWorld.tsx).
 * Asks the chapter's questions; [onFinished] pays out and saves the result once the battle ends.
 */
@Composable
fun BattleScreen(
    questions: List<Question>,
    sourceLabel: String,
    potion: GameItem?,
    onUsePotion: () -> Unit,
    onFinished: (correct: Int, total: Int, passed: Boolean) -> BattleReward,
    onExit: () -> Unit,
) {
    var attempt by remember { mutableIntStateOf(0) }
    key(attempt) {
        BattleSession(
            questions = questions,
            sourceLabel = sourceLabel,
            potion = potion,
            onUsePotion = onUsePotion,
            onFinished = onFinished,
            onRestart = { attempt++ },
            onExit = onExit,
        )
    }
}

@Composable
private fun BattleSession(
    questions: List<Question>,
    sourceLabel: String,
    potion: GameItem?,
    onUsePotion: () -> Unit,
    onFinished: (correct: Int, total: Int, passed: Boolean) -> BattleReward,
    onRestart: () -> Unit,
    onExit: () -> Unit,
) {
    val density = LocalDensity.current
    val sound = LocalSound.current

    var phase by remember { mutableStateOf(Phase.Walking) }
    var index by remember { mutableIntStateOf(0) }
    var correctCount by remember { mutableIntStateOf(0) }
    var playerHp by remember { mutableIntStateOf(PLAYER_MAX_HP) }
    var armor by remember { mutableIntStateOf(PLAYER_MAX_ARMOR) }
    var enemyHp by remember { mutableIntStateOf(ENEMY_MAX_HP) }
    var feedback by remember { mutableStateOf<Feedback?>(null) }
    var selected by remember { mutableStateOf<Int?>(null) }
    var paused by remember { mutableStateOf(false) }
    var potionUsed by remember { mutableStateOf(false) }
    var reward by remember { mutableStateOf<BattleReward?>(null) }

    // World animation state. Only derived flags are read during composition so the
    // per-frame clock redraws the canvas without recomposing the whole screen.
    val world = remember { WorldState() }
    val worldBusy by remember { derivedStateOf { world.busy } }

    val question = questions.getOrNull(index)
    val prompt = remember(question) { question?.let(::snargerPrompt) ?: "" }
    var typed by remember { mutableIntStateOf(0) }
    var remainingMs by remember { mutableLongStateOf(QUESTION_TIME_MS) }
    // Only this flag is read during composition; the per-character / per-tick values are read
    // in small child scopes so the whole battle screen doesn't recompose 20-35 times a second.
    val promptDone by remember(prompt) { derivedStateOf { typed >= prompt.length } }

    BackHandler { paused = true }

    // Typewriter effect (28ms per character)
    LaunchedEffect(question?.id, phase) {
        if (phase != Phase.Question) return@LaunchedEffect
        typed = 0
        while (typed < prompt.length) {
            delay(28)
            if (!paused) typed++
        }
    }

    fun submit(choice: Int?) {
        val q = question ?: return
        if (phase != Phase.Question) return
        val correct = choice != null && choice == q.answerIndex
        feedback = Feedback(q, choice, correct)
        phase = Phase.Feedback
        if (correct) {
            correctCount++
            enemyHp = (enemyHp - 1).coerceAtLeast(0)
            world.heroAttack(enemyDefeated = enemyHp == 0)
            sound?.play(Sfx.Correct)
            sound?.play(Sfx.Attack, volume = 0.8f)
            // The hit lands mid-swing (see WorldState.heroAttack).
            sound?.playLater(Sfx.Thud, (WorldState.ATTACK_SECONDS * 0.55f * 1000).toLong())
            if (enemyHp == 0) sound?.playLater(Sfx.Pop, (WorldState.ATTACK_SECONDS * 1000).toLong())
        } else {
            if (armor > 0) armor-- else playerHp = (playerHp - 1).coerceAtLeast(0)
            world.heroHurt()
            sound?.play(Sfx.Wrong)
            sound?.play(Sfx.Hurt, volume = 0.7f)
        }
    }

    // Question timer: starts once the prompt has finished typing.
    LaunchedEffect(question?.id, phase, promptDone, paused) {
        if (phase != Phase.Question || !promptDone || paused) return@LaunchedEffect
        if (remainingMs <= 0) return@LaunchedEffect
        var last = System.nanoTime()
        while (isActive && remainingMs > 0) {
            delay(50)
            val now = System.nanoTime()
            remainingMs = (remainingMs - (now - last) / 1_000_000).coerceAtLeast(0)
            last = now
        }
        if (remainingMs <= 0L) submit(null)
    }

    fun next() {
        val answered = index + 1
        feedback = null
        selected = null
        remainingMs = QUESTION_TIME_MS
        if (playerHp == 0 || answered >= questions.size) {
            index = answered.coerceAtMost(questions.size - 1)
            phase = Phase.Result
            if (reward == null) {
                val passed = playerHp > 0
                reward = onFinished(correctCount, questions.size, passed)
                if (passed) {
                    sound?.play(Sfx.Victory)
                    sound?.playLater(Sfx.Cash, 1200)
                } else {
                    sound?.play(Sfx.Wrong)
                }
            }
            return
        }
        index = answered
        if (enemyHp == 0) {
            enemyHp = ENEMY_MAX_HP
            world.spawnEnemy()
            phase = Phase.Walking
        } else {
            phase = Phase.Question
        }
    }

    // World clock
    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        while (isActive) {
            withFrameNanos { now ->
                val dt = ((now - last) / 1_000_000_000f).coerceAtMost(0.05f)
                last = now
                if (!paused) world.tick(dt)
            }
            if (phase == Phase.Walking && Snapshot.withoutReadObservation { world.arrived }) phase = Phase.Question
        }
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF63351E))
            .systemBarsPadding()
            .background(Color(0xFFFFF1D4))
    ) {
        val stageHeight = (maxHeight - 420.dp).coerceIn(160.dp, maxHeight * 0.55f)
        Column(Modifier.fillMaxSize()) {
            // ------------------------------------------------------------- stage
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(stageHeight)
                    .background(Color(0xFFD9BD91))
                    .clipToBounds()
            ) {
                BattleWorld(world, Modifier.fillMaxSize())

                if (question != null && (phase == Phase.Question || phase == Phase.Feedback)) {
                    SpeechBubble(
                        text = { feedback?.let { snargerFeedback(it.question, it.correct) } ?: prompt.take(typed) },
                        modifier = Modifier
                            .padding(start = 8.dp, end = 8.dp, top = 76.dp)
                            .fillMaxWidth(),
                    )
                }
                if (phase == Phase.Question && promptDone) {
                    QuestionTimer(
                        { remainingMs },
                        Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp)
                    )
                }
                MenuToggle(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 12.dp, end = 12.dp)
                ) { paused = true }

                if (phase == Phase.Walking && index == 0) {
                    EastMarker(Modifier.align(Alignment.TopStart).padding(start = 12.dp, top = 142.dp - 76.dp))
                }

                val shown = if (phase == Phase.Result) questions.size else index + 1
                BattleProgressBar(
                    current = shown,
                    total = questions.size,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(start = 10.dp, end = 10.dp, bottom = 10.dp)
                        .fillMaxWidth()
                )
            }

            // ------------------------------------------------------------- lower panel
            Box(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(Color(0xFF63351E))
            ) {
                AssetImage(GameArt.answerBox, Modifier.matchParentSize(), ContentScale.FillBounds)
                Column(Modifier.fillMaxSize()) {
                    HealthRow(
                        playerHp = playerHp,
                        armor = armor,
                        enemyHp = enemyHp,
                        showEnemy = phase == Phase.Question || phase == Phase.Feedback,
                    )
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 12.dp, vertical = 16.dp)
                    ) {
                        when (phase) {
                            Phase.Result -> ResultPanel(
                                correct = correctCount,
                                total = questions.size,
                                defeated = playerHp == 0,
                                reward = reward,
                                onRetry = onRestart,
                                onExit = onExit,
                            )
                            Phase.Feedback -> feedback?.let { fb ->
                                FeedbackPanel(fb, attackInProgress = worldBusy) { next() }
                            }
                            Phase.Question -> question?.let { q ->
                                QuizForm(
                                    question = q,
                                    selected = selected,
                                    enabled = promptDone && !paused,
                                    sourceLabel = sourceLabel,
                                    potion = potion,
                                    potionUsed = potionUsed,
                                    canUsePotion = potion != null && playerHp < PLAYER_MAX_HP && !potionUsed,
                                    onSelect = { selected = it },
                                    onSubmit = { submit(selected) },
                                    onUsePotion = {
                                        sound?.play(Sfx.Potion)
                                        potionUsed = true
                                        playerHp = (playerHp + 1).coerceAtMost(PLAYER_MAX_HP)
                                        onUsePotion()
                                    },
                                )
                            }
                            Phase.Walking -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    if (index == 0) "Heading east..." else "Onward to the next foe...",
                                    style = gameText(18.sp, Color(0xFFFFF1D4), textShadow(0.6f)),
                                )
                            }
                        }
                    }
                }
            }
        }

        if (paused) {
            PauseMenu(
                onResume = { paused = false },
                onRestart = onRestart,
                onExit = onExit,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// World (parallax + actors) — replaces the web Phaser canvas
// ---------------------------------------------------------------------------

private class WorldState {
    var time by mutableFloatStateOf(0f)
    /** Scrolled distance in logical world units. */
    var distance by mutableFloatStateOf(0f)
    /** Remaining logical distance before the enemy reaches its spot (0 = arrived). */
    var enemyApproach by mutableFloatStateOf(170f)
    var enemyVisible by mutableStateOf(true)
    var enemyAlpha by mutableFloatStateOf(1f)
    var attackStart by mutableFloatStateOf(-10f)
    var hurtStart by mutableFloatStateOf(-10f)
    var enemyHitStart by mutableFloatStateOf(-10f)
    private var pendingDefeat = false

    val arrived get() = enemyApproach <= 0f && enemyVisible && enemyAlpha >= 1f
    val walking get() = enemyApproach > 0f
    val attacking get() = time - attackStart < ATTACK_SECONDS
    val busy get() = attacking || time - hurtStart < 0.5f || (pendingDefeat && enemyAlpha > 0f)

    fun tick(dt: Float) {
        time += dt
        if (enemyApproach > 0f) {
            val step = WALK_SPEED * dt
            distance += step
            enemyApproach = (enemyApproach - step * ACTOR_GROUND_SPEED).coerceAtLeast(0f)
        }
        // Enemy hit lands mid-swing; defeat fade starts once the swing finishes.
        if (pendingDefeat && !attacking) {
            enemyAlpha = (enemyAlpha - dt / 0.4f).coerceAtLeast(0f)
            if (enemyAlpha == 0f) {
                pendingDefeat = false
                enemyVisible = false
            }
        }
    }

    fun heroAttack(enemyDefeated: Boolean) {
        attackStart = time
        enemyHitStart = time + ATTACK_SECONDS * 0.55f
        pendingDefeat = enemyDefeated
    }

    fun heroHurt() {
        hurtStart = time
    }

    fun spawnEnemy() {
        enemyVisible = true
        enemyAlpha = 1f
        enemyApproach = 170f
    }

    companion object {
        const val ATTACK_SECONDS = 17f / 12f
    }
}

@Composable
private fun BattleWorld(world: WorldState, modifier: Modifier) {
    val layers = SAVANNAH_LAYERS.map { (path, speed) -> rememberAssetBitmap(path) to speed }
    val olanIdle = rememberSpriteSheet("character/olan-idle")
    val olanAttack = rememberSpriteSheet("character/olan-attack")
    val snarger = rememberSpriteSheet("character/snarger-idle")
    val density = LocalDensity.current
    val actorPx = with(density) { ACTOR_SIZE.toPx() }
    val hurtFilter = remember { ColorFilter.tint(Color(0x99FF3948), BlendMode.SrcAtop) }
    val hitFilter = remember { ColorFilter.tint(Color(0xAAFFFFFF), BlendMode.SrcAtop) }

    val rayPath = remember { Path() }

    Canvas(modifier) {
        val t = world.time
        val scale = size.width / WORLD_WIDTH
        val tileH = size.height
        val tileW = tileH * BACKGROUND_ASPECT
        val copies = ceil(size.width / tileW).toInt() + 1
        val groundY = tileH * GROUND_Y

        fun drawLayer(i: Int) {
            val (image, speed) = layers[i]
            image ?: return
            val offset = (world.distance * scale * speed) % tileW
            for (c in 0 until copies) {
                drawImage(
                    image,
                    dstOffset = IntOffset((c * tileW - offset).roundToInt(), 0),
                    dstSize = IntSize(ceil(tileW).toInt() + 1, ceil(tileH).toInt()),
                    filterQuality = FilterQuality.Medium,
                )
            }
        }

        for (i in 0 until FOREGROUND_FROM) drawLayer(i)

        // ---- enemy (Snarger)
        if (world.enemyVisible && snarger != null) {
            val enemySize = actorPx * 1.5f * 525f / 525f
            val ex = ENEMY_X * scale + world.enemyApproach * scale
            val sinceHit = t - world.enemyHitStart
            val shake = if (sinceHit in 0f..0.35f) kotlin.math.sin(sinceHit * 60f) * 4f * (1f - sinceHit / 0.35f) else 0f
            drawOval(
                Color(0xFF443423).copy(alpha = 0.24f * world.enemyAlpha),
                topLeft = Offset(ex - actorPx * 0.375f, groundY - 5f),
                size = Size(actorPx * 0.75f, 4.dp.toPx()),
            )
            drawFrame(
                snarger, (t * 7).toInt(), ex + shake, groundY, enemySize,
                alpha = world.enemyAlpha,
                colorFilter = if (sinceHit in 0f..0.18f) hitFilter else null,
            )
        }

        // ---- hero (Olan)
        val hx = PLAYER_X * scale
        val bob = if (world.walking) kotlin.math.abs(kotlin.math.sin(t * 9f)) * -3f * density.density else 0f
        drawOval(
            Color(0xFF443423).copy(alpha = 0.24f),
            topLeft = Offset(hx - actorPx * 0.375f, groundY - 5f),
            size = Size(actorPx * 0.75f, 4.dp.toPx()),
        )
        val sinceHurt = t - world.hurtStart
        val hurtShake = if (sinceHurt in 0f..0.45f) kotlin.math.sin(sinceHurt * 55f) * 5f * (1f - sinceHurt / 0.45f) else 0f
        if (world.attacking && olanAttack != null) {
            val frame = ((t - world.attackStart) * 12f).toInt().coerceAtMost(olanAttack.frames.size - 1)
            val attackSize = actorPx * 2f * 425f / 384f
            drawFrame(olanAttack, frame, hx, groundY + attackSize * 0.25f, attackSize)
        } else if (olanIdle != null) {
            drawFrame(
                olanIdle, (t * 7).toInt(), hx + hurtShake, groundY + bob, actorPx,
                colorFilter = if (sinceHurt in 0f..0.3f) hurtFilter else null,
            )
        }

        for (i in FOREGROUND_FROM until layers.size) drawLayer(i)

        // ---- godrays
        val drift = (world.distance * 0.035f * scale) % 150f
        val source = size.width * 0.08f - drift
        for (i in 0 until 5) {
            val top = source + i * 10f
            val spread = size.height * 0.16f + i * 150f
            rayPath.reset()
            rayPath.moveTo(top, 0f); rayPath.lineTo(top + 16f, 0f)
            rayPath.lineTo(top + spread + 52f, size.height); rayPath.lineTo(top + spread, size.height); rayPath.close()
            drawPath(rayPath, RAY_COLOR)
        }
    }
}

// ---------------------------------------------------------------------------
// Stage HUD
// ---------------------------------------------------------------------------

@Composable
private fun SpeechBubble(text: () -> String, modifier: Modifier) {
    val ink = Color(0xFF17130F)
    val paper = Color(0xFFFFFDF6)
    val shape = RoundedCornerShape(18.dp)
    Box(modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(paper)
                .border(2.dp, ink, shape)
                .padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AssetImage(
                GameArt.snargerProfile,
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(2.dp, ink, CircleShape),
                ContentScale.Crop,
            )
            Text(
                text(),
                style = bodyText(15.sp, Color(0xFF194B2D), FontWeight.ExtraBold),
                lineHeight = 18.sp,
                modifier = Modifier.weight(1f),
            )
        }
        // Tail at 73% pointing down towards the enemy
        BoxWithConstraints(Modifier.matchParentSize()) {
            val tail = GenericShape { size, _ ->
                moveTo(0f, 0f); lineTo(size.width, 0f); lineTo(size.width / 2f, size.height); close()
            }
            Box(
                Modifier
                    .offset(x = maxWidth * 0.73f, y = maxHeight - 1.dp)
                    .size(24.dp, 15.dp)
                    .background(ink, tail)
            )
            Box(
                Modifier
                    .offset(x = maxWidth * 0.73f + 3.dp, y = maxHeight - 2.dp)
                    .size(18.dp, 11.dp)
                    .background(paper, tail)
            )
        }
    }
}

@Composable
private fun QuestionTimer(remainingMs: () -> Long, modifier: Modifier) {
    // Recompose once per second (not every 50ms tick); the arc reads the raw value at draw time.
    val seconds by remember { derivedStateOf { ceil(remainingMs() / 1000.0).toInt() } }
    val color = when {
        seconds <= 5 -> Color(0xFFFF756C)
        seconds <= 10 -> Color(0xFFFFD36A)
        else -> Color(0xFFA8EE73)
    }
    val animated by animateColorAsState(color, tween(200), label = "timer")
    Box(
        modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(Color(0xFF4C2E1B)),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 4.dp.toPx() * size.width / 48.dp.toPx()
            val r = size.width * 21f / 48f
            val tl = Offset(center.x - r, center.y - r)
            drawCircle(Color(0xFF775033), r, style = Stroke(stroke))
            val fraction = remainingMs() / QUESTION_TIME_MS.toFloat()
            drawArc(animated, -90f, 360f * fraction, false, tl, Size(r * 2, r * 2), style = Stroke(stroke))
        }
        Text(
            "$seconds",
            style = gameText(24.sp, if (seconds <= 5) animated else Color(0xFFFFF1D4)),
        )
    }
}

@Composable
private fun MenuToggle(modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .size(48.dp)
            .pressable(pressedOffset = 1.dp, onClick = onClick)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF735034)),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(26.dp)) {
            val w = 2.5.dp.toPx() * size.width / 26.dp.toPx() * 26f / 24f
            val u = size.width / 24f
            for (y in listOf(6f, 12f, 18f)) {
                drawLine(Color(0xFFFFF5DF), Offset(4 * u, y * u), Offset(20 * u, y * u), w, StrokeCap.Round)
            }
        }
    }
}

@Composable
private fun EastMarker(modifier: Modifier) {
    Row(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xB34C2E1B))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text("EAST", style = gameText(14.sp, Color(0xFFFFF4C8)))
        GameIconGlyph(GameIcon.ChevronRight, 18.dp, Color(0xFFFFF4C8))
    }
}

@Composable
private fun BattleProgressBar(current: Int, total: Int, modifier: Modifier) {
    val fraction by animateFloatAsState(
        if (total == 0) 0f else (current - 1).coerceAtLeast(0) / total.toFloat(),
        tween(400),
        label = "progress",
    )
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier
            .height(22.dp)
            .clip(shape)
            .background(Color(0xFF352113))
            .padding(2.5.dp)
            .clip(shape)
            .background(Color(0xFFFFF4D9)),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .fillMaxWidth(fraction)
                .clip(shape)
                .background(Color(0xFF2F8FFF))
        )
        Text("$current/$total", style = gameText(13.sp, Color(0xFF352113)))
    }
}

// ---------------------------------------------------------------------------
// Health row (hearts on the plank)
// ---------------------------------------------------------------------------

@Composable
private fun HealthRow(playerHp: Int, armor: Int, enemyHp: Int, showEnemy: Boolean) {
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
    ) {
        AssetImage(
            GameArt.navPlank,
            Modifier
                .align(Alignment.Center)
                .requiredSize(maxWidth * 1.2f, 48.dp + 20.dp)
                .offset(y = 2.dp),
            ContentScale.FillBounds,
        )
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier
                    .weight(1f)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ProfileBadge(GameArt.olanProfile)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        repeat(PLAYER_MAX_ARMOR) { ArmorPip(filled = it < armor) }
                    }
                    Hearts(playerHp, PLAYER_MAX_HP)
                }
            }
            Row(
                Modifier
                    .weight(1f)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
            ) {
                if (showEnemy) {
                    Hearts(enemyHp, ENEMY_MAX_HP)
                    ProfileBadge(GameArt.snargerProfile)
                }
            }
        }
    }
}

@Composable
private fun ProfileBadge(path: String) {
    AssetImage(
        path,
        Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(Color.White)
            .border(2.dp, Color(0xFF17130F), CircleShape),
        ContentScale.Crop,
    )
}

private val DarkHeartFilter = ColorFilter.colorMatrix(ColorMatrix().apply {
    setToSaturation(0f)
    val b = 0.32f
    timesAssign(ColorMatrix(floatArrayOf(b, 0f, 0f, 0f, 0f, 0f, b, 0f, 0f, 0f, 0f, 0f, b, 0f, 0f, 0f, 0f, 0f, 1f, 0f)))
})

@Composable
private fun Hearts(hp: Int, max: Int) {
    val previous = remember { mutableIntStateOf(hp) }
    val shake = remember { Animatable(0f) }
    LaunchedEffect(hp) {
        if (hp < previous.intValue) {
            shake.snapTo(0f)
            shake.animateTo(0f, keyframes {
                durationMillis = 460
                -4f at 60; 4f at 140; -3f at 220; 2f at 300; 0f at 460
            })
        }
        previous.intValue = hp
    }
    Row(
        Modifier.graphicsLayerTranslationX(shake.value),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        repeat(max) { i ->
            Box(Modifier.size(22.dp)) {
                androidx.compose.foundation.Image(
                    painter = coil.compose.rememberAsyncImagePainter(asset(GameArt.heart)),
                    contentDescription = null,
                    colorFilter = DarkHeartFilter,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(0.72f),
                )
                if (hp >= i + 1) {
                    AssetImage(GameArt.heart, Modifier.fillMaxSize())
                }
            }
        }
    }
}

@Composable
private fun ArmorPip(filled: Boolean) {
    androidx.compose.foundation.Image(
        painter = coil.compose.rememberAsyncImagePainter(asset(GameArt.shield)),
        contentDescription = null,
        colorFilter = if (filled) null else ColorFilter.colorMatrix(ColorMatrix().apply {
            setToSaturation(0.2f)
            timesAssign(ColorMatrix(floatArrayOf(.22f, 0f, 0f, 0f, 0f, 0f, .22f, 0f, 0f, 0f, 0f, 0f, .22f, 0f, 0f, 0f, 0f, 0f, 1f, 0f)))
        }),
        modifier = Modifier
            .size(19.dp)
            .alpha(if (filled) 1f else 0.65f),
    )
}

private fun Modifier.graphicsLayerTranslationX(dp: Float) = this.then(
    Modifier.graphicsLayer { translationX = dp * density }
)

private fun Modifier.alpha(a: Float) = this.then(Modifier.graphicsLayer { alpha = a })

// ---------------------------------------------------------------------------
// Quiz form / feedback / result
// ---------------------------------------------------------------------------

@Composable
private fun QuizForm(
    question: Question,
    selected: Int?,
    enabled: Boolean,
    sourceLabel: String,
    potion: GameItem?,
    potionUsed: Boolean,
    canUsePotion: Boolean,
    onSelect: (Int) -> Unit,
    onSubmit: () -> Unit,
    onUsePotion: () -> Unit,
) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Column(
            Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            question.options.forEachIndexed { i, option ->
                QuizOption(
                    text = option,
                    selected = selected == i,
                    enabled = enabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) { onSelect(i) }
            }
        }
        Text(sourceLabel, style = bodyText(11.sp, Color(0xFFFFF1D4)), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GameGoldButton(
                "Submit answer",
                modifier = Modifier
                    .weight(1f, fill = false)
                    .widthIn(max = 240.dp)
                    .fillMaxWidth()
                    .heightIn(min = 44.dp, max = 50.dp),
                enabled = enabled && selected != null,
                onClick = onSubmit,
            )
            if (potion != null || potionUsed) {
                PotionButton(potion, used = potionUsed, enabled = canUsePotion && enabled, onClick = onUsePotion)
            }
        }
    }
}

@Composable
private fun QuizOption(text: String, selected: Boolean, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier
            .then(
                if (selected) Modifier
                    .border(3.dp, Color(0xFFFFBE1A), RoundedCornerShape(13.dp))
                    .padding(5.dp)
                else Modifier.padding(horizontal = 0.dp)
            )
    ) {
        Row(
            Modifier
                .fillMaxSize()
                .clip(shape)
                .background(if (selected) Color(0xFFFFF6D6) else Color(0xFFFFF8E7))
                .border(2.dp, if (selected) Color(0xFFE6A100) else Color(0xFFAD9979), shape)
                .pressable(enabled = enabled, pressedOffset = 0.dp, sound = Sfx.Pop, onClick = onClick)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // radio
            Box(
                Modifier
                    .size(13.dp)
                    .clip(CircleShape)
                    .background(if (selected) Color(0xFFE6A100) else Color.White)
                    .border(1.dp, if (selected) Color(0xFFE6A100) else Color(0xFF767676), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) Box(Modifier.size(5.dp).clip(CircleShape).background(Color.White))
            }
            Text(text, style = bodyText(15.sp, WebColors.ink), lineHeight = 18.sp)
        }
    }
}

@Composable
private fun PotionButton(potion: GameItem?, used: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(48.dp)
            .pressable(enabled = enabled, pressedOffset = 0.dp, pressedScale = 0.96f, sound = null, onClick = onClick)
            .clip(CircleShape)
            .background(Color(0xFFC99B5D))
            .padding(3.dp)
            .clip(CircleShape)
            .background(Brush.radialGradient(listOf(Color(0xFF6A4224), Color(0xFF3B2212))))
            .padding(3.dp),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.foundation.Image(
            painter = coil.compose.rememberAsyncImagePainter(asset(potion?.art ?: GameArt.potion)),
            contentDescription = "Use ${potion?.name ?: "potion"}",
            colorFilter = if (used) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.1f) }) else null,
            modifier = Modifier
                .fillMaxSize()
                .alpha(if (used) 0.55f else 1f),
        )
    }
}

@Composable
private fun FeedbackPanel(feedback: Feedback, attackInProgress: Boolean, onNext: () -> Unit) {
    val q = feedback.question
    Column(
        Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val title = when {
            feedback.correct -> "Correct!"
            feedback.selected == null -> "Time's up!"
            else -> "Not quite"
        }
        val color = if (feedback.correct) Color(0xFF00C932) else Color(0xFFF0182D)
        OutlinedTitle(title, color, wave = feedback.correct)
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(if (feedback.correct) Color(0xFFD9FFD9) else Color(0xFFFFD9D9))
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(q.explanation, style = bodyText(18.sp, WebColors.ink), lineHeight = 24.sp)
        }
        if (!feedback.correct) {
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("Correct Answer: ") }
                    append(q.options[q.answerIndex])
                },
                style = bodyText(18.sp, Color(0xFF075D1D)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFBAFFC7))
                    .border(2.dp, Color(0xFF00B82E), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }
        GameGoldButton(
            "Next",
            modifier = Modifier
                .widthIn(max = 240.dp)
                .fillMaxWidth()
                .heightIn(min = 44.dp, max = 50.dp),
            enabled = !attackInProgress,
            onClick = onNext,
        )
    }
}

/** 48sp Playful Rocket with a 3dp white stroke (paint-order: stroke fill), letters waving if [wave]. */
@Composable
private fun OutlinedTitle(text: String, color: Color, wave: Boolean) {
    val transition = rememberInfiniteTransition(label = "wave")
    val phase by transition.animateFloat(
        0f, 1f, infiniteRepeatable(tween(1100, easing = LinearEasing)), label = "phase",
    )
    Row {
        text.forEachIndexed { i, ch ->
            // Animated value is read inside graphicsLayer (draw phase) so letters don't recompose every frame.
            Box(Modifier.graphicsLayer {
                if (wave) {
                    val local = ((phase - i * 30f / 1100f) % 1f + 1f) % 1f
                    translationY = -kotlin.math.sin(local * Math.PI * 2).toFloat().coerceAtLeast(0f) * 6f * density
                }
            }) {
                Text(
                    ch.toString(),
                    style = gameText(48.sp, Color.White).copy(
                        drawStyle = Stroke(width = with(LocalDensity.current) { 6.dp.toPx() }, join = StrokeJoin.Round)
                    ),
                )
                Text(ch.toString(), style = gameText(48.sp, color))
            }
        }
    }
}

@Composable
private fun ResultPanel(
    correct: Int,
    total: Int,
    defeated: Boolean,
    reward: BattleReward?,
    onRetry: () -> Unit,
    onExit: () -> Unit,
) {
    val grade = gradeFor(correct, total)
    val stamp = remember { Animatable(2.2f) }
    LaunchedEffect(Unit) { stamp.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 300f)) }
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    if (defeated) "Defeated..." else "Chapter cleared!",
                    style = gameText(26.sp, Color(0xFFFFF1D4), textShadow(0.7f)),
                )
                Text("$correct / $total correct", style = bodyText(18.sp, Color(0xFFFFE2A8), FontWeight.ExtraBold))
                if (reward != null && (reward.gold > 0 || reward.gems > 0)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AssetImage(GameArt.coins, Modifier.size(22.dp))
                        Text("+${reward.gold}", style = bodyText(15.sp, Color(0xFFFFF1D4), FontWeight.ExtraBold))
                        AssetImage(GameArt.gems, Modifier.size(22.dp))
                        Text("+${reward.gems}", style = bodyText(15.sp, Color(0xFFFFF1D4), FontWeight.ExtraBold))
                        Text("+${reward.xp} XP", style = bodyText(15.sp, Color(0xFFFFE2A8), FontWeight.ExtraBold))
                    }
                    if (reward.firstClear) {
                        Text("First clear bonus!", style = bodyText(12.sp, Color(0xFFFFD36B), FontWeight.Bold))
                    }
                }
            }
            AssetImage(
                gradeArt(grade),
                Modifier
                    .size(110.dp)
                    .graphicsLayer { scaleX = stamp.value; scaleY = stamp.value },
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GameGoldButton("Retry", Modifier.weight(1f).heightIn(min = 44.dp, max = 50.dp), fontSize = 18.sp, onClick = onRetry)
            GameGoldButton("Back to map", Modifier.weight(1f).heightIn(min = 44.dp, max = 50.dp), fontSize = 18.sp, onClick = onExit)
        }
    }
}

// ---------------------------------------------------------------------------
// Pause menu (.battle-pause-card)
// ---------------------------------------------------------------------------

@Composable
private fun PauseMenu(onResume: () -> Unit, onRestart: () -> Unit, onExit: () -> Unit) {
    Dialog(onDismissRequest = onResume) {
        val shape = RoundedCornerShape(14.dp)
        Column(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Color(0xFFDBA864))
                .padding(4.dp)
                .background(Color(0xFF61391F), RoundedCornerShape(10.dp))
                .padding(3.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF926136), Color(0xFFA77342), Color(0xFF926136), Color(0xFFA77342)),
                    ),
                    RoundedCornerShape(8.dp),
                )
                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TitlePill("Paused", 28.sp)
            GameGoldButton("RESUME", Modifier.fillMaxWidth().heightIn(min = 60.dp), fontSize = 28.sp, onClick = onResume)
            GameGoldButton("RESTART", Modifier.fillMaxWidth().heightIn(min = 60.dp), fontSize = 28.sp, onClick = onRestart)
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .pressable(onClick = onExit)
                    .clip(RoundedCornerShape(14.dp, 14.dp, 20.dp, 14.dp))
                    .background(Color(0xFF76241E))
                    .padding(start = 2.dp, end = 2.dp, top = 2.dp, bottom = 5.dp)
                    .background(Color(0xFFB9322C), RoundedCornerShape(12.dp, 12.dp, 16.dp, 12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text("EXIT BATTLE", style = gameText(28.sp, Color(0xFFFFF8E7)))
            }
        }
    }
}
