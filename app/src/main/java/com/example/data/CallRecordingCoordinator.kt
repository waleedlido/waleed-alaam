package com.example.data

import android.util.Log
import com.example.ui.RecorderViewModel

object CallRecordingCoordinator {
    private var activeViewModel: RecorderViewModel? = null

    fun registerViewModel(viewModel: RecorderViewModel) {
        activeViewModel = viewModel
        Log.d("CallRecordingCoordinator", "ViewModel registered.")
    }

    fun unregisterViewModel() {
        if (activeViewModel != null) {
            activeViewModel = null
            Log.d("CallRecordingCoordinator", "ViewModel unregistered.")
        }
    }

    fun startRecording(customTitle: String?, type: String, contactName: String?) {
        val vm = activeViewModel
        if (vm != null) {
            Log.d("CallRecordingCoordinator", "Starting recording via coordinator. Title: $customTitle, Type: $type, Contact: $contactName")
            vm.startRecording(customTitle, type, contactName)
        } else {
            Log.w("CallRecordingCoordinator", "Cannot start recording: ViewModel is null!")
        }
    }

    fun stopAndSaveRecording(customTitle: String?, type: String, contactName: String?, tag: String?) {
        val vm = activeViewModel
        if (vm != null) {
            Log.d("CallRecordingCoordinator", "Stopping recording via coordinator. Title: $customTitle, Type: $type, Contact: $contactName")
            vm.stopAndSaveRecording(customTitle, type, contactName, tag)
        } else {
            Log.w("CallRecordingCoordinator", "Cannot stop recording: ViewModel is null!")
        }
    }

    fun isRecording(): Boolean {
        return activeViewModel?.isRecording?.value ?: false
    }

    fun isVoipAutoChecked(): Boolean {
        return activeViewModel?.isVoipAutoChecked?.value ?: false
    }

    fun isAutoRecordCallChecked(): Boolean {
        return activeViewModel?.isAutoRecordCallChecked?.value ?: false
    }
}
