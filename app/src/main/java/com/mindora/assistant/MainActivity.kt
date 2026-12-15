package com.mindora.assistant

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.speech.RecognizerIntent
import android.graphics.Color
import android.view.Gravity
import android.widget.*
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var command: EditText
    private var pendingName = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(15,10,32)
        window.navigationBarColor = Color.rgb(15,10,32)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(28,48,28,28)
            setBackgroundColor(Color.rgb(15,10,32))
        }
        root.addView(TextView(this).apply {
            text = "✦"; textSize = 58f; gravity = Gravity.CENTER
            setTextColor(Color.rgb(190,130,255))
        })
        root.addView(TextView(this).apply {
            text = "MINDORA"; textSize = 30f; letterSpacing = .18f
            gravity = Gravity.CENTER; setTextColor(Color.WHITE)
        })
        root.addView(TextView(this).apply {
            text = "Your voice. Your world."; textSize = 14f
            gravity = Gravity.CENTER; setTextColor(Color.LTGRAY)
        })
        status = TextView(this).apply {
            text = "Main aapki command ka intezar kar raha hoon."
            textSize = 15f; gravity = Gravity.CENTER
            setTextColor(Color.rgb(205,190,230)); setPadding(0,34,0,22)
        }
        root.addView(status)
        command = EditText(this).apply {
            hint = "Misal: Ahmed ko WhatsApp call karo"
            setHintTextColor(Color.GRAY); setTextColor(Color.WHITE)
            setPadding(16,14,16,14)
            setBackgroundColor(Color.rgb(43,32,66))
        }
        root.addView(command, LinearLayout.LayoutParams(-1,-2))
        val voice = Button(this).apply {
            text = "🎙  Bolo"; isAllCaps = false
            setOnClickListener { listen() }
        }
        root.addView(voice, LinearLayout.LayoutParams(-1,-2).apply { topMargin = 18 })
        val search = Button(this).apply {
            text = "Contact dhoondo"; isAllCaps = false
            setOnClickListener { findContact(command.text.toString()) }
        }
        root.addView(search, LinearLayout.LayoutParams(-1,-2).apply { topMargin = 10 })
        root.addView(TextView(this).apply {
            text = "Note: WhatsApp call ko automatically complete karne ki ijazat nahi deta. MINDORA contact dhoond kar WhatsApp kholega; call aap confirm karenge."
            textSize = 12f; setTextColor(Color.rgb(165,155,185)); setPadding(4,24,4,0)
        })
        setContentView(root)
    }

    private fun listen() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ur-PK")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "MINDORA ko command dein")
        }
        try { startActivityForResult(intent,100) }
        catch (_: Exception) { status.text = "Voice recognition available nahi." }
    }

    @Deprecated("Deprecated")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode,resultCode,data)
        if (requestCode == 100 && resultCode == RESULT_OK) {
            val spoken = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
            command.setText(spoken)
            findContact(spoken)
        }
    }

    private fun findContact(raw: String) {
        val name = raw.replace(Regex("(?i)\\b(ko|whatsapp|call|karo|kar do|lagao|phone)\\b"), " ").trim()
        if (name.isBlank()) { status.text = "Contact ka naam boliye ya likhiye."; return }
        pendingName = name
        if (checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.READ_CONTACTS),200)
            status.text = "Contacts permission allow karein."
        } else searchContacts(name)
    }

    private fun searchContacts(name: String) {
        val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
        val projection = arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER)
        val selection = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?"
        var number: String? = null
        var display: String? = null
        contentResolver.query(uri,projection,selection,arrayOf("%$name%"),null)?.use {
            if (it.moveToFirst()) { display = it.getString(0); number = it.getString(1) }
        }
        if (number == null) { status.text = "Contact nahi mila: $name"; return }
        status.text = "Contact mila: $display"
        val digits = number!!.filter { it.isDigit() }
        try {
            startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://wa.me/$digits")).setPackage("com.whatsapp"))
        } catch (_: Exception) {
            try { startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://wa.me/$digits"))) }
            catch (_: Exception) { status.text = "WhatsApp open nahi ho saka." }
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode,permissions,grantResults)
        if (requestCode == 200 && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) searchContacts(pendingName)
        else if (requestCode == 200) status.text = "Contacts permission zaroori hai."
    }
}
