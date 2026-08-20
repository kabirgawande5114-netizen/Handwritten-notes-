package com.example.data.repository

import com.example.data.db.NoteDao
import com.example.data.db.NoteEntity
import com.example.data.model.NoteCanvasData
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow

class NoteRepository(private val noteDao: NoteDao) {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val canvasDataAdapter = moshi.adapter(NoteCanvasData::class.java)

    fun getAllNotes(): Flow<List<NoteEntity>> = noteDao.getAllNotes()

    fun searchNotes(query: String): Flow<List<NoteEntity>> =
        if (query.isBlank()) noteDao.getAllNotes() else noteDao.searchNotes(query)

    suspend fun getNoteById(id: Long): NoteEntity? = noteDao.getNoteById(id)

    suspend fun insertNote(note: NoteEntity): Long = noteDao.insertNote(note)

    suspend fun updateNote(note: NoteEntity) = noteDao.updateNote(note)

    suspend fun deleteNoteById(id: Long) = noteDao.deleteNoteById(id)

    fun serializeCanvasData(data: NoteCanvasData): String {
        return try {
            canvasDataAdapter.toJson(data)
        } catch (e: Exception) {
            "{}"
        }
    }

    fun deserializeCanvasData(json: String?): NoteCanvasData {
        if (json.isNullOrBlank()) return NoteCanvasData()
        return try {
            canvasDataAdapter.fromJson(json) ?: NoteCanvasData()
        } catch (e: Exception) {
            NoteCanvasData()
        }
    }
}
