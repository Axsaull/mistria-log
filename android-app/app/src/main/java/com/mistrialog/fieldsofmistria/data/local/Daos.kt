package com.mistrialog.fieldsofmistria.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FarmSaveDao {
    @Query("SELECT * FROM farm_saves ORDER BY id ASC")
    fun observeAllSaves(): Flow<List<FarmSaveEntity>>

    @Query("SELECT * FROM farm_saves WHERE id = :saveId LIMIT 1")
    fun observeSave(saveId: Long): Flow<FarmSaveEntity?>

    @Query("SELECT * FROM farm_saves WHERE id = :saveId LIMIT 1")
    suspend fun getSaveById(saveId: Long): FarmSaveEntity?

    @Query("SELECT * FROM farm_saves ORDER BY id ASC LIMIT 1")
    suspend fun getFirstSave(): FarmSaveEntity?

    @Query("SELECT COUNT(*) FROM farm_saves")
    suspend fun countSaves(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSave(save: FarmSaveEntity): Long

    @Update
    suspend fun updateSave(save: FarmSaveEntity)

    @Query("DELETE FROM farm_saves WHERE id = :saveId")
    suspend fun deleteSaveById(saveId: Long)
}

@Dao
interface CustomGoalDao {
    @Query("SELECT * FROM custom_goals WHERE saveId = :saveId ORDER BY done ASC, createdAt DESC")
    fun observeGoalsForSave(saveId: Long): Flow<List<CustomGoalEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoal(goal: CustomGoalEntity): Long

    @Query("UPDATE custom_goals SET done = :done WHERE id = :goalId")
    suspend fun setGoalDone(goalId: Long, done: Boolean)

    @Query("DELETE FROM custom_goals WHERE id = :goalId")
    suspend fun deleteGoalById(goalId: Long)
}

@Dao
interface StaticCatalogDao {
    @Query("SELECT * FROM static_catalog_cache WHERE id = 1 LIMIT 1")
    suspend fun getCatalog(): StaticCatalogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCatalog(entity: StaticCatalogEntity)
}
