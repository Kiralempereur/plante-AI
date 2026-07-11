package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.PlantAnalysis
import com.example.data.model.PlantCorrection
import kotlinx.coroutines.flow.Flow

@Dao
interface PlantAnalysisDao {
    @Query("SELECT * FROM plant_analyses ORDER BY analyzedAt DESC")
    fun getAllAnalyses(): Flow<List<PlantAnalysis>>

    @Query("SELECT * FROM plant_analyses WHERE isFavorite = 1 ORDER BY analyzedAt DESC")
    fun getFavoriteAnalyses(): Flow<List<PlantAnalysis>>

    @Query("SELECT * FROM plant_analyses WHERE id = :id LIMIT 1")
    suspend fun getAnalysisById(id: String): PlantAnalysis?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnalysis(analysis: PlantAnalysis)

    @Update
    suspend fun updateAnalysis(analysis: PlantAnalysis)

    @Query("UPDATE plant_analyses SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun updateFavoriteStatus(id: String, isFavorite: Boolean)

    @Delete
    suspend fun deleteAnalysis(analysis: PlantAnalysis)

    @Query("DELETE FROM plant_analyses WHERE id = :id")
    suspend fun deleteAnalysisById(id: String)

    @Query("DELETE FROM plant_analyses")
    suspend fun clearAll()

    @Query("UPDATE plant_analyses SET verificationStatus = :status WHERE id = :id")
    suspend fun updateVerificationStatus(id: String, status: String)

    // --- Corrections memory ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCorrection(correction: PlantCorrection)

    @Query("SELECT * FROM plant_corrections WHERE originalKey = :key ORDER BY createdAt DESC LIMIT 1")
    suspend fun getCorrectionByKey(key: String): PlantCorrection?

    @Query("UPDATE plant_corrections SET verified = :verified WHERE correctedScientificName = :sci")
    suspend fun markCorrectionVerified(sci: String, verified: Boolean)
}
