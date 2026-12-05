package com.alialanbaki.jilka12

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.alialanbaki.jilka12.databinding.ActivityLanLobbyBinding

class LanLobbyActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLanLobbyBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLanLobbyBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val ip = LanMatchManager.getLocalIpv4Address() ?: "غير متصل بشبكة محلية"
        binding.tvLocalIpInfo.text = "عنوان IP جهازك على الشبكة: $ip"

        LanMatchManager.onPeerConnected = { role ->
            runOnUiThread {
                val intent = Intent(this, GameActivity::class.java).apply {
                    putExtra(GameActivity.EXTRA_MODE, GameActivity.MODE_WIFI_LAN)
                    putExtra(GameActivity.EXTRA_LAN_ROLE, role)
                }
                startActivity(intent)
                finish()
            }
        }

        binding.btnHostRoom.setOnClickListener {
            LanMatchManager.hostRoomWithBeacon { status ->
                runOnUiThread { binding.tvLanStatus.text = status }
            }
        }

        binding.btnScanPeers.setOnClickListener {
            binding.tvLanStatus.text = "جاري البحث عن غرف في الشبكة..."
            LanMatchManager.discoverPeers { peers ->
                runOnUiThread {
                    if (peers.isEmpty()) {
                        binding.tvDiscoveredPeers.text = "لم يتم العثور على أجهزة بعد. يمكنك إدخال IP يدوياً."
                    } else {
                        binding.tvDiscoveredPeers.text = "الأجهزة المكتشفة: ${peers.joinToString(" ، ")}"
                        binding.etHostIp.setText(peers.first())
                    }
                    binding.tvLanStatus.text = "انتهى البحث."
                }
            }
        }

        binding.btnConnectIp.setOnClickListener {
            val targetIp = binding.etHostIp.text.toString().trim()
            if (targetIp.isEmpty()) {
                binding.tvLanStatus.text = "يرجى إدخال عنوان IP أولاً."
                return@setOnClickListener
            }
            LanMatchManager.connectToHost(targetIp) { status ->
                runOnUiThread { binding.tvLanStatus.text = status }
            }
        }

        binding.btnBackFromLan.setOnClickListener {
            LanMatchManager.closeAll()
            finish()
        }
    }
}
