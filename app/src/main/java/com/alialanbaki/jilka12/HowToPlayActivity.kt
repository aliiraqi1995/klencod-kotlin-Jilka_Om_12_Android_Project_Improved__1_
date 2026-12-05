package com.alialanbaki.jilka12

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.alialanbaki.jilka12.databinding.ActivityHowToPlayBinding

class HowToPlayActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHowToPlayBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHowToPlayBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val rulesText = """
            قوانين لعبة الچلكة أم ١٢:

            ١. الرقعة والأحجار:
            • تتكون الرقعة من ٣ مربعات متداخلة تحتوي على ٢٤ نقطة تقاطع.
            • يمتلك كل لاعب (الأحمر والأزرق) ١٢ حجراً في بداية الجولة.

            ٢. مرحلة الإنزال:
            • يتناوب اللاعبون على إنزال حجر واحد في كل دور على أي نقطة فارغة.
            • إذا رصّ اللاعب ٣ أحجار على خط مستقيم واحد (چلكة):
              - إذا كان لدى الخصم أحجار في يده: يُقصى حجر من يد الخصم تلقائياً، ويكمل اللاعب دوره!
              - إذا نفدت أحجار الخصم من يده: يختار اللاعب حجراً من أحجار الخصم على الرقعة لإزالته.

            ٣. مرحلة التحريك:
            • بعد نفاد الأحجار من اليد، يحرك اللاعب حجراً من أحجاره إلى نقطة مجاورة فارغة.
            • عند تكوين خط من ٣ أحجار (چلكة)، يزيل اللاعب حجراً من أحجار الخصم على الرقعة.

            ٤. قاعدة الحصر ومرحلة الطيران (٣ حجرات):
            • إذا حوصر الخصم ولم تعد لديه أي نقلة متاحة، يستمر اللاعب باللعب حتى يفتح له طريقاً أو يفوز.
            • عندما يتبقى لدى اللاعب ٣ أحجار فقط، يحق له «الطيران» والانتقال إلى أي نقطة فارغة على الرقعة (دون رصّ صف جديد أثناء الطيران).

            ٥. شروط الفوز:
            • يفوز اللاعب إذا أقصى أحجار خصمه ليصبح عددها أقل من ٣ أحجار.
        """.trimIndent()

        binding.tvRulesBody.text = rulesText

        binding.btnBackFromRules.setOnClickListener {
            finish()
        }
    }
}
