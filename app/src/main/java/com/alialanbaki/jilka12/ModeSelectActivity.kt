package com.alialanbaki.jilka12

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.alialanbaki.jilka12.databinding.ActivityModeSelectBinding

class ModeSelectActivity : AppCompatActivity() {

    private lateinit var binding: ActivityModeSelectBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityModeSelectBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnStartVsAi.setOnClickListener {
            val difficulty = when {
                binding.rbEasy.isChecked -> 1
                binding.rbHard.isChecked -> 3
                else -> 2
            }
            val intent = Intent(this, GameActivity::class.java).apply {
                putExtra(GameActivity.EXTRA_MODE, GameActivity.MODE_VS_AI)
                putExtra(GameActivity.EXTRA_DIFFICULTY, difficulty)
            }
            startActivity(intent)
        }

        binding.cardTwoPlayers.setOnClickListener {
            val intent = Intent(this, GameActivity::class.java).apply {
                putExtra(GameActivity.EXTRA_MODE, GameActivity.MODE_TWO_PLAYERS)
            }
            startActivity(intent)
        }

        binding.cardWifiLan.setOnClickListener {
            startActivity(Intent(this, LanLobbyActivity::class.java))
        }

        binding.btnBackFromMode.setOnClickListener {
            finish()
        }
    }
}
