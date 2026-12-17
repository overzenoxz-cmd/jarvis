package com.jarvis.assistant

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var statusText: TextView
    private lateinit var toggleButton: Button
    private lateinit var appList: ListView
    private var apps: MutableList<AppEntry> = mutableListOf()

    private val lockLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode != RESULT_OK) finish()
        }

    private val permLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
            if (granted[Manifest.permission.RECORD_AUDIO] == true) startJarvis()
            else toast(getString(R.string.perm_needed))
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        statusText = findViewById(R.id.statusText)
        toggleButton = findViewById(R.id.toggleButton)
        appList = findViewById(R.id.appList)

        toggleButton.setOnClickListener {
            if (JarvisService.running) {
                stopService(Intent(this, JarvisService::class.java))
                toggleButton.postDelayed({ refresh() }, 300)
            } else {
                ensurePermissionsThenStart()
            }
        }
        findViewById<Button>(R.id.addAppButton).setOnClickListener { showAppPicker() }
        findViewById<Button>(R.id.settingsButton).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        appList.setOnItemClickListener { _, _, pos, _ ->
            val e = apps[pos]
            val lockLabel = if (e.locked) getString(R.string.unprotect) else getString(R.string.protect)
            AlertDialog.Builder(this)
                .setTitle(e.label)
                .setItems(arrayOf(lockLabel, getString(R.string.delete))) { _, which ->
                    if (which == 0) {
                        if (!e.locked && !SecurityManager.hasPassword(this)) {
                            toast(getString(R.string.set_password_first))
                            return@setItems
                        }
                        apps[pos] = e.copy(locked = !e.locked)
                    } else {
                        apps.removeAt(pos)
                    }
                    Prefs.saveApps(this, apps)
                    refresh()
                }
                .show()
        }
    }

    override fun onResume() {
        super.onResume()
        if (Prefs.lockUiEnabled(this) && SecurityManager.hasPassword(this) && !Session.isUnlocked()) {
            lockLauncher.launch(Intent(this, LockActivity::class.java))
        }
        refresh()
    }

    private fun refresh() {
        apps = Prefs.apps(this)
        appList.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_list_item_1,
            apps.map { (if (it.locked) "🔒 " else "") + it.label }
        )
        val on = JarvisService.running
        statusText.text = getString(if (on) R.string.status_on else R.string.status_off)
        toggleButton.text = getString(if (on) R.string.stop_jarvis else R.string.start_jarvis)
    }

    private fun ensurePermissionsThenStart() {
        val needed = mutableListOf<String>()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.RECORD_AUDIO)
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            needed.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (needed.isEmpty()) startJarvis() else permLauncher.launch(needed.toTypedArray())
    }

    private fun startJarvis() {
        if (Prefs.accessKey(this).isBlank()) {
            toast(getString(R.string.access_key_needed))
            startActivity(Intent(this, SettingsActivity::class.java))
            return
        }
        if (!Settings.canDrawOverlays(this)) {
            toast(getString(R.string.overlay_needed))
            startActivity(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
            )
            return
        }
        ContextCompat.startForegroundService(this, Intent(this, JarvisService::class.java))
        toggleButton.postDelayed({ refresh() }, 500)
    }

    private fun showAppPicker() {
        val pm = packageManager
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val installed = pm.queryIntentActivities(launcher, 0)
            .map { AppEntry(it.loadLabel(pm).toString(), it.activityInfo.packageName, false) }
            .filter { it.pkg != packageName }
            .distinctBy { it.pkg }
            .sortedBy { it.label.lowercase() }
        val names = installed.map { it.label }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle(R.string.pick_app)
            .setItems(names) { _, i ->
                val e = installed[i]
                if (apps.none { it.pkg == e.pkg }) {
                    apps.add(e)
                    Prefs.saveApps(this, apps)
                    refresh()
                }
            }
            .show()
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()
}
