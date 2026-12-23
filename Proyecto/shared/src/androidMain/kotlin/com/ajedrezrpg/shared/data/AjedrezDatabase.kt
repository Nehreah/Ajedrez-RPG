package com.ajedrezrpg.shared.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.ajedrezrpg.shared.domain.words.Captive

@Entity(tableName = "kingdoms")
data class KingdomEntity(
    @PrimaryKey val id: String,
    val name: String,
    val orderId: String,
    val foundedAtEpochMs: Long
)

@Entity(
    tableName = "soldiers",
    foreignKeys = [
        ForeignKey(
            entity = KingdomEntity::class,
            parentColumns = ["id"],
            childColumns = ["kingdomId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["kingdomId"]),
        Index(value = ["kingdomId", "startingSquare"], unique = true)
    ]
)
data class SoldierEntity(
    @PrimaryKey val id: String,
    val kingdomId: String,
    val name: String,
    val baseClassId: String,
    val startingSquare: String,
    val traitsSerialized: String,
    val origin: String,
    val emblemId: String,
    val bioNote: String,
    val isReferenceCharacter: Boolean,
    val sortOrder: Int
)

@Entity(
    tableName = "soldier_appearances",
    primaryKeys = ["soldierId", "soldierClassId"],
    foreignKeys = [
        ForeignKey(
            entity = SoldierEntity::class,
            parentColumns = ["id"],
            childColumns = ["soldierId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["soldierId"])]
)
data class SoldierAppearanceEntity(
    val soldierId: String,
    val soldierClassId: String,
    val armorStyleId: String,
    val insigniaVariant: String
)

@Entity(tableName = "active_match")
data class MatchEntity(
    @PrimaryKey val id: Int = 0,
    val matchId: String,
    val scenarioId: String,
    val initialFen: String,
    val whiteIdsSerialized: String,
    val blackIdsSerialized: String,
    val movesSerialized: String,
    val revision: Long,
    val lastMoveUci: String?,
    val boardFlipped: Boolean,
    val claimedDrawReason: String?
)

@Entity(tableName = "campaign_state")
data class CampaignEntity(
    @PrimaryKey val id: Int = 0,
    val campaignId: String,
    val chapterId: String,
    val status: String,
    val resolution: String?,
    val rosterSerialized: String,
    val chapterStartRosterSerialized: String?,
    val prisonersSerialized: String,
    val chapterStartPrisonersSerialized: String,
    val completedChaptersSerialized: String,
    val battleSerialized: String?,
    val revision: Long
)

@Entity(tableName = "army_progression")
data class ArmyProgressionEntity(
    @PrimaryKey val id: Int = 0,
    val serialized: String
)

@Entity(tableName = "captive_cases")
data class CaseEntity(
    @PrimaryKey val id: String,
    val chapter: String,
    val battle: String,
    val enemy: String,
    val captor: String?,
    val ply: Int,
    val answer: String,
    val clue: String,
    val letters: String
) {
    fun model(): Captive = Captive(
        id = id,
        chapter = chapter,
        battle = battle,
        enemy = enemy,
        captor = captor,
        ply = ply,
        answer = answer,
        clue = clue,
        letters = letters
    )
}

@Dao
interface ProgressionDao {
    @Query("SELECT * FROM army_progression WHERE id = 0 LIMIT 1")
    suspend fun getProgression(): ArmyProgressionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgression(progression: ArmyProgressionEntity)

    @Query("DELETE FROM army_progression")
    suspend fun deleteProgression()
}

@Dao
interface CampaignDao {
    @Query("SELECT * FROM campaign_state WHERE id = 0 LIMIT 1")
    suspend fun getCampaign(): CampaignEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCampaign(state: CampaignEntity)

    @Query("DELETE FROM campaign_state")
    suspend fun deleteCampaign()

    @Query("SELECT name FROM soldiers WHERE id = :id LIMIT 1")
    suspend fun captorName(id: String): String?

    @Query("SELECT * FROM captive_cases ORDER BY rowid ASC")
    suspend fun allCases(): List<CaseEntity>

    @Query("SELECT * FROM captive_cases WHERE id = :id LIMIT 1")
    suspend fun caseById(id: String): CaseEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCases(cases: List<CaseEntity>)

    @Query("UPDATE captive_cases SET letters = :letters WHERE id = :id")
    suspend fun updateLetters(id: String, letters: String)

    @Query("DELETE FROM captive_cases")
    suspend fun deleteAllCases()

    @Transaction
    suspend fun commitCampaign(state: CampaignEntity?, cases: List<CaseEntity>) {
        if (state != null) upsertCampaign(state)
        if (cases.isNotEmpty()) insertCases(cases)
    }

    @Transaction
    suspend fun applyLetter(id: String, letter: String): CaseEntity {
        val current = caseById(id) ?: error("Expediente no encontrado: $id")
        val c = letter.firstOrNull() ?: return current
        val updated = current.model().guess(c)
        if (updated.letters != current.letters) {
            updateLetters(id, updated.letters)
            return current.copy(letters = updated.letters)
        }
        return current
    }

    @Transaction
    suspend fun resetCampaign() {
        deleteCampaign()
        deleteAllCases()
    }
}

@Dao
interface KingdomDao {
    @Query("SELECT * FROM kingdoms LIMIT 1")
    suspend fun getKingdom(): KingdomEntity?

    @Query("SELECT * FROM soldiers WHERE kingdomId = :kingdomId ORDER BY sortOrder ASC")
    suspend fun getSoldiers(kingdomId: String): List<SoldierEntity>

    @Query(
        """
        SELECT a.* FROM soldier_appearances a
        INNER JOIN soldiers s ON s.id = a.soldierId
        WHERE s.kingdomId = :kingdomId
        """
    )
    suspend fun getAppearancesForKingdom(kingdomId: String): List<SoldierAppearanceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertKingdom(kingdom: KingdomEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSoldiers(soldiers: List<SoldierEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAppearances(appearances: List<SoldierAppearanceEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAppearance(appearance: SoldierAppearanceEntity)

    @Query("UPDATE kingdoms SET orderId = :orderId WHERE id = :kingdomId")
    suspend fun updateOrder(kingdomId: String, orderId: String)

    @Query("UPDATE soldiers SET name = :newName WHERE id = :soldierId")
    suspend fun renameSoldier(soldierId: String, newName: String)

    @Query("DELETE FROM kingdoms")
    suspend fun deleteAllKingdoms()

    @Transaction
    suspend fun replaceKingdomAtomically(
        kingdom: KingdomEntity,
        soldiers: List<SoldierEntity>,
        appearances: List<SoldierAppearanceEntity>
    ) {
        upsertKingdom(kingdom)
        upsertSoldiers(soldiers)
        upsertAppearances(appearances)
    }
}

@Dao
interface MatchDao {
    @Query("SELECT * FROM active_match WHERE id = 0 LIMIT 1")
    suspend fun getActiveMatch(): MatchEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertActiveMatch(match: MatchEntity)

    @Query("DELETE FROM active_match")
    suspend fun deleteActiveMatch()
}

@Database(
    entities = [
        KingdomEntity::class,
        SoldierEntity::class,
        SoldierAppearanceEntity::class,
        MatchEntity::class,
        CampaignEntity::class,
        ArmyProgressionEntity::class,
        CaseEntity::class
    ],
    version = 5,
    exportSchema = true
)
abstract class AjedrezDatabase : RoomDatabase() {
    abstract fun kingdomDao(): KingdomDao
    abstract fun matchDao(): MatchDao
    abstract fun campaignDao(): CampaignDao
    abstract fun progressionDao(): ProgressionDao

    companion object {
        private const val DATABASE_NAME = "ajedrez_rpg.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `active_match` (
                        `id` INTEGER NOT NULL,
                        `matchId` TEXT NOT NULL,
                        `scenarioId` TEXT NOT NULL,
                        `initialFen` TEXT NOT NULL,
                        `whiteIdsSerialized` TEXT NOT NULL,
                        `blackIdsSerialized` TEXT NOT NULL,
                        `movesSerialized` TEXT NOT NULL,
                        `revision` INTEGER NOT NULL,
                        `lastMoveUci` TEXT,
                        `boardFlipped` INTEGER NOT NULL,
                        `claimedDrawReason` TEXT,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `campaign_state` (
                        `id` INTEGER NOT NULL,
                        `campaignId` TEXT NOT NULL,
                        `chapterId` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `resolution` TEXT,
                        `rosterSerialized` TEXT NOT NULL,
                        `chapterStartRosterSerialized` TEXT,
                        `prisonersSerialized` TEXT NOT NULL,
                        `chapterStartPrisonersSerialized` TEXT NOT NULL,
                        `completedChaptersSerialized` TEXT NOT NULL,
                        `battleSerialized` TEXT,
                        `revision` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `army_progression` (
                        `id` INTEGER NOT NULL,
                        `serialized` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS captive_cases (
                        id TEXT PRIMARY KEY NOT NULL,
                        chapter TEXT NOT NULL,
                        battle TEXT NOT NULL,
                        enemy TEXT NOT NULL,
                        captor TEXT,
                        ply INTEGER NOT NULL,
                        answer TEXT NOT NULL,
                        clue TEXT NOT NULL,
                        letters TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun create(context: Context): AjedrezDatabase =
            Room.databaseBuilder(
                context = context.applicationContext,
                klass = AjedrezDatabase::class.java,
                name = DATABASE_NAME
            )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                .build()
    }
}
