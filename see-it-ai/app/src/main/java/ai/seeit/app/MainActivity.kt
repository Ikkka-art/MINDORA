package ai.seeit.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

private val Ink = Color(0xFF090914)
private val Panel = Color(0xFF17172A)
private val Violet = Color(0xFF9B7BFF)
private val Cyan = Color(0xFF58D8E8)
private val Soft = Color(0xFFB8B7CC)

class MainActivity : ComponentActivity() {
    private var tts: TextToSpeech? = null
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this) { status -> if (status == TextToSpeech.SUCCESS) tts?.language = Locale.getDefault() }
        setContent { SeeItApp(this) }
    }
    override fun onDestroy() { tts?.shutdown(); super.onDestroy() }
    fun speak(text: String) { tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "seeit-answer") }
}

@Composable
private fun SeeItApp(context: MainActivity) {
    val prefs = remember { context.getSharedPreferences("seeit", Context.MODE_PRIVATE) }
    var apiKey by remember { mutableStateOf(prefs.getString("api_key", "") ?: "") }
    var showSettings by remember { mutableStateOf(false) }
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var question by remember { mutableStateOf("") }
    var answer by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) runCatching { context.contentResolver.openInputStream(uri)?.use { bitmap = BitmapFactory.decodeStream(it) } }
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { image -> if (image != null) bitmap = image }

    MaterialTheme(colorScheme = darkColorScheme(primary = Violet, background = Ink, surface = Panel)) {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF15112B), Ink, Color(0xFF080D18))))) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("SEE IT", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
                        Text("AI VISION INTELLIGENCE", color = Cyan, fontSize = 9.sp, letterSpacing = 2.sp)
                    }
                    TextButton(onClick = { showSettings = true }) { Text("⚙ SETTINGS", color = Soft, fontSize = 11.sp) }
                }
                Spacer(Modifier.height(26.dp))
                Box(Modifier.size(104.dp).clip(CircleShape).background(Brush.radialGradient(listOf(Color(0xFF51418D), Color(0xFF211B45), Color.Transparent))).border(1.dp, Violet.copy(alpha=.55f), CircleShape), contentAlignment = Alignment.Center) {
                    Text("◉", color = Cyan, fontSize = 48.sp)
                }
                Spacer(Modifier.height(14.dp))
                Text("See the world differently.", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("Scan anything. Ask anything. Understand more.", color = Soft, fontSize = 12.sp)
                Spacer(Modifier.height(22.dp))
                if (bitmap != null) {
                    androidx.compose.foundation.Image(bitmap!!.asImageBitmap(), null, Modifier.fillMaxWidth().heightIn(max = 270.dp).clip(RoundedCornerShape(22.dp)))
                    TextButton(onClick = { bitmap = null; answer = ""; error = "" }) { Text("Remove image", color = Soft) }
                } else {
                    Box(Modifier.fillMaxWidth().height(205.dp).clip(RoundedCornerShape(24.dp)).background(Panel).border(1.dp, Violet.copy(alpha=.45f), RoundedCornerShape(24.dp)), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("⌖", color = Cyan, fontSize = 48.sp)
                            Text("Your vision starts here", color = Color.White, fontWeight = FontWeight.SemiBold)
                            Text("Capture a photo or choose from gallery", color = Soft, fontSize = 11.sp)
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = { camera.launch(null) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(15.dp), colors = ButtonDefaults.buttonColors(containerColor = Violet)) { Text("◎  CAMERA", color = Color.White) }
                    OutlinedButton(onClick = { gallery.launch("image/*") }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(15.dp)) { Text("▧  GALLERY", color = Color.White) }
                }
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(value = question, onValueChange = { question = it }, modifier = Modifier.fillMaxWidth(), placeholder = { Text("Ask about this: What is it? How does it work?") }, shape = RoundedCornerShape(16.dp), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Cyan, unfocusedBorderColor = Color(0xFF45445D), focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedPlaceholderColor = Soft, unfocusedPlaceholderColor = Soft))
                Spacer(Modifier.height(12.dp))
                Button(onClick = {
                    val photo = bitmap
                    if (photo == null) { error = "Pehle camera se photo lo ya gallery se image select karo."; return@Button }
                    if (apiKey.isBlank()) { showSettings = true; error = "Pehle Settings mein Gemini API key add karo."; return@Button }
                    loading = true; error = ""; answer = ""
                    scope.launch {
                        try {
                            val result = withContext(Dispatchers.IO) { askGemini(photo, question, apiKey) }
                            answer = result
                        } catch (e: Exception) { error = e.message ?: "AI se rabta nahi ho saka." }
                        loading = false
                    }
                }, modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = Brush.horizontalGradient(listOf(Violet, Color(0xFF526DEB))).let { Violet }), enabled = !loading) {
                    if (loading) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp) else Text("✦  ANALYZE WITH AI", fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                }
                if (error.isNotBlank()) { Spacer(Modifier.height(10.dp)); Text(error, color = Color(0xFFFF9A9A), fontSize = 12.sp) }
                if (answer.isNotBlank()) {
                    Spacer(Modifier.height(20.dp))
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Panel).border(1.dp, Cyan.copy(alpha=.35f), RoundedCornerShape(20.dp)).padding(16.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("AI INSIGHT", color = Cyan, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                            TextButton(onClick = { context.speak(answer) }) { Text("▶ LISTEN", color = Violet) }
                        }
                        Text(answer, color = Color.White, fontSize = 14.sp, lineHeight = 21.sp)
                    }
                }
                Spacer(Modifier.height(22.dp))
                Text("FOOD  •  BOOKS  •  GAMES  •  OBJECTS  •  NATURE  •  EVERYTHING", color = Soft, fontSize = 9.sp, letterSpacing = 1.sp)
                Spacer(Modifier.height(20.dp))
            }
        }
        if (showSettings) {
            AlertDialog(onDismissRequest = { showSettings = false }, title = { Text("AI Connection") }, text = {
                Column {
                    Text("Gemini API key add karein. Key aapke phone par locally save hogi.", fontSize = 12.sp)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(value = apiKey, onValueChange = { apiKey = it }, label = { Text("Gemini API key") }, singleLine = true)
                    Spacer(Modifier.height(8.dp))
                    Text("API usage Google ki billing / free-tier limits ke mutabiq ho sakti hai.", fontSize = 11.sp, color = Soft)
                }
            }, confirmButton = { TextButton(onClick = { prefs.edit().putString("api_key", apiKey.trim()).apply(); showSettings = false }) { Text("SAVE") } }, dismissButton = { TextButton(onClick = { showSettings = false }) { Text("CANCEL") } })
        }
    }
}

private fun askGemini(bitmap: Bitmap, question: String, key: String): String {
    val scaled = Bitmap.createScaledBitmap(bitmap, minOf(bitmap.width, 1200), (bitmap.height * (minOf(bitmap.width, 1200).toFloat() / bitmap.width)).toInt().coerceAtLeast(1), true)
    val bytes = ByteArrayOutputStream().also { scaled.compress(Bitmap.CompressFormat.JPEG, 82, it) }.toByteArray()
    val prompt = "You are SEE IT AI, a careful universal visual assistant. Identify and explain what is visible. Reply in the same language as the user's question; if unclear, use simple English. Be honest about uncertainty. For food, do not claim exact ingredients or calories from appearance alone. User question: ${question.ifBlank { "What is this? Explain it clearly and usefully." }}"
    val parts = org.json.JSONArray()
    parts.put(JSONObject().put("text", prompt))
    val imageData = JSONObject()
        .put("mime_type", "image/jpeg")
        .put("data", Base64.encodeToString(bytes, Base64.NO_WRAP))
    parts.put(JSONObject().put("inline_data", imageData))
    val content = JSONObject().put("parts", parts)
    val payload = JSONObject().put("contents", org.json.JSONArray().put(content))
    val url = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$key")
    val conn = (url.openConnection() as HttpURLConnection).apply { requestMethod = "POST"; connectTimeout = 30000; readTimeout = 60000; doOutput = true; setRequestProperty("Content-Type", "application/json") }
    conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
    val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
    val response = stream.bufferedReader().use { it.readText() }
    if (conn.responseCode !in 200..299) throw IllegalStateException("Gemini API error: $response")
    val root = JSONObject(response)
    root.getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text")
}
