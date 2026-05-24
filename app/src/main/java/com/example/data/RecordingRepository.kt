package com.example.data

import kotlinx.coroutines.flow.Flow

class RecordingRepository(private val recordingDao: RecordingDao) {
    val allRecordings: Flow<List<RecordingEntity>> = recordingDao.getAllRecordings()
    val favoriteRecordings: Flow<List<RecordingEntity>> = recordingDao.getFavoriteRecordings()

    suspend fun getRecordingById(id: Long): RecordingEntity? {
        return recordingDao.getRecordingById(id)
    }

    suspend fun insertRecording(recording: RecordingEntity): Long {
        return recordingDao.insertRecording(recording)
    }

    suspend fun updateRecording(recording: RecordingEntity) {
        recordingDao.updateRecording(recording)
    }

    suspend fun deleteRecording(id: Long) {
        recordingDao.deleteRecordingById(id)
    }

    suspend fun toggleFavorite(id: Long, isFavorite: Boolean) {
        recordingDao.updateFavorite(id, isFavorite)
    }

    suspend fun updateTranscription(id: Long, transcription: String) {
        recordingDao.updateTranscription(id, transcription)
    }
}
