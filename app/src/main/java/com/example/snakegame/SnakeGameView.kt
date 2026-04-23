package com.example.snakegame

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import java.util.LinkedList

enum class Direction { UP, DOWN, LEFT, RIGHT }

data class Point(val x: Int, val y: Int)

class SnakeGameView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    companion object {
        const val GRID_SIZE = 20
        const val TICK_MS = 150L
    }

    // Game state
    private val snake = LinkedList<Point>()
    private var food = Point(0, 0)
    private var direction = Direction.RIGHT
    private var pendingDirection = Direction.RIGHT
    private var score = 0
    private var highScore = 0
    private var isGameOver = false
    private var isRunning = false
    private var isPaused = false

    // Callbacks
    var onScoreChanged: ((score: Int, highScore: Int) -> Unit)? = null
    var onGameOver: (() -> Unit)? = null
    var onGameStarted: (() -> Unit)? = null

    // Drawing
    private val snakeHeadPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#4CAF50")
    }
    private val snakeBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#66BB6A")
    }
    private val snakeOutlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#2E7D32")
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }
    private val foodPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#F44336")
    }
    private val foodGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FFCDD2")
    }
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#1A1A2E")
    }
    private val gridLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#16213E")
        style = Paint.Style.STROKE
        strokeWidth = 1f
    }
    private val gameOverPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#CC000000")
    }
    private val gameOverTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        textSize = 72f
        isFakeBoldText = true
    }
    private val subTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#B0BEC5")
        textAlign = Paint.Align.CENTER
        textSize = 40f
    }

    private var cellSize = 0f
    private var offsetX = 0f
    private var offsetY = 0f
    private val rect = RectF()

    private val gameThread = object : Runnable {
        override fun run() {
            if (isRunning && !isPaused && !isGameOver) {
                tick()
            }
            if (isRunning) {
                postDelayed(this, TICK_MS)
            }
        }
    }

    init {
        initGame()
    }

    private fun initGame() {
        snake.clear()
        snake.addFirst(Point(GRID_SIZE / 2, GRID_SIZE / 2))
        snake.addFirst(Point(GRID_SIZE / 2 + 1, GRID_SIZE / 2))
        snake.addFirst(Point(GRID_SIZE / 2 + 2, GRID_SIZE / 2))
        direction = Direction.RIGHT
        pendingDirection = Direction.RIGHT
        score = 0
        isGameOver = false
        spawnFood()
    }

    fun startGame() {
        initGame()
        isRunning = true
        isPaused = false
        removeCallbacks(gameThread)
        postDelayed(gameThread, TICK_MS)
        onGameStarted?.invoke()
        onScoreChanged?.invoke(score, highScore)
        invalidate()
    }

    fun pauseGame() {
        isPaused = true
    }

    fun resumeGame() {
        isPaused = false
    }

    fun stopGame() {
        isRunning = false
        removeCallbacks(gameThread)
    }

    fun setDirection(dir: Direction) {
        val blocked = when (dir) {
            Direction.UP -> direction == Direction.DOWN
            Direction.DOWN -> direction == Direction.UP
            Direction.LEFT -> direction == Direction.RIGHT
            Direction.RIGHT -> direction == Direction.LEFT
        }
        if (!blocked) {
            pendingDirection = dir
        }
    }

    fun isGameOver() = isGameOver
    fun getScore() = score

    private fun tick() {
        direction = pendingDirection
        val head = snake.first
        val next = when (direction) {
            Direction.UP -> Point(head.x, head.y - 1)
            Direction.DOWN -> Point(head.x, head.y + 1)
            Direction.LEFT -> Point(head.x - 1, head.y)
            Direction.RIGHT -> Point(head.x + 1, head.y)
        }

        // Wall collision
        if (next.x < 0 || next.x >= GRID_SIZE || next.y < 0 || next.y >= GRID_SIZE) {
            triggerGameOver()
            return
        }

        // Self collision (skip tail since it'll move)
        if (snake.dropLast(1).contains(next)) {
            triggerGameOver()
            return
        }

        snake.addFirst(next)

        if (next == food) {
            score++
            if (score > highScore) highScore = score
            onScoreChanged?.invoke(score, highScore)
            spawnFood()
        } else {
            snake.removeLast()
        }

        invalidate()
    }

    private fun triggerGameOver() {
        isGameOver = true
        isRunning = false
        invalidate()
        onGameOver?.invoke()
    }

    private fun spawnFood() {
        val free = mutableListOf<Point>()
        for (x in 0 until GRID_SIZE) {
            for (y in 0 until GRID_SIZE) {
                val p = Point(x, y)
                if (!snake.contains(p)) free.add(p)
            }
        }
        food = if (free.isNotEmpty()) free.random() else Point(0, 0)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        val size = minOf(w, h).toFloat()
        cellSize = size / GRID_SIZE
        offsetX = (w - size) / 2f
        offsetY = (h - size) / 2f
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        // Background
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), gridPaint)

        // Grid lines
        for (i in 0..GRID_SIZE) {
            val x = offsetX + i * cellSize
            val y = offsetY + i * cellSize
            canvas.drawLine(x, offsetY, x, offsetY + GRID_SIZE * cellSize, gridLinePaint)
            canvas.drawLine(offsetX, y, offsetX + GRID_SIZE * cellSize, y, gridLinePaint)
        }

        // Food glow
        val fx = offsetX + food.x * cellSize
        val fy = offsetY + food.y * cellSize
        rect.set(fx - 4f, fy - 4f, fx + cellSize + 4f, fy + cellSize + 4f)
        canvas.drawRoundRect(rect, cellSize / 2, cellSize / 2, foodGlowPaint)

        // Food
        rect.set(fx + 3f, fy + 3f, fx + cellSize - 3f, fy + cellSize - 3f)
        canvas.drawRoundRect(rect, cellSize / 3, cellSize / 3, foodPaint)

        // Snake
        snake.forEachIndexed { index, point ->
            val px = offsetX + point.x * cellSize
            val py = offsetY + point.y * cellSize
            val paint = if (index == 0) snakeHeadPaint else snakeBodyPaint
            val radius = if (index == 0) cellSize / 2.5f else cellSize / 3f
            rect.set(px + 2f, py + 2f, px + cellSize - 2f, py + cellSize - 2f)
            canvas.drawRoundRect(rect, radius, radius, paint)
            canvas.drawRoundRect(rect, radius, radius, snakeOutlinePaint)
        }

        // Eyes on head
        if (snake.isNotEmpty()) {
            val head = snake.first
            val hx = offsetX + head.x * cellSize
            val hy = offsetY + head.y * cellSize
            val eyePaint = Paint().apply { color = Color.WHITE }
            val pupilPaint = Paint().apply { color = Color.BLACK }
            val eyeR = cellSize * 0.1f
            val pupilR = cellSize * 0.06f
            val (e1x, e1y, e2x, e2y) = when (direction) {
                Direction.RIGHT -> floatArrayOf(
                    hx + cellSize * 0.7f, hy + cellSize * 0.25f,
                    hx + cellSize * 0.7f, hy + cellSize * 0.75f
                )
                Direction.LEFT -> floatArrayOf(
                    hx + cellSize * 0.3f, hy + cellSize * 0.25f,
                    hx + cellSize * 0.3f, hy + cellSize * 0.75f
                )
                Direction.UP -> floatArrayOf(
                    hx + cellSize * 0.25f, hy + cellSize * 0.3f,
                    hx + cellSize * 0.75f, hy + cellSize * 0.3f
                )
                Direction.DOWN -> floatArrayOf(
                    hx + cellSize * 0.25f, hy + cellSize * 0.7f,
                    hx + cellSize * 0.75f, hy + cellSize * 0.7f
                )
            }
            canvas.drawCircle(e1x, e1y, eyeR, eyePaint)
            canvas.drawCircle(e1x, e1y, pupilR, pupilPaint)
            canvas.drawCircle(e2x, e2y, eyeR, eyePaint)
            canvas.drawCircle(e2x, e2y, pupilR, pupilPaint)
        }

        // Game over overlay
        if (isGameOver) {
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), gameOverPaint)
            val cx = width / 2f
            val cy = height / 2f
            canvas.drawText("GAME OVER", cx, cy - 40f, gameOverTextPaint)
            canvas.drawText("Score: $score", cx, cy + 30f, subTextPaint)
            canvas.drawText("Tap Play to restart", cx, cy + 90f, subTextPaint)
        }
    }
}

// Extension to destructure FloatArray into 4 components
private operator fun FloatArray.component1() = this[0]
private operator fun FloatArray.component2() = this[1]
private operator fun FloatArray.component3() = this[2]
private operator fun FloatArray.component4() = this[3]
