package com.example.mobapp.data.local.dao

import androidx.room.*
import com.example.mobapp.data.local.entities.CharacterEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CharacterDao {

    @Query("SELECT * FROM characters ORDER BY id ASC")
    fun getAllCharacters(): Flow<List<CharacterEntity>>

    @Query("SELECT * FROM characters WHERE page = :page ORDER BY id ASC")
    suspend fun getCharactersByPage(page: Int): List<CharacterEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(characters: List<CharacterEntity>)

    @Query("DELETE FROM characters")
    suspend fun clearAll()

    @Query("DELETE FROM characters WHERE page = :page")
    suspend fun deletePage(page: Int)

    @Query("SELECT * FROM characters")
    suspend fun getAllCharactersList(): List<CharacterEntity>

}
