package com.alialanbaki.jilka12

import android.content.Context
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.alialanbaki.jilka12.databinding.ActivitySettingsBinding

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val prefs = getSharedPreferences("jilka_prefs", Context.MODE_PRIVATE)
        binding.switchSound.isChecked = prefs.getBoolean("sound_enabled", true)
        binding.switchVibration.isChecked = prefs.getBoolean("vibration_enabled", true)

        binding.btnBackFromSettings.setOnClickListener {
            prefs.edit()
                .putBoolean("sound_enabled", binding.switchSound.isChecked)
                .putBoolean("vibration_enabled", binding.switchVibration.isChecked)
                .apply()
            finish()
        }
    }
}
