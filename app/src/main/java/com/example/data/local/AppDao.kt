package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {

    @Query("SELECT * FROM launched_coins")
    fun observeLaunchedCoins(): Flow<List<LaunchedCoinEntity>>

    @Query("SELECT * FROM launched_coins")
    suspend fun getAllLaunchedCoins(): List<LaunchedCoinEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLaunchedCoins(coins: List<LaunchedCoinEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLaunchedCoin(coin: LaunchedCoinEntity)

    @Query("SELECT * FROM bought_coins")
    fun observeBoughtCoins(): Flow<List<BoughtCoinEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBoughtCoin(coin: BoughtCoinEntity)

    @Query("SELECT * FROM cost_basis WHERE compositeKey = :key LIMIT 1")
    suspend fun getCostBasis(key: String): CostBasisEntity?

    @Query("SELECT * FROM cost_basis")
    suspend fun getAllCostBasis(): List<CostBasisEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCostBasis(entity: CostBasisEntity)

    @Query("SELECT * FROM local_trades WHERE tokenAddressKey = :tokenKey ORDER BY ts DESC LIMIT 40")
    suspend fun getLocalTrades(tokenKey: String): List<LocalTradeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLocalTrade(trade: LocalTradeEntity)

    @Query("SELECT * FROM limit_orders ORDER BY createdAt DESC")
    fun observeLimitOrders(): Flow<List<LimitOrderEntity>>

    @Query("SELECT * FROM limit_orders WHERE status = 'OPEN' ORDER BY createdAt DESC")
    suspend fun getOpenLimitOrders(): List<LimitOrderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLimitOrder(order: LimitOrderEntity): Long

    @Query("UPDATE limit_orders SET status = :status, filledAt = :filledAt WHERE id = :id")
    suspend fun updateLimitOrderStatus(id: Long, status: String, filledAt: Long)

    @Query("DELETE FROM limit_orders WHERE id = :id")
    suspend fun deleteLimitOrder(id: Long)
}
