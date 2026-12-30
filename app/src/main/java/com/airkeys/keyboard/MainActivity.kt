package com.airkeys.keyboard

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.LinearLayout
import android.widget.RadioGroup
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.airkeys.keyboard.data.EmojiRepository
import com.airkeys.keyboard.util.PrefsManager
import com.google.android.material.switchmaterial.SwitchMaterial

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: PrefsManager
    private lateinit var badgeEnable: TextView
    private lateinit var badgeSelect: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        prefs = PrefsManager(this)

        val container = findViewById<LinearLayout>(R.id.mainContainer)
        ViewCompat.setOnApplyWindowInsetsListener(container) { v, insets ->
            val sysBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(v.paddingLeft, sysBars.top + dp(16), v.paddingRight, sysBars.bottom + dp(24))
            insets
        }

        badgeEnable = findViewById(R.id.badgeEnable)
        badgeSelect = findViewById(R.id.badgeSelect)

        findViewById<View>(R.id.rowEnable).setOnClickListener {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }

        findViewById<View>(R.id.rowSelect).setOnClickListener {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.showInputMethodPicker()
        }

        // Theme picker
        val themeGroup = findViewById<RadioGroup>(R.id.themeGroup)
        when (prefs.themeMode) {
            PrefsManager.THEME_LIGHT -> themeGroup.check(R.id.themeLight)
            PrefsManager.THEME_DARK -> themeGroup.check(R.id.themeDark)
            else -> themeGroup.check(R.id.themeAuto)
        }
        themeGroup.setOnCheckedChangeListener { _, checkedId ->
            prefs.themeMode = when (checkedId) {
                R.id.themeLight -> PrefsManager.THEME_LIGHT
                R.id.themeDark -> PrefsManager.THEME_DARK
                else -> PrefsManager.THEME_AUTO
            }
        }

        // Height slider
        val heightSeekBar = findViewById<SeekBar>(R.id.heightSeekBar)
        val heightLabel = findViewById<TextView>(R.id.heightValueLabel)
        fun updateHeightLabel(level: Int) {
            heightLabel.setText(
                when (level) {
                    0 -> R.string.height_compact
                    2 -> R.string.height_tall
                    else -> R.string.height_normal
                }
            )
        }
        heightSeekBar.progress = prefs.heightLevel
        updateHeightLabel(prefs.heightLevel)
        heightSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) prefs.heightLevel = progress
                updateHeightLabel(progress)
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        // Switches
        val switchEmojiStrip = findViewById<SwitchMaterial>(R.id.switchEmojiStrip)
        switchEmojiStrip.isChecked = prefs.showEmojiStrip
        switchEmojiStrip.setOnCheckedChangeListener { _, checked -> prefs.showEmojiStrip = checked }

        val switchHaptics = findViewById<SwitchMaterial>(R.id.switchHaptics)
        val hapticContainer = findViewById<View>(R.id.hapticStrengthContainer)
        val hapticSeek = findViewById<SeekBar>(R.id.hapticSeekBar)
        switchHaptics.isChecked = prefs.hapticsEnabled
        hapticContainer.visibility = if (prefs.hapticsEnabled) View.VISIBLE else View.GONE
        hapticSeek.progress = prefs.hapticStrength

        switchHaptics.setOnCheckedChangeListener { _, checked ->
            prefs.hapticsEnabled = checked
            hapticContainer.visibility = if (checked) View.VISIBLE else View.GONE
        }
        hapticSeek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) prefs.hapticStrength = progress
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        val switchSounds = findViewById<SwitchMaterial>(R.id.switchSounds)
        switchSounds.isChecked = prefs.soundsEnabled
        switchSounds.setOnCheckedChangeListener { _, checked -> prefs.soundsEnabled = checked }

        val switchPopups = findViewById<SwitchMaterial>(R.id.switchPopups)
        switchPopups.isChecked = prefs.popupsEnabled
        switchPopups.setOnCheckedChangeListener { _, checked -> prefs.popupsEnabled = checked }

        val switchAutoCaps = findViewById<SwitchMaterial>(R.id.switchAutoCaps)
        switchAutoCaps.isChecked = prefs.autoCapsEnabled
        switchAutoCaps.setOnCheckedChangeListener { _, checked -> prefs.autoCapsEnabled = checked }

        val switchDoubleSpace = findViewById<SwitchMaterial>(R.id.switchDoubleSpace)
        switchDoubleSpace.isChecked = prefs.doubleSpacePeriodEnabled
        switchDoubleSpace.setOnCheckedChangeListener { _, checked -> prefs.doubleSpacePeriodEnabled = checked }

        findViewById<View>(R.id.btnResetEmojis).setOnClickListener {
            EmojiRepository.resetRecents(this)
            Toast.makeText(this, R.string.recents_cleared, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onResume() {
        super.onResume()
        updateImeStatusBadges()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) updateImeStatusBadges()
    }

    private fun updateImeStatusBadges() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        val isEnabled = imm?.enabledInputMethodList?.any { it.packageName == packageName } == true
        val currentDefault = Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD).orEmpty()
        val isSelected = currentDefault.contains(packageName)

        badgeEnable.setText(if (isEnabled) R.string.status_done else R.string.status_pending)
        badgeEnable.setBackgroundResource(
            if (isEnabled) R.drawable.bg_status_badge_done else R.drawable.bg_status_badge_pending
        )

        badgeSelect.setText(if (isSelected) R.string.status_done else R.string.status_pending)
        badgeSelect.setBackgroundResource(
            if (isSelected) R.drawable.bg_status_badge_done else R.drawable.bg_status_badge_pending
        )
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
