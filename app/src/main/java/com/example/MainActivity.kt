package com.example

import android.Manifest
import androidx.compose.foundation.BorderStroke
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.RecordingEntity
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.RecorderViewModel
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.sin

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                MainAppScreen()
            }
        }
    }
}

// --- Dynamic Localized Translation Keys ---
object Translations {
    private val ar = mapOf(
        "app_title" to "مسجل المكالمات الذكي",
        "voice_recorder" to "مسجل الصوت",
        "tab_recorder" to "التسجيل",
        "tab_calls" to "المكالمات",
        "tab_recordings" to "السجلات",
        "tab_text" to "النصوص والذكاء الاصطناعي",
        "tab_settings" to "الإعدادات",
        "quality" to "جودة التسجيل",
        "audio_source" to "مصدر الصوت",
        "low" to "منخفضة (Low)",
        "standard" to "قياسية (Standard)",
        "high" to "عالية (High)",
        "lossless" to "متقدمة (Lossless)",
        "mic" to "ميكروفون الهاتف",
        "speaker" to "مكبر الصوت",
        "bluetooth" to "سماعة بلوتوث",
        "system_audio" to "صوت النظام (مكالمة)",
        "start_recording" to "ابدأ التسجيل الجديد",
        "stop_save" to "حفظ وإنهاء",
        "pause" to "إيقاف مؤقت",
        "resume" to "استئناف",
        "cancel" to "إلغاء",
        "no_recordings" to "لا توجد تسجيلات حتى الآن. ابدأ بتسجيل صوتك!",
        "search_placeholder" to "بحث في التسجيلات...",
        "recording_details" to "تفاصيل التسجيل",
        "size" to "الحجم",
        "duration" to "المدة",
        "date" to "التاريخ",
        "favorite" to "المفضلة",
        "share" to "مشاركة",
        "delete" to "حذف",
        "transcribe" to "تحويل الصوت إلى نص (Speech-to-Text)",
        "transcribe_hint" to "قم بتحويل التسجيل إلى نصوص مفصلة باللغتين العربية أو الإنجليزية باستخدام نموذج Gemini.",
        "tts" to "تحويل النص إلى صوت (Text-to-Speech)",
        "tts_hint" to "اكتب أي نص وسيحوله مسجل الصوت الذكي إلى كلام مسموع طبيعي مع إمكانية حفظه كملف صوتي.",
        "language" to "لغة التطبيق",
        "security_lock" to "قفل الحماية",
        "security_lock_desc" to "قفل التطبيق برقم سري (PIN) لحماية خصوصية مذكراتك ومكالماتك المسجلة.",
        "pin_required" to "أدخل الرقم السري لفتح مسجل المكالمات",
        "incorrect_pin" to "الرقم السري خاطئ، حاول مرة أخرى",
        "permissions" to "صلاحيات النظام",
        "mic_perm" to "صلاحية الميكروفون",
        "storage_perm" to "صلاحية التخزين",
        "notif_perm" to "صلاحية الإشعارات",
        "overlay_perm" to "صلاحية الظهور فوق التطبيقات الأخرى",
        "overlay_desc" to "تسمح هذه الصلاحية بعرض أيقونة عائمة للتسجيل السريع فوق شاشة الاتصال والواتساب.",
        "grant" to "منح الصلاحية",
        "granted" to "مسموح بها",
        "play_playback" to "تشغيل",
        "playback_speed" to "سرعة القراءة",
        "save_to_audio" to "احفظ كملف صوتي",
        "call_recording_info" to "خيارات وميزات تسجيل المكالمات والوسائط",
        "call_recording_desc" to "🚨 تنبيه هام لنظام Android 10+:\nنظراً لقيود الحماية والخصوصية في الأندرويد، يتم منع التطبيقات الخارجية من التقاط الصوت الداخلي للمكالمات تلقائياً. لتسجيل أي مكالمة (هاتفية أو واتساب) بنجاح:\n1️⃣ ابدأ التسجيل يدوياً من التطبيق فور بدء المكالمة.\n2️⃣ قم دائماً بتفعيل 'مكبر الصوت' (Speakerphone) أثناء المكالمة العادية أو مكالمة الواتساب لكي يستطيع ميكروفون الهاتف التقاط صوت الطرف الآخر بوضوح كامل.\n3️⃣ أو استخدم سماعة البلوتوث (Bluetooth) اللاسلكية؛ حيث قمنا حديثاً بتفعيل وترقية قنوات الاتصال بالبلوتوث المتقدمة (Bluetooth SCO) لتكبير وتوضيح الصوت ثنائي الاتجاه الملتقط من سماعة الرأس اللاسلكية.",
        "voip_record" to "تسجيل مكالمات التطبيقات (WhatsApp / Messenger / Meet)",
        "voip_desc" to "عند تفعيل خيار التسجيل التلقائي، سيقوم مسجل التطبيق الذكي بمراقبة إشارات الصوت وحفظ مكالمات تطبيقات الاتصال تلقائياً فور بدئها.",
        "sim_overlay" to "محاكاة تسجيل مكالمة VoIP الآن",
        "sim_overlay_on" to "إنهاء محاكاة المكالمة",
        "sim_contact_name_label" to "اسم المتصل لمحاكاة المكالمة (واتساب/ماسنجر)",
        "voice_category" to "تسجيل صوتي",
        "call_category" to "تسجيل مكالمة",
        "arabic" to "العربية",
        "english" to "English",
        "transcription_empty" to "لم يتم تفريغ هذا التسجيل بعد. اضغط على زر تحويل النص لتوليد المحادثة.",
        "edit_transcription" to "تعديل النص",
        "copy_text" to "نسخ النص",
        "saved_successfully" to "تم الحفظ بنجاح كملف صوتي في قائمة السجلات!",
        "copy_path" to "نسخ مسار الملف",
        "export_to_files" to "تحميل وتصدير الملف للمجلد العام (Downloads)",
        "recording_path" to "مسار الحفظ في الهاتف",
        "export_success" to "تم تصدير الملف بنجاح إلى مجلد Downloads العامة!",
        "accessibility_perm" to "خدمة تسجيل المكالمات التلقائي (Accessibility)",
        "accessibility_desc_perm" to "مطلوبة لتفعيل الالتقاط والبدء التلقائي للمكالمات (WhatsApp, Messenger, Phone) وقراءة اسم المتصل تلقائياً."
    )

    private val en = mapOf(
        "app_title" to "Smart Call Recorder",
        "voice_recorder" to "Voice Recorder",
        "tab_recorder" to "Record",
        "tab_calls" to "Calls & VoIP",
        "tab_recordings" to "Recordings",
        "tab_text" to "AI & Texts",
        "tab_settings" to "Settings",
        "quality" to "Recording Quality",
        "audio_source" to "Audio Source",
        "low" to "Low Quality",
        "standard" to "Standard Quality",
        "high" to "High Quality",
        "lossless" to "Lossless Quality",
        "mic" to "Phone Microphone",
        "speaker" to "Speaker Mode",
        "bluetooth" to "Bluetooth Headset",
        "system_audio" to "System Call Audio",
        "start_recording" to "Start New Recording",
        "stop_save" to "Save & Stop",
        "pause" to "Pause",
        "resume" to "Resume",
        "cancel" to "Cancel",
        "no_recordings" to "No recordings found. Start capturing your first sound!",
        "search_placeholder" to "Search recordings...",
        "recording_details" to "Recording Details",
        "size" to "Size",
        "duration" to "Duration",
        "date" to "Date",
        "favorite" to "Favorite",
        "share" to "Share",
        "delete" to "Delete",
        "transcribe" to "Speech to Text (Transcribe)",
        "transcribe_hint" to "Convert recordings into detailed Arabic or English texts with Gemini AI transcriptions.",
        "tts" to "Text to Speech (Synthesize)",
        "tts_hint" to "Type any text to convert it into natural sounding spoken audio, and save it directly.",
        "language" to "App Language",
        "security_lock" to "Security Lock",
        "security_lock_desc" to "Secure the application with a secret PIN to protect voice notes and calls.",
        "pin_required" to "Enter PIN to access Smart Recorder",
        "incorrect_pin" to "Incorrect PIN, please try again",
        "permissions" to "System Permissions",
        "mic_perm" to "Microphone Permission",
        "storage_perm" to "Storage Permission",
        "notif_perm" to "Notification Permission",
        "overlay_perm" to "Display Over Other Apps (Overlay)",
        "overlay_desc" to "Allows displaying a floating recording button over caller or WhatsApp screens.",
        "grant" to "Grant Permission",
        "granted" to "Granted",
        "play_playback" to "Play",
        "playback_speed" to "Playback Speed",
        "save_to_audio" to "Save to Audio File",
        "call_recording_info" to "Innovative Call & Media Recording Options",
        "call_recording_desc" to "🚨 Important Notice for Android 10+:\nDue to Android security restrictions, third-party apps cannot record internal call audio automatically. To record any call (Phone or WhatsApp) successfully:\n1️⃣ Start recording manually from the app when the call begins.\n2️⃣ Always switch your call to 'Speakerphone' so the phone's microphone can capture the other person's voice clearly.\n3️⃣ Or use your Bluetooth headset; we have implemented Bluetooth SCO routing to dramatically improve bidirectional wireless audio reception.",
        "voip_record" to "App Recording (WhatsApp / Messenger / Meet)",
        "voip_desc" to "When enabled, the smart voice service will monitor application calls and preserve conversations automatically upon initiation.",
        "sim_overlay" to "Simulate VoIP Call Recording",
        "sim_overlay_on" to "End Call Simulation",
        "sim_contact_name_label" to "Contact Name for Call Simulation",
        "voice_category" to "Voice Note",
        "call_category" to "Call Note",
        "arabic" to "العربية",
        "english" to "English",
        "transcription_empty" to "No transcription available. Tap transcribe button below to process this recording.",
        "edit_transcription" to "Edit Text",
        "copy_text" to "Copy Text",
        "saved_successfully" to "Successfully saved as an audio recording file!",
        "copy_path" to "Copy File Path",
        "export_to_files" to "Export/Save to Public Folder (Downloads)",
        "recording_path" to "Storage path on device",
        "export_success" to "Successfully exported to your public Downloads folder!",
        "accessibility_perm" to "Automated Call Recording Service (Accessibility)",
        "accessibility_desc_perm" to "Required to automatically detect and record WhatsApp, Messenger, and standard calls, and capture the real contact name dynamically."
    )

    fun get(key: String, lang: String): String {
        return if (lang == "ar") ar[key] ?: key else en[key] ?: key
    }
}

// --- Main Screens Coordinator Composable ---
@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@Composable
fun MainAppScreen() {
    val context = LocalContext.current
    val viewModel: RecorderViewModel = viewModel()
    val currentTab by viewModel.currentTab.collectAsState()
    val isLocked by viewModel.isLocked.collectAsState()
    val appPin by viewModel.appPin.collectAsState()

    // Shared Language State stored in Compose or Preference (we use Settings, English by default or Arabic)
    var appLanguage by remember { mutableStateOf("ar") } // Default to beautiful Arabic layout

    // Toast helpers
    val showToast = { msg: String ->
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }

    if (isLocked) {
        PinLockScreen(
            correctPin = appPin,
            onSuccess = { viewModel.unlockApp(appPin) },
            lang = appLanguage,
            onLangToggle = { appLanguage = if (appLanguage == "ar") "en" else "ar" }
        )
    } else {
        // Main Screen Scaffold layout with dynamic edge-to-edge drawing
        Scaffold(
            bottomBar = {
                NavigationBar(
                    modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    val tabs = listOf(
                        Triple(0, Icons.Filled.Mic, "tab_recorder"),
                        Triple(1, Icons.Filled.Phone, "tab_calls"),
                        Triple(2, Icons.Filled.List, "tab_recordings"),
                        Triple(3, Icons.Filled.TextSnippet, "tab_text"),
                        Triple(4, Icons.Filled.Settings, "tab_settings")
                    )
                    tabs.forEach { (index, icon, labelKey) ->
                        NavigationBarItem(
                            selected = currentTab == index,
                            onClick = { viewModel.setTab(index) },
                            icon = { Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp)) },
                            label = { Text(Translations.get(labelKey, appLanguage), fontSize = 11.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                MaterialTheme.colorScheme.background,
                                MaterialTheme.colorScheme.surface
                            )
                        )
                    )
            ) {
                Crossfade(targetState = currentTab, label = "ScreenTransition") { tab ->
                    when (tab) {
                        0 -> RecorderTab(viewModel, appLanguage, showToast)
                        1 -> CallsTab(viewModel, appLanguage, showToast)
                        2 -> RecordingsListTab(viewModel, appLanguage, showToast)
                        3 -> TextsAndTtsTab(viewModel, appLanguage, showToast)
                        4 -> SettingsTab(viewModel, appLanguage, showToast)
                    }
                }
            }
        }
    }
}

// --- PIN LOCK SAFETY SCREEN ---
@Composable
fun PinLockScreen(
    correctPin: String,
    onSuccess: () -> Unit,
    lang: String,
    onLangToggle: () -> Unit
) {
    var pinText by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Lang Swapper top corner
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.TopEnd) {
            Button(onClick = onLangToggle, colors = ButtonDefaults.textButtonColors()) {
                Text(if (lang == "ar") "English" else "العربية", style = MaterialTheme.typography.labelLarge)
            }
        }

        Spacer(modifier = Modifier.height(48.dp))

        Icon(
            imageVector = Icons.Filled.Lock,
            contentDescription = "Lock Icon",
            modifier = Modifier.size(72.dp),
            tint = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = Translations.get("pin_required", lang),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Large PIN Display dots
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            for (i in 0 until 4) {
                val filled = i < pinText.length
                val color = if (isError) MaterialTheme.colorScheme.error else if (filled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                )
            }
        }

        if (isError) {
            Text(
                text = Translations.get("incorrect_pin", lang),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Secure Lock Button Grid
        val buttonNumbers = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("C", "0", "◀")
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            buttonNumbers.forEach { row ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    row.forEach { char ->
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .clickable {
                                    isError = false
                                    when (char) {
                                        "C" -> pinText = ""
                                        "◀" -> {
                                            if (pinText.isNotEmpty()) {
                                                pinText = pinText.substring(0, pinText.length - 1)
                                            }
                                        }

                                        else -> {
                                            if (pinText.length < 4) {
                                                pinText += char
                                            }
                                            if (pinText.length == 4) {
                                                if (pinText == correctPin) {
                                                    onSuccess()
                                                } else {
                                                    isError = true
                                                    pinText = ""
                                                }
                                            }
                                        }
                                    }
                                }
                                .testTag("pin_btn_$char"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = char,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(48.dp))
    }
}

// --- VOICE RECORDER DASHBOARD TAB ---
@Composable
fun RecorderTab(
    viewModel: RecorderViewModel,
    lang: String,
    onToast: (String) -> Unit
) {
    val isRecording by viewModel.isRecording.collectAsState()
    val isPaused by viewModel.isPaused.collectAsState()
    val durationSec by viewModel.currentDuration.collectAsState()
    val amplitudes by viewModel.amplitudes.collectAsState()
    val quality by viewModel.selectedQuality.collectAsState()
    val source by viewModel.selectedSource.collectAsState()

    var customNameInput by remember { mutableStateOf("") }
    var recordingCategoryTag by remember { mutableStateOf("عام") } // عام, اجتماع, محاضرة, هام

    // Circular Pulse Scale animation when active
    val infiniteTransition = rememberInfiniteTransition(label = "Pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isRecording && !isPaused) 1.25f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "PulseScale"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("recorder_container"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            // Elegant Title
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = Translations.get("voice_recorder", lang),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = Translations.get("start_recording", lang),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            // Top Source & Quality Display Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                SuggestionChip(
                    onClick = { },
                    icon = { Icon(Icons.Filled.SettingsVoice, null, modifier = Modifier.size(16.dp)) },
                    label = { Text("${Translations.get("quality", lang)}: ${Translations.get(quality.lowercase(), lang)}") }
                )
                SuggestionChip(
                    onClick = { },
                    icon = { Icon(Icons.Filled.VolumeUp, null, modifier = Modifier.size(16.dp)) },
                    label = { Text("${Translations.get("audio_source", lang)}: ${Translations.get(source.lowercase(), lang)}") }
                )
            }
        }

        item {
            // Main Recording circular container with waves
            Box(
                modifier = Modifier
                    .size(240.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                Color.Transparent
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                // Outer Pulse Layer
                Box(
                    modifier = Modifier
                        .size(140.dp)
                        .scale(pulseScale)
                        .clip(CircleShape)
                        .background(
                            if (isRecording) {
                                if (isPaused) MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f)
                                else MaterialTheme.colorScheme.error.copy(alpha = 0.2f)
                            } else {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                            }
                        )
                )

                // Central Record Circle Trigger Target
                Box(
                    modifier = Modifier
                        .size(108.dp)
                        .clip(CircleShape)
                        .background(
                            if (isRecording) {
                                if (isPaused) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        )
                        .clickable {
                            if (!isRecording) {
                                viewModel.startRecording(
                                    customTitle = if (customNameInput.isNotBlank()) customNameInput else null,
                                    type = "VOICE"
                                )
                            }
                        }
                        .testTag("record_circle_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isRecording) Icons.Filled.Square else Icons.Filled.Mic,
                        contentDescription = "Trigger button",
                        modifier = Modifier.size(44.dp),
                        tint = Color.White
                    )
                }
            }
        }

        item {
            // Timer Display Hourglass standard minutes (HH:MM:SS format)
            val minutesStr = String.format("%02d", (durationSec % 3600) / 60)
            val secondsStr = String.format("%02d", durationSec % 60)
            Text(
                text = "$minutesStr:$secondsStr",
                fontSize = 42.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = if (isRecording && !isPaused) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onBackground
            )
        }

        item {
            // Live Waveform Visualizer
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isRecording) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val barCount = amplitudes.size.coerceAtLeast(1)
                        val barWidth = size.width / 50f
                        val gap = 4f
                        val centerY = size.height / 2f

                        amplitudes.forEachIndexed { idx, amp ->
                            val height = amp * size.height * 0.9f
                            val x = idx * (barWidth + gap)
                            drawLine(
                                color = if (isPaused) Color.Gray else Color(0xFFE91E63),
                                start = Offset(x, centerY - height / 2),
                                end = Offset(x, centerY + height / 2),
                                strokeWidth = barWidth,
                                cap = androidx.compose.ui.graphics.StrokeCap.Round
                            )
                        }
                    }
                } else {
                    Text(
                        text = "--- Wave Sound Filter Offline ---",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }
        }

        item {
            // If and only if NOT recording, show text inputs & settings
            AnimatedVisibility(
                visible = !isRecording,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextField(
                        value = customNameInput,
                        onValueChange = { customNameInput = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_name_input"),
                        placeholder = { Text(Translations.get("start_recording", lang)) },
                        label = { Text("عنوان التسجيل الاختياري / Title") },
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        )
                    )

                    // Tag chips
                    Text(text = "تصنيف المجلد / Tag Folder", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val tags = listOf("عام", "اجتماع", "محاضرة", "هام")
                        tags.forEach { currentTag ->
                            FilterChip(
                                selected = recordingCategoryTag == currentTag,
                                onClick = { recordingCategoryTag = currentTag },
                                label = { Text(currentTag) }
                            )
                        }
                    }

                    // Configuration select cards (Quality & Source Selection)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            // Audio Quality Choose
                            Text(text = Translations.get("quality", lang), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            val qualityOptions = listOf("Low", "Standard", "High", "Lossless")
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                qualityOptions.forEach { option ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (quality == option) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)
                                            .border(1.dp, if (quality == option) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                                            .clickable { viewModel.setQuality(option) }
                                            .padding(8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(Translations.get(option.lowercase(), lang), fontSize = 11.sp, maxLines = 1, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            // Audio Source Select
                            Text(text = Translations.get("audio_source", lang), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            val sourceOptions = listOf("Microphone", "Bluetooth", "Speaker", "System Audio")
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                sourceOptions.forEach { opt ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (source == opt) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)
                                            .border(1.dp, if (source == opt) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                                            .clickable { viewModel.setSource(opt) }
                                            .padding(6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val translationKey = when (opt) {
                                            "System Audio" -> "system_audio"
                                            else -> opt.lowercase()
                                        }
                                        Text(Translations.get(translationKey, lang), fontSize = 9.sp, maxLines = 1, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Controls during active recording
            AnimatedVisibility(
                visible = isRecording,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Cancel Toggle
                    Button(
                        onClick = { viewModel.cancelRecording() },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(Translations.get("cancel", lang), color = MaterialTheme.colorScheme.error)
                    }

                    // Play Pause Toggle
                    ElevatedButton(
                        onClick = {
                            if (isPaused) viewModel.resumeRecording() else viewModel.pauseRecording()
                        },
                        colors = ButtonDefaults.elevatedButtonColors(
                            containerColor = if (isPaused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                        )
                    ) {
                        Icon(if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = Translations.get(if (isPaused) "resume" else "pause", lang),
                            color = Color.White
                        )
                    }

                    // Done & Save
                    Button(
                        onClick = {
                            viewModel.stopAndSaveRecording(
                                customTitle = if (customNameInput.isNotBlank()) customNameInput else null,
                                type = "VOICE",
                                tag = recordingCategoryTag
                            )
                            customNameInput = ""
                            onToast(Translations.get("saved_successfully", lang))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(Translations.get("stop_save", lang))
                    }
                }
            }
        }
    }
}

// --- CALLS & VOIP RECORDER COMPOSABLE ---
@Composable
fun CallsTab(
    viewModel: RecorderViewModel,
    lang: String,
    onToast: (String) -> Unit
) {
    val isVoipActive by viewModel.isVoipActive.collectAsState()
    val isAutoRecordCallChecked by viewModel.isAutoRecordCallChecked.collectAsState()
    val isVoipAutoChecked by viewModel.isVoipAutoChecked.collectAsState()
    val isBluetoothRerouteChecked by viewModel.isBluetoothRerouteChecked.collectAsState()
    val simulatedContactName by viewModel.simulatedContactName.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = Translations.get("call_recording_info", lang),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(4.dp))
        }

        item {
            // Notice card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.2f))
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
                    Icon(
                        Icons.Filled.Warning,
                        contentDescription = "Warning",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = Translations.get("call_recording_info", lang),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = Translations.get("call_recording_desc", lang),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        item {
            // Simulated VoIP interactive panel call
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = Translations.get("voip_record", lang),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = Translations.get("voip_desc", lang),
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = simulatedContactName,
                        onValueChange = { viewModel.setSimulatedContactName(it) },
                        label = { Text(Translations.get("sim_contact_name_label", lang)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("💡", fontSize = 15.sp)
                            Column {
                                Text(
                                    text = if (lang == "ar") "تلميح ذكي لتسجيل مكالمات VoIP:" else "Smart VoIP Recording Guide:",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (lang == "ar") "لتسجيل صوتك وصوت الطرف الآخر معاً بنجاح في مكالمات واتساب بنظام الأندرويد، يرجى تشغيل مكبر الصوت (السبيكر / Speaker) دائماً أثناء التحدث." else "To successfully record both parties during VoIP calls, please turn on your phone's Speakerphone (Speaker) during the call.",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Simulated State Button
                    Button(
                        onClick = {
                            val targetStateWillBeActive = !isVoipActive
                            viewModel.toggleVoipCallSimulation()
                            if (targetStateWillBeActive) {
                                if (lang == "ar") {
                                    onToast("بدأت محاكاة تسجيل المكالمة فورا! 📢 يرجى تشغيل مكبر الصوت (السبيكر) لتسجيل صوت الطرفين بوضوح.")
                                } else {
                                    onToast("Call simulation started immediately! 📢 Please turn on Speakerphone to record both parties clearly.")
                                }
                            } else {
                                if (lang == "ar") {
                                    onToast("إنتهت مكالمة WhatsApp وتم حفظ التسجيل فوراً بالسجلات.")
                                } else {
                                    onToast("WhatsApp call ended. Recording saved instantly to logs.")
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isVoipActive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.testTag("voip_sim_button")
                    ) {
                        Icon(
                            imageVector = if (isVoipActive) Icons.Filled.CallEnd else Icons.Filled.PhoneInTalk,
                            contentDescription = null,
                            tint = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = Translations.get(if (isVoipActive) "sim_overlay_on" else "sim_overlay", lang),
                            color = Color.White
                        )
                    }

                    if (isVoipActive) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color.Red)
                            )
                            Text(
                                text = "تسجيل جارٍ في الخلفية: WhatsApp Call Audio...",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        item {
            // Toggle Settings checkboxes
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("التسجيل التلقائي للمكالمات الهاتفية", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("يبدأ فور كشف الاتصال على الخط الخارجي", fontSize = 11.sp, color = Color.Gray)
                        }
                        Switch(checked = isAutoRecordCallChecked, onCheckedChange = { viewModel.setAutoRecordCall(it) })
                    }
                    Divider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("تتبع تلقائي لمكالمات VoIP", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("مراقبة نشاط تطبيقات WhatsApp وMeet", fontSize = 11.sp, color = Color.Gray)
                        }
                        Switch(checked = isVoipAutoChecked, onCheckedChange = { viewModel.setVoipAuto(it) })
                    }
                    Divider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("الكشف التلقائي عن سماعات البلوتوث", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("توجيه الصوت تلقائيًا إلى سماعات الرأس اللاسلكية", fontSize = 11.sp, color = Color.Gray)
                        }
                        Switch(checked = isBluetoothRerouteChecked, onCheckedChange = { viewModel.setBluetoothReroute(it) })
                    }
                }
            }
        }
    }
}

// --- RECORDINGS LIST TAB ---
@Composable
fun RecordingsListTab(
    viewModel: RecorderViewModel,
    lang: String,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val recordings by viewModel.recordings.collectAsState()
    val playingId by viewModel.playingId.collectAsState()
    val playbackPosition by viewModel.playbackPosition.collectAsState()
    val playbackSpeed by viewModel.playbackSpeed.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedTagFilter by remember { mutableStateOf("الكل") } // الكل, صوتي, مكالمة, المفضلات

    var showPlaybackSheet by remember { mutableStateOf<RecordingEntity?>(null) }

    // Filter recordings list
    val filteredList = recordings.filter { item ->
        val matchesSearch = item.title.contains(searchQuery, ignoreCase = true) || (item.contactName?.contains(searchQuery, ignoreCase = true) == true)
        val matchesFilter = when (selectedTagFilter) {
            "صوتي" -> item.type == "VOICE"
            "مكالمة" -> item.type == "CALL"
            "المفضلات" -> item.isFavorite
            else -> true
        }
        matchesSearch && matchesFilter
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Search & Chips
        Text(
            text = Translations.get("tab_recordings", lang),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(Translations.get("search_placeholder", lang)) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("search_recordings"),
            leadingIcon = { Icon(Icons.Filled.Search, null) },
            singleLine = true
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Filter chips list
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val filters = listOf("الكل", "صوتي", "مكالمة", "المفضلات")
            filters.forEach { filter ->
                FilterChip(
                    selected = selectedTagFilter == filter,
                    onClick = { selectedTagFilter = filter },
                    label = { Text(filter) }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (filteredList.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Outlined.MusicOff,
                        contentDescription = "No data",
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.outline
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        Translations.get("no_recordings", lang),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.outline,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredList, key = { it.id }) { item ->
                    RecordingItemCard(
                        item = item,
                        isPlaying = playingId == item.id,
                        lang = lang,
                        onClickPlay = { viewModel.playRecording(item) },
                        onFavoriteClick = { viewModel.toggleFavorite(item) },
                        onDeleteClick = {
                            viewModel.deleteRecording(item)
                            onToast("تم حذف التسجيل نهائياً.")
                        },
                        onSelectDetails = {
                            showPlaybackSheet = item
                        }
                    )
                }
            }
        }

        // Selected playing controls overlay bar at bottom
        showPlaybackSheet?.let { rItem ->
            val liveItem = recordings.firstOrNull { it.id == rItem.id } ?: rItem

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.95f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(text = liveItem.title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(
                                text = if (liveItem.type == "CALL") Translations.get("call_category", lang) else Translations.get("voice_category", lang),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                        IconButton(onClick = {
                            viewModel.stopPlayback()
                            showPlaybackSheet = null
                        }) {
                            Icon(Icons.Filled.Close, contentDescription = "Close sheet")
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // File path display, copy capability, and export to public Downloads folders
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = Translations.get("recording_path", lang),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = liveItem.filePath,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                        Row {
                            // Copy absolute path button
                            IconButton(
                                onClick = {
                                    try {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                        val clip = android.content.ClipData.newPlainText("Recording Path", liveItem.filePath)
                                        clipboard.setPrimaryClip(clip)
                                        onToast(Translations.get("copy_path", lang) + "!")
                                    } catch (e: Exception) {
                                        onToast("فشل نسخ المسار.")
                                    }
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = "Copy Path",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            // Export file to public downloads
                            IconButton(
                                onClick = {
                                    val savedPath = viewModel.exportToPublicDownloads(liveItem)
                                    if (savedPath != null) {
                                        onToast(Translations.get("export_success", lang))
                                    } else {
                                        onToast("فشل تصدير الملف.")
                                    }
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Download,
                                    contentDescription = "Export File",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Progress slider
                    Slider(
                        value = if (playingId == liveItem.id) playbackPosition else 0f,
                        onValueChange = { viewModel.seekPlaybackProgress(it) },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Playback Speed control
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("1x", modifier = Modifier.clickable { viewModel.setPlaybackSpeed(1.0f) }.background(if (playbackSpeed == 1.0f) MaterialTheme.colorScheme.surface else Color.Transparent).padding(6.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("1.5x", modifier = Modifier.clickable { viewModel.setPlaybackSpeed(1.5f) }.background(if (playbackSpeed == 1.5f) MaterialTheme.colorScheme.surface else Color.Transparent).padding(6.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("2x", modifier = Modifier.clickable { viewModel.setPlaybackSpeed(2.0f) }.background(if (playbackSpeed == 2.0f) MaterialTheme.colorScheme.surface else Color.Transparent).padding(6.dp))
                        }

                        // Done and delete inside Sheet
                        Row {
                            IconButton(onClick = { viewModel.toggleFavorite(liveItem) }) {
                                Icon(if (liveItem.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, contentDescription = null, tint = Color.Red)
                            }
                            IconButton(onClick = {
                                viewModel.playRecording(liveItem)
                            }) {
                                Icon(if (playingId == liveItem.id) Icons.Filled.PauseCircle else Icons.Filled.PlayCircle, contentDescription = null, modifier = Modifier.size(36.dp), tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- RECORDING SINGLE ITEM DECORATOR CARD ---
@Composable
fun RecordingItemCard(
    item: RecordingEntity,
    isPlaying: Boolean,
    lang: String,
    onClickPlay: () -> Unit,
    onFavoriteClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onSelectDetails: () -> Unit
) {
    val formattedDuration = String.format("%02d:%02d", item.durationSeconds / 60, item.durationSeconds % 60)
    val formattedDate = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(item.timestamp))
    val sizeMb = String.format("%.2f MB", item.sizeBytes.toFloat() / (1024f * 1024f))

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelectDetails() }
            .testTag("recording_item_${item.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icon representing Type
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (item.type == "CALL") MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (item.type == "CALL") Icons.Filled.PhoneInTalk else Icons.Filled.SettingsVoice,
                    contentDescription = null,
                    tint = if (item.type == "CALL") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$formattedDate  •  $sizeMb (${Translations.get(item.audioQuality.lowercase(), lang)})",
                    fontSize = 11.sp,
                    color = Color.Gray
                )

                // Optional tag
                item.folderTag?.let { tag ->
                    Box(
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(tag, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
            IconButton(onClick = onFavoriteClick) {
                Icon(
                    imageVector = if (item.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = null,
                    tint = if (item.isFavorite) Color.Red else Color.LightGray
                )
            }
            IconButton(onClick = onClickPlay) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.PauseCircleFilled else Icons.Filled.PlayCircleFilled,
                    contentDescription = "Play/Pause",
                    modifier = Modifier.size(36.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onDeleteClick) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete file", tint = Color.LightGray)
            }
        }
    }
}
}

// --- TEXT AND SPEECH (TTS + GEMINI SPEECH TO TEXT AR/EN) TAB ---
@Composable
fun TextsAndTtsTab(
    viewModel: RecorderViewModel,
    lang: String,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var textInputForTts by remember { mutableStateOf("") }
    var subTabSelection by remember { mutableStateOf(0) } // 0: Speech to Text, 1: Text to Speech
    val recordings by viewModel.recordings.collectAsState()
    val transcribingId by viewModel.transcribingId.collectAsState()
    val ttsSpeaking by viewModel.ttsSpeaking.collectAsState()
    val ttsLanguage by viewModel.ttsLanguage.collectAsState()

    var selectedRecordingIdForStt by remember { mutableStateOf<Long?>(null) }
    var editModeStt by remember { mutableStateOf(false) }
    var editedSttText by remember { mutableStateOf("") }

    val activeSttRecording = recordings.firstOrNull { it.id == selectedRecordingIdForStt }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = Translations.get("tab_text", lang),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Toggle Switch buttons
        TabRow(selectedTabIndex = subTabSelection) {
            Tab(selected = subTabSelection == 0, onClick = { subTabSelection = 0 }) {
                Text(
                    text = Translations.get("transcribe", lang),
                    modifier = Modifier.padding(12.dp),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
            Tab(selected = subTabSelection == 1, onClick = { subTabSelection = 1 }) {
                Text(
                    text = Translations.get("tts", lang),
                    modifier = Modifier.padding(12.dp),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (subTabSelection == 0) {
            // Speech To Text (STT) Tab Section
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(
                        text = "تفاصيل تحويل الصوت إلى نص / Speech to Text",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = Translations.get("transcribe_hint", lang),
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                }

                item {
                    // Pick a record dropdown representation
                    Text("اختر تسجيل من القائمة أدناه لتفريغه صوتياً:", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            if (recordings.isEmpty()) {
                                Text("لا يوجد سجلات متاحة حتى الآن.", modifier = Modifier.padding(12.dp), color = Color.Gray)
                            } else {
                                recordings.forEach { recItem ->
                                    val isSelected = selectedRecordingIdForStt == recItem.id
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { selectedRecordingIdForStt = recItem.id }
                                            .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                            .padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(recItem.title, fontWeight = FontWeight.SemiBold)
                                        Text(if (recItem.transcription != null) "✓ مفرغ" else "غير مفرغ", fontSize = 11.sp, color = Color.LightGray)
                                    }
                                }
                            }
                        }
                    }
                }

                activeSttRecording?.let { selectedRec ->
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("تفاصيل التسجيل المحدد: ${selectedRec.title}", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)

                                Divider()

                                if (transcribingId == selectedRec.id) {
                                    // Live loading indicator
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        CircularProgressIndicator()
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text("جاري قراءة الملف وتفريغه بواسطة ذكاء الاصطناعي... / Gemini SDK", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                    }
                                } else {
                                    if (selectedRec.transcription != null) {
                                        if (editModeStt) {
                                            OutlinedTextField(
                                                value = editedSttText,
                                                onValueChange = { editedSttText = it },
                                                modifier = Modifier.fillMaxWidth(),
                                                maxLines = 10
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Button(onClick = {
                                                    viewModel.saveEditedTranscription(selectedRec.id, editedSttText)
                                                    editModeStt = false
                                                    onToast("تم حفظ التعديلات")
                                                }) {
                                                    Text("حفظ")
                                                }
                                                Button(onClick = { editModeStt = false }, colors = ButtonDefaults.buttonColors(containerColor = Color.LightGray)) {
                                                    Text("إلغاء")
                                                }
                                            }
                                        } else {
                                            Text(
                                                text = selectedRec.transcription,
                                                style = MaterialTheme.typography.bodyLarge,
                                                modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(12.dp)
                                            )

                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Button(onClick = {
                                                    editedSttText = selectedRec.transcription
                                                    editModeStt = true
                                                }) {
                                                    Icon(Icons.Filled.Edit, null)
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(Translations.get("edit_transcription", lang))
                                                }
                                                Button(onClick = {
                                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                                    val clip = android.content.ClipData.newPlainText("Transcription", selectedRec.transcription)
                                                    clipboard.setPrimaryClip(clip)
                                                    onToast("تم نسخ النص إلى الحافظة!")
                                                }) {
                                                    Icon(Icons.Filled.ContentCopy, null)
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(Translations.get("copy_text", lang))
                                                }
                                            }
                                        }
                                    } else {
                                        Text(
                                            text = Translations.get("transcription_empty", lang),
                                            color = Color.Gray,
                                            style = MaterialTheme.typography.bodySmall
                                        )

                                        // Call Gemini Transcription button
                                        Button(
                                            onClick = {
                                                viewModel.transcribeRecording(selectedRec, "ar")
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(Icons.Filled.AutoAwesome, null)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("توليد النص باستخدام الذكاء الاصطناعي (العربية)")
                                        }

                                        Spacer(modifier = Modifier.height(4.dp))

                                        OutlinedButton(
                                            onClick = {
                                                viewModel.transcribeRecording(selectedRec, "en")
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(Icons.Filled.AutoAwesome, null)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Generate English Transcription (Gemini API)")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Text To Speech (TTS) Tab Section
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                item {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = Translations.get("tts", lang),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = Translations.get("tts_hint", lang),
                            fontSize = 11.sp,
                            color = Color.Gray
                        )
                    }
                }

                item {
                    OutlinedTextField(
                        value = textInputForTts,
                        onValueChange = { textInputForTts = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .testTag("tts_text_box"),
                        placeholder = { Text("اكتب النص الذي ترغب في تحويله إلى صوت هنا... Write text here to convert to voice...") },
                        maxLines = 10
                    )
                }

                item {
                    // Language picker
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = { viewModel.setTtsLanguage("ar") },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (ttsLanguage == "ar") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                            )
                        ) {
                            Text("اللغة العربية", color = if (ttsLanguage == "ar") Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
                        }

                        Button(
                            onClick = { viewModel.setTtsLanguage("en") },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (ttsLanguage == "en") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                            )
                        ) {
                            Text("English Language", color = if (ttsLanguage == "en") Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = {
                                if (ttsSpeaking) {
                                    viewModel.stopSpeaking()
                                } else {
                                    viewModel.speakText(textInputForTts)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(if (ttsSpeaking) Icons.Filled.Stop else Icons.Filled.PlayArrow, null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (ttsSpeaking) "توقف / Stop" else "استمع / Listen")
                        }

                        Button(
                            onClick = {
                                if (textInputForTts.isNotBlank()) {
                                    viewModel.convertTextToAudioFileAndSave(
                                        text = textInputForTts,
                                        title = "تحويل قراءة نصية ${System.currentTimeMillis() % 1000}"
                                    )
                                    onToast(Translations.get("saved_successfully", lang))
                                    textInputForTts = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                            modifier = Modifier.weight(1f),
                            enabled = textInputForTts.isNotBlank()
                        ) {
                            Icon(Icons.Filled.Save, null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(Translations.get("save_to_audio", lang))
                        }
                    }
                }
            }
        }
    }
}

// --- SETTINGS AND SECURITY PRIVACY LOCK TAB ---
@Composable
fun SettingsTab(
    viewModel: RecorderViewModel,
    lang: String,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val appPin by viewModel.appPin.collectAsState()

    var editingPin by remember { mutableStateOf("") }
    var isPinSetupVisible by remember { mutableStateOf(false) }

    var overlayState by remember { mutableStateOf(android.provider.Settings.canDrawOverlays(context)) }
    var isAccessibilityEnabled by remember { mutableStateOf(false) }

    fun checkAccessibility(ctx: android.content.Context): Boolean {
        try {
            val enabled = android.provider.Settings.Secure.getInt(ctx.contentResolver, android.provider.Settings.Secure.ACCESSIBILITY_ENABLED, 0)
            if (enabled == 1) {
                val service = android.provider.Settings.Secure.getString(ctx.contentResolver, android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
                return service != null && service.contains(ctx.packageName)
            }
        } catch (e: Exception) {
            // fallback
        }
        return false
    }

    LaunchedEffect(Unit) {
        while (true) {
            overlayState = android.provider.Settings.canDrawOverlays(context)
            isAccessibilityEnabled = checkAccessibility(context)
            kotlinx.coroutines.delay(1000)
        }
    }

    // Handlers for permissions
    val micGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    val notifGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    val contactsGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

    var micState by remember { mutableStateOf(micGranted) }
    var notifState by remember { mutableStateOf(notifGranted) }
    var contactsState by remember { mutableStateOf(contactsGranted) }

    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        micState = isGranted
        onToast(if (isGranted) "تم تفعيل المايك" else "تم الرفض")
    }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        notifState = isGranted
        onToast(if (isGranted) "تم تفعيل الإشعارات" else "تم الرفض")
    }

    val contactsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        contactsState = isGranted
        onToast(if (isGranted) "تم تفعيل جهات الاتصال" else "تم الرفض")
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = Translations.get("tab_settings", lang),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(4.dp))
        }

        item {
            // PIN Lock setting panel
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Security, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(Translations.get("security_lock", lang), fontWeight = FontWeight.Bold)
                    }

                    Text(Translations.get("security_lock_desc", lang), fontSize = 11.sp, color = Color.Gray)

                    if (appPin.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("حالة القفل: ✓ نشط (مفعل)", color = Color.Green, fontWeight = FontWeight.Bold)
                            Button(
                                onClick = {
                                    viewModel.setSecurityPin("")
                                    onToast("تم تعطيل قفل التطبيق")
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            ) {
                                Text("تعطيل القفل")
                            }
                        }
                    } else {
                        Button(onClick = { isPinSetupVisible = !isPinSetupVisible }) {
                            Text(if (isPinSetupVisible) "إغلاق إعدادات القفل" else "إضافة رقم سري PIN جديد")
                        }

                        if (isPinSetupVisible) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = editingPin,
                                    onValueChange = { if (it.length <= 4 && it.all { c -> c.isDigit() }) editingPin = it },
                                    label = { Text("أدخل PIN (4 أرقام)") },
                                    modifier = Modifier.weight(1f),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    visualTransformation = PasswordVisualTransformation()
                                )
                                Button(
                                    onClick = {
                                        if (editingPin.length == 4) {
                                            viewModel.setSecurityPin(editingPin)
                                            onToast("تم تفعيل القفل السري بنجاح!")
                                            editingPin = ""
                                            isPinSetupVisible = false
                                        } else {
                                            onToast("يجب أن يكون الرقم السري 4 أرقام!")
                                        }
                                    }
                                ) {
                                    Text("تأكيد")
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            // Permissions status list
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(Translations.get("permissions", lang), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)

                    // Microphone row
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(Translations.get("mic_perm", lang))
                        if (micState) {
                            Text(Translations.get("granted", lang), color = Color.Green, fontWeight = FontWeight.Bold)
                        } else {
                            Button(onClick = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) }) {
                                Text(Translations.get("grant", lang))
                            }
                        }
                    }

                    // Notification row
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(Translations.get("notif_perm", lang))
                        if (notifState) {
                            Text(Translations.get("granted", lang), color = Color.Green, fontWeight = FontWeight.Bold)
                        } else {
                            Button(onClick = {
                                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onToast("مسموح بها تلقائياً في هذا الإصدار")
                                }
                            }) {
                                Text(Translations.get("grant", lang))
                            }
                        }
                    }

                    // Read Phone State Card check
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("قراءة أسماء جهات الاتصال للتسجيلات")
                        if (contactsState) {
                            Text(Translations.get("granted", lang), color = Color.Green, fontWeight = FontWeight.Bold)
                        } else {
                            Button(onClick = { contactsLauncher.launch(Manifest.permission.READ_CONTACTS) }) {
                                Text(Translations.get("grant", lang))
                            }
                        }
                    }

                    // Overlay System Alert Window check
                    Divider()
                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(Translations.get("overlay_perm", lang), fontWeight = FontWeight.Bold)
                            if (overlayState) {
                                Text(Translations.get("granted", lang), color = Color.Green, fontWeight = FontWeight.Bold)
                            } else {
                                Button(onClick = {
                                    try {
                                        val intent = Intent(
                                            android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                            Uri.parse("package:${context.packageName}")
                                        )
                                        context.startActivity(intent)
                                    } catch (e: Exception) {
                                        try {
                                            val intent = Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
                                            context.startActivity(intent)
                                        } catch (altEx: Exception) {
                                            onToast("لا يمكن فتح الإعدادات تلقائياً. يرجى تفعيلها يدوياً من إعدادات الهاتف.")
                                        }
                                    }
                                }) {
                                    Text(Translations.get("grant", lang))
                                }
                            }
                        }
                        Text(Translations.get("overlay_desc", lang), fontSize = 11.sp, color = Color.Gray)
                    }

                    // Accessibility Service Card check
                    Divider()
                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(Translations.get("accessibility_perm", lang), fontWeight = FontWeight.Bold)
                            if (isAccessibilityEnabled) {
                                Text(Translations.get("granted", lang), color = Color.Green, fontWeight = FontWeight.Bold)
                            } else {
                                Button(onClick = {
                                    try {
                                        val intent = Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)
                                        context.startActivity(intent)
                                    } catch (e: Exception) {
                                        onToast("لا يمكن فتح الإعدادات تلقائياً. يرجى التوجه إلى إعدادات الهاتف -> إمكانية الوصول -> تشغيل خدمة مسجل المكالمات.")
                                    }
                                }) {
                                    Text(Translations.get("grant", lang))
                                }
                            }
                        }
                        Text(Translations.get("accessibility_desc_perm", lang), fontSize = 11.sp, color = Color.Gray)
                    }
                }
            }
        }

        item {
            // General Info Card about App and Backup
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("مسجل المكالمات الذكي - Smart Recorder", fontWeight = FontWeight.Bold)
                    Text("الإصدار: 1.0.0 (بيتا)", fontSize = 11.sp, color = Color.Gray)
                    Text("جميع مذكراتك وتصنيفاتك محفوظة محلياً ومشفرة في قاعدة بيانات آمنة على الهاتف.", fontSize = 11.sp, color = Color.DarkGray)

                    Spacer(modifier = Modifier.height(4.dp))

                    OutlinedButton(
                        onClick = {
                            val uri = Uri.parse("https://ai.studio/build")
                            val intent = Intent(Intent.ACTION_VIEW, uri)
                            context.startActivity(intent)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.CloudUpload, null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("مزامنة ونسخ سحابي اختياري (Cloud Backup)")
                    }
                    
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("تم تطويره بالكامل لدعم مختلف هواتف سامسونج وHONOR وشاومي وغيرها مع التعامل التلقائي مع تحويل مسار الصوت.", fontSize = 11.sp, color = Color.Gray, textAlign = TextAlign.Center)
                }
            }
        }
    }
}
