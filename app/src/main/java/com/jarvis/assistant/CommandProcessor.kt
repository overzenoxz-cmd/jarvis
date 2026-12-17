package com.jarvis.assistant

import android.content.Context
import android.content.Intent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Mengubah teks perintah suara menjadi aksi, lalu mengembalikan kalimat balasan untuk diucapkan. */
object CommandProcessor {

    private val openWords = listOf("buka", "open", "jalankan")
    private val closeWords = listOf("tutup", "close")

    fun handle(ctx: Context, raw: String): String {
        var text = raw.lowercase(Locale.getDefault()).trim()
        text = text.removePrefix("jarvis").trim().trimStart(',', ' ')

        for (w in openWords) {
            if (text.startsWith("$w ")) return open(ctx, text.removePrefix("$w ").trim())
        }
        for (w in closeWords) {
            if (text.startsWith("$w ")) return close(ctx, text.removePrefix("$w ").trim())
        }

        return when {
            text.isBlank() -> "Saya mendengarkan."
            text.contains("jam berapa") || text.contains("what time") ->
                "Sekarang pukul " + SimpleDateFormat("HH.mm", Locale("id", "ID")).format(Date())
            text.contains("terima kasih") || text.contains("thank") -> "Sama-sama."
            else -> "Maaf, saya belum mengerti perintah itu."
        }
    }

    private fun findApp(ctx: Context, name: String): AppEntry? {
        val n = name.lowercase().trim()
        if (n.isEmpty()) return null
        val apps = Prefs.apps(ctx)
        return apps.firstOrNull { it.label.lowercase() == n }
            ?: apps.firstOrNull { it.label.lowercase().contains(n) || n.contains(it.label.lowercase()) }
    }

    private fun open(ctx: Context, name: String): String {
        val app = findApp(ctx, name) ?: return "Aplikasi $name belum ada di daftar saya."
        val needVerify = app.locked && SecurityManager.hasPassword(ctx)
        val intent: Intent? = if (needVerify) {
            Intent(ctx, LockActivity::class.java).putExtra(LockActivity.EXTRA_TARGET, app.pkg)
        } else {
            ctx.packageManager.getLaunchIntentForPackage(app.pkg)
        }
        if (intent == null) return "Aplikasi ${app.label} tidak bisa dibuka."
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(intent)
        return if (needVerify) "Verifikasi dulu untuk membuka ${app.label}." else "Membuka ${app.label}."
    }

    private fun close(ctx: Context, name: String): String {
        val app = findApp(ctx, name) ?: return "Aplikasi $name belum ada di daftar saya."
        val svc = JarvisAccessibilityService.instance
            ?: return "Aktifkan layanan aksesibilitas Jarvis dulu di pengaturan."
        svc.goHome()
        return "Menutup ${app.label}, kembali ke beranda."
    }
}
