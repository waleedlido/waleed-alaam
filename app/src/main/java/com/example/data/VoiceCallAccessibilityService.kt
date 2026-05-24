package com.example.data

import android.accessibilityservice.AccessibilityService
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class VoiceCallAccessibilityService : AccessibilityService() {

    private var isCallRecordingActive = false
    private var activeContactName: String? = null
    private var activeCallType: String? = null // "WhatsApp", "Messenger", "Phone"
    private var activeCallPackage: String? = null

    // For debouncing/cushioning transient UI changes or screen refreshes
    private var noCallDetectedCount = 0
    private val DEBOUNCE_THRESHOLD = 3 // Call must be absent for 3 ticks before stopping

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        val packageName = event.packageName?.toString() ?: return

        // Verify if it's one of the target packages
        val isWhatsApp = packageName.contains("com.whatsapp")
        val isMessenger = packageName.contains("com.facebook.orca")
        val isDialer = packageName.contains("dialer") || 
                       packageName.contains("phone") || 
                       packageName.contains("telecom") || 
                       packageName.contains("telephony") ||
                       packageName.contains("sec.android.app.dialertab") || // Samsung
                       packageName.contains("contacts")

        if (!isWhatsApp && !isMessenger && !isDialer) {
            // If another app is opened while call recording was active, check if dialer/voip is still running
            if (isCallRecordingActive) {
                checkAndDebounceCallEnded()
            }
            return
        }

        // Search the node hierarchy for text values
        val rootNode = try { rootInActiveWindow } catch (e: Exception) { null }
        if (rootNode == null) {
            if (isCallRecordingActive) {
                checkAndDebounceCallEnded()
            }
            return
        }

        val allTexts = mutableListOf<String>()
        try {
            extractAllTexts(rootNode, allTexts, 0)
        } catch (e: Exception) {
            Log.e("VoiceCallService", "Error extracting texts from hierarchy", e)
        } finally {
            try {
                rootNode.recycle()
            } catch (e: Exception) {
                // ignore
            }
        }

        // Analyze if there is an active call occurring based on on-screen texts
        val callType = when {
            isWhatsApp -> "WhatsApp"
            isMessenger -> "Messenger"
            isDialer -> "Phone"
            else -> "Unknown"
        }

        val isCallActive = detectCallStatus(allTexts, callType)

        if (isCallActive) {
            noCallDetectedCount = 0 // Reset debounce counter
            
            // Extract the contact name
            val contactName = extractContactName(allTexts, callType) ?: "جهة اتصال مكالمة"

            // Check if recording is enabled for this type of call
            val isVoipAuto = CallRecordingCoordinator.isVoipAutoChecked()
            val isAutoPhone = CallRecordingCoordinator.isAutoRecordCallChecked()

            val shouldRecord = (isWhatsApp || isMessenger) && isVoipAuto || isDialer && isAutoPhone

            if (shouldRecord) {
                if (!isCallRecordingActive && !CallRecordingCoordinator.isRecording()) {
                    // Trigger recording start!
                    activeContactName = contactName
                    activeCallType = callType
                    activeCallPackage = packageName
                    isCallRecordingActive = true

                    val appLabel = if (callType == "WhatsApp") "واتساب" else if (callType == "Messenger") "ماسنجر" else "الهاتف"
                    val customTitle = "مكالمة $appLabel - $contactName"

                    Log.d("VoiceCallService", "Auto-start call recording initiated: $customTitle")
                    CallRecordingCoordinator.startRecording(customTitle, "CALL", contactName)
                } else if (isCallRecordingActive && contactName != "جهة اتصال مكالمة" && contactName != activeContactName) {
                    // Update contact name if dynamically detected better during the call
                    activeContactName = contactName
                    Log.d("VoiceCallService", "Dynamically updated active contact name to: $contactName")
                }
            }
        } else {
            if (isCallRecordingActive) {
                checkAndDebounceCallEnded()
            }
        }
    }

    private fun checkAndDebounceCallEnded() {
        noCallDetectedCount++
        if (noCallDetectedCount >= DEBOUNCE_THRESHOLD) {
            Log.d("VoiceCallService", "Call ended detected (threshold met). Stopping auto-recording.")
            val appLabel = if (activeCallType == "WhatsApp") "واتساب" else if (activeCallType == "Messenger") "ماسنجر" else "الهاتف"
            val finalContact = activeContactName ?: "غير معروف"
            CallRecordingCoordinator.stopAndSaveRecording(
                customTitle = "مكالمة $appLabel - $finalContact",
                type = "CALL",
                contactName = finalContact,
                tag = "مكالمة"
            )
            isCallRecordingActive = false
            activeContactName = null
            activeCallType = null
            activeCallPackage = null
            noCallDetectedCount = 0
        }
    }

    private fun extractAllTexts(node: AccessibilityNodeInfo?, output: MutableList<String>, depth: Int) {
        if (node == null || depth > 40) return
        try {
            val nodeText = node.text?.toString()?.trim()
            if (!nodeText.isNullOrEmpty()) {
                output.add(nodeText)
            }
        } catch (e: Exception) {
            // Safe fallback for unattached or already recycled nodes
        }

        val count = try { node.childCount } catch (e: Exception) { 0 }
        for (i in 0 until count) {
            val child = try { node.getChild(i) } catch (e: Exception) { null }
            if (child != null) {
                extractAllTexts(child, output, depth + 1)
                try {
                    child.recycle()
                } catch (e: Exception) {
                    // ignore
                }
            }
        }
    }

    private fun hasCallTimer(texts: List<String>): Boolean {
        val calendar = java.util.Calendar.getInstance()
        val hour12 = calendar.get(java.util.Calendar.HOUR)
        val hour24 = calendar.get(java.util.Calendar.HOUR_OF_DAY)
        val minute = calendar.get(java.util.Calendar.MINUTE)
        
        val clockStr1 = String.format("%02d:%02d", hour12, minute)
        val clockStr2 = String.format("%d:%02d", hour12, minute)
        val clockStr3 = String.format("%02d:%02d", hour24, minute)
        val clockStr4 = String.format("%d:%02d", hour24, minute)
        val clockStrings = listOf(clockStr1, clockStr2, clockStr3, clockStr4)

        val timerRegex = Regex(".*\\b\\d{1,2}:\\d{2}\\b.*")
        for (text in texts) {
            val trimmed = text.trim()
            if (timerRegex.matches(trimmed)) {
                // If it matches system status clock time, ignore it
                if (clockStrings.any { trimmed.contains(it) }) continue
                return true
            }
        }
        return false
    }

    private fun detectCallStatus(texts: List<String>, callType: String): Boolean {
        // High confidence and initiation keywords to start recording immediately ("على طول")
        val callKeywords = listOf(
            // English
            "ringing", "calling", "incoming", "outgoing", "active call", "ongoing", "ongoing call", "dialing", "voice call", "video call", "call state", "connected", "speaker on",
            // Arabic
            "رنين", "اتصال", "جاري الاتصال", "مكالمة واردة", "مكالمة صادرة", "مكالمة نشطة", "مكالمة جارية", "مكالمة فيديو", "مكالمة صوتية", "يرن", "جاري", "متصل", "نشطة", "جارية", "جاري التحدث"
        )

        for (t in texts) {
            val lower = t.lowercase()
            for (kw in callKeywords) {
                if (lower.contains(kw)) {
                    return true
                }
            }
        }

        // Extremely reliable fallback: If we see a call duration timer counting up (e.g. 00:01, 1:24) on WhatsApp or Dialer,
        // it means the call has been answered and is fully active!
        if (hasCallTimer(texts)) {
            return true
        }

        return false
    }

    private fun extractContactName(texts: List<String>, callType: String): String? {
        val excludedKeywords = listOf(
            // Call states and commands to exclude
            "ringing", "calling", "incoming", "outgoing", "ongoing", "dialing", "voice call", "video call", "mute", "speaker", "bluetooth",
            "keypad", "hold", "audio", "whatsapp", "messenger", "facebook", "add", "00:", "01:", "02:", "03:", "04:", "05:", "06:", "07:", "08:", "09:",
            "رنين", "اتصال", "جاري", "الواردة", "الصادرة", "نشطة", "مكالمة", "فيديو", "صوتية", "يرن", "كتم", "مكبر", "بلوتوث", "لوحة", "المفاتيح", "انتظار", "إضافة",
            "سماعة", "مغلق", "واتساب", "ماسنجر", "تنبيه", "تفعيل"
        )

        // Find the first non-empty text that doesn't contain digits or excluded keywords, and is of reasonable length
        for (text in texts) {
            val trimmed = text.trim()
            if (trimmed.length < 3) continue
            
            // Exclude strings containing digits (phone numbers are fine if they are raw, but usually contact names don't have numbers)
            if (trimmed.any { it.isDigit() } && !trimmed.startsWith("+")) continue

            val lowerText = trimmed.lowercase()
            var containsExcluded = false
            for (ex in excludedKeywords) {
                if (lowerText.contains(ex)) {
                    containsExcluded = true
                    break
                }
            }
            if (!containsExcluded) {
                // Highly probable to be the contact name!
                return trimmed
            }
        }

        return null
    }

    override fun onInterrupt() {
        Log.d("VoiceCallService", "Accessibility service interrupted.")
    }
}
