package com.sipun.sonora.domain

interface MusicRepository {
    suspend fun songs(): List<Song>
}
