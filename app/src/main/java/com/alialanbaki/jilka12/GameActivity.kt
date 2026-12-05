package com.alialanbaki.jilka12

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import com.alialanbaki.jilka12.databinding.ActivityGameBinding

class GameActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_MODE = "mode"
        const val EXTRA_DIFFICULTY = "difficulty"
        const val EXTRA_LAN_ROLE = "lan_role"

        const val MODE_VS_AI = 1
        const val MODE_TWO_PLAYERS = 2
        const val MODE_WIFI_LAN = 3
    }

    private lateinit var binding: ActivityGameBinding
    private lateinit var soundManager: SoundFeedbackManager
    private val engine = JilkaGameEngine()
    private val aiHandler = Handler(Looper.getMainLooper())

    private var gameMode = MODE_VS_AI
    private var difficulty = 2
    private var lanRole = 1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGameBinding.inflate(layoutInflater)
        setContentView(binding.root)

        soundManager = SoundFeedbackManager(this)
        gameMode = intent.getIntExtra(EXTRA_MODE, MODE_VS_AI)
        difficulty = intent.getIntExtra(EXTRA_DIFFICULTY, 2)
        lanRole = intent.getIntExtra(EXTRA_LAN_ROLE, 1)

        if (gameMode == MODE_WIFI_LAN) {
            LanMatchManager.onRemoteTapReceived = { remoteIdx ->
                runOnUiThread {
                    val remotePlayer = if (lanRole == 1) 2 else 1
                    val (acted, tag) = engine.tapNode(remoteIdx, remotePlayer)
                    if (acted) {
                        handleSoundAndRefresh(tag)
                    }
                }
            }
            LanMatchManager.onRemoteResetReceived = {
                runOnUiThread {
                    engine.reset()
                    refreshUi()
                }
            }
            LanMatchManager.onPeerDisconnected = {
                runOnUiThread {
                    binding.tvTurnStatus.text = "انقطع الاتصال بالخصم على الشبكة."
                }
            }
        }

        binding.jilkaBoardView.onNodeTapped = { index ->
            val snap = engine.snapshot()
            if (snap.phase == TurnPhase.GAME_OVER) return@onNodeTapped

            if (gameMode == MODE_VS_AI && snap.currentPlayer == 2) {
                return@onNodeTapped
            }
            if (gameMode == MODE_WIFI_LAN && snap.currentPlayer != lanRole) {
                return@onNodeTapped
            }

            val (acted, tag) = engine.tapNode(index, snap.currentPlayer)
            if (acted) {
                if (gameMode == MODE_WIFI_LAN) {
                    LanMatchManager.sendTap(index)
                }
                handleSoundAndRefresh(tag)
            }
        }

        binding.btnRestartGame.setOnClickListener {
            aiHandler.removeCallbacksAndMessages(null)
            engine.reset()
            if (gameMode == MODE_WIFI_LAN) {
                LanMatchManager.sendReset()
            }
            refreshUi()
        }

        binding.btnGameMenu.setOnClickListener {
            aiHandler.removeCallbacksAndMessages(null)
            if (gameMode == MODE_WIFI_LAN) {
                LanMatchManager.closeAll()
            }
            finish()
        }

        refreshUi()
    }

    private fun handleSoundAndRefresh(eventTag: String) {
        when (eventTag) {
            "place", "move" -> soundManager.playPlace()
            "mill" -> soundManager.playMill()
            "capture", "win" -> soundManager.playCapture()
        }
        val triggerMill = (eventTag == "mill" || eventTag == "capture")
        val triggerCapture = (eventTag == "capture")
        refreshUi(triggerMill = triggerMill, triggerCapture = triggerCapture)
    }

    private fun refreshUi(triggerMill: Boolean = false, triggerCapture: Boolean = false) {
        val snap = engine.snapshot()
        val p1Label = if (gameMode == MODE_VS_AI) "أنت (أحمر)" else if (gameMode == MODE_WIFI_LAN && lanRole == 1) "أنت (أحمر)" else "الأحمر"
        val p2Label = if (gameMode == MODE_VS_AI) "الجهاز (أزرق)" else if (gameMode == MODE_WIFI_LAN && lanRole == 2) "أنت (أزرق)" else "الأزرق"

        binding.tvP1Stats.text = "$p1Label: باليد ${snap.hand[1]} | على الرقعة ${snap.boardCount(1)}"
        binding.tvP2Stats.text = "$p2Label: باليد ${snap.hand[2]} | على الرقعة ${snap.boardCount(2)}"
        binding.tvTurnStatus.text = snap.statusText

        binding.jilkaBoardView.renderState(snap, triggerMill = triggerMill, triggerCapture = triggerCapture)

        if (gameMode == MODE_VS_AI && snap.phase != TurnPhase.GAME_OVER && snap.currentPlayer == 2) {
            aiHandler.removeCallbacksAndMessages(null)
            aiHandler.postDelayed({
                val aiIdx = engine.computeAiMove(2, difficulty)
                if (aiIdx != null) {
                    val (acted, tag) = engine.tapNode(aiIdx, 2)
                    if (acted) {
                        handleSoundAndRefresh(tag)
                    }
                }
            }, 420L)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        aiHandler.removeCallbacksAndMessages(null)
    }
}
