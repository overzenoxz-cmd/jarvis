package com.jarvis.assistant

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat

class SettingsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        val accessKey = findViewById<EditText>(R.id.setAccessKey)
        val oldPassword = findViewById<EditText>(R.id.setOldPassword)
        val password = findViewById<EditText>(R.id.setPassword)
        val password2 = findViewById<EditText>(R.id.setPassword2)
        val swLock = findViewById<SwitchCompat>(R.id.swLockUi)
        val swBio = findViewById<SwitchCompat>(R.id.swBiometric)

        accessKey.setText(Prefs.accessKey(this))
        swLock.isChecked = Prefs.lockUiEnabled(this)
        swBio.isChecked = Prefs.biometricEnabled(this)

        findViewById<Button>(R.id.btnOverlay).setOnClickListener {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        }
        findViewById<Button>(R.id.btnAccessibility).setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        findViewById<Button>(R.id.btnSave).setOnClickListener {
            val newPw = password.text.toString()
            if (newPw.isNotEmpty()) {
                if (SecurityManager.hasPassword(this) &&
                    !SecurityManager.verifyPassword(this, oldPassword.text.toString())
                ) {
                    toast(getString(R.string.old_password_wrong))
                    return@setOnClickListener
                }
                if (newPw.length < 6) {
                    toast(getString(R.string.password_short))
                    return@setOnClickListener
                }
                if (newPw != password2.text.toString()) {
                    toast(getString(R.string.password_mismatch))
                    return@setOnClickListener
                }
                SecurityManager.setPassword(this, newPw)
            }
            if (swLock.isChecked && !SecurityManager.hasPassword(this)) {
                swLock.isChecked = false
                toast(getString(R.string.set_password_first))
                return@setOnClickListener
            }
            Prefs.setAccessKey(this, accessKey.text.toString())
            Prefs.setLockUiEnabled(this, swLock.isChecked)
            Prefs.setBiometricEnabled(this, swBio.isChecked)
            toast(getString(R.string.settings_saved))
            finish()
        }
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()
}
