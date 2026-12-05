package com.alialanbaki.jilka12

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.alialanbaki.jilka12.databinding.ActivityAboutBinding

class AboutActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAboutBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAboutBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBackFromAbout.setOnClickListener {
            finish()
        }
    }
}
