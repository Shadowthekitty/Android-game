package com.example.snakegame

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.View
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var gameView: SnakeGameView
    private lateinit var tvScore: TextView
    private lateinit var tvHighScore: TextView
    private lateinit var tvStatus: TextView
    private lateinit var btnPlay: View
    private lateinit var btnUp: ImageButton
    private lateinit var btnDown: ImageButton
    private lateinit var btnLeft: ImageButton
    private lateinit var btnRight: ImageButton

    private val vibrator: Vibrator by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        gameView = findViewById(R.id.gameView)
        tvScore = findViewById(R.id.tvScore)
        tvHighScore = findViewById(R.id.tvHighScore)
        tvStatus = findViewById(R.id.tvStatus)
        btnPlay = findViewById(R.id.btnPlay)
        btnUp = findViewById(R.id.btnUp)
        btnDown = findViewById(R.id.btnDown)
        btnLeft = findViewById(R.id.btnLeft)
        btnRight = findViewById(R.id.btnRight)

        setupGameCallbacks()
        setupControls()
    }

    private fun setupGameCallbacks() {
        gameView.onScoreChanged = { score, highScore ->
            runOnUiThread {
                tvScore.text = score.toString()
                tvHighScore.text = highScore.toString()
                if (score > 0) vibrateEat()
            }
        }

        gameView.onGameOver = {
            runOnUiThread {
                tvStatus.text = "Game Over"
                btnPlay.visibility = View.VISIBLE
                (btnPlay as? TextView)?.text = "Play Again"
                vibrateGameOver()
            }
        }

        gameView.onGameStarted = {
            runOnUiThread {
                tvStatus.text = "Score"
                btnPlay.visibility = View.GONE
            }
        }
    }

    private fun setupControls() {
        btnPlay.setOnClickListener {
            vibrateButton()
            gameView.startGame()
        }

        btnUp.setOnClickListener {
            vibrateButton()
            gameView.setDirection(Direction.UP)
        }
        btnDown.setOnClickListener {
            vibrateButton()
            gameView.setDirection(Direction.DOWN)
        }
        btnLeft.setOnClickListener {
            vibrateButton()
            gameView.setDirection(Direction.LEFT)
        }
        btnRight.setOnClickListener {
            vibrateButton()
            gameView.setDirection(Direction.RIGHT)
        }
    }

    private fun vibrateButton() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(30)
        }
    }

    private fun vibrateEat() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(60)
        }
    }

    private fun vibrateGameOver() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(
                VibrationEffect.createWaveform(
                    longArrayOf(0, 150, 100, 150, 100, 300),
                    intArrayOf(0, 255, 0, 255, 0, 200),
                    -1
                )
            )
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(longArrayOf(0, 150, 100, 150, 100, 300), -1)
        }
    }

    override fun onPause() {
        super.onPause()
        gameView.pauseGame()
    }

    override fun onResume() {
        super.onResume()
        gameView.resumeGame()
    }

    override fun onDestroy() {
        super.onDestroy()
        gameView.stopGame()
    }
}
