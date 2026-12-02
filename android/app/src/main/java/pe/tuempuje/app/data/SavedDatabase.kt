package pe.tuempuje.app.data

import android.content.Context
import androidx.room.Dao
import androidx.room.ColumnInfo
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "saved_opportunities", primaryKeys = ["account", "id"])
data class SavedOpportunity(
    val account: String,
    val id: String,
    val ownerId: String = "",
    val title: String = "",
    val organization: String = "",
    val category: String = "",
    val location: String = "",
    val pay: String = "",
    val duration: String = "",
    val description: String = "",
    val requirements: String = "",
    val vacancies: Int = 0,
    val selectedCount: Int = 0,
    val noExperienceRequired: Boolean? = null,
    val workMode: String? = null,
    @ColumnInfo(defaultValue = "''") val publicBusinessName: String = "",
    @ColumnInfo(defaultValue = "''") val publicBusinessSector: String = "",
    @ColumnInfo(defaultValue = "''") val publicBusinessDescription: String = "",
    @ColumnInfo(defaultValue = "''") val metadataJson: String = "",
) {
    fun asOpportunity(): Opportunity? {
        val conditions = runCatching { org.json.JSONObject(metadataJson) }.getOrElse { org.json.JSONObject() }
        return if (title.isBlank()) null else Opportunity(
        id, ownerId, title, organization, category, location, pay, duration,
        description, requirements, vacancies, selectedCount, ownerId == account, noExperienceRequired = noExperienceRequired, workMode = workMode,
        publicBusinessName = publicBusinessName, publicBusinessSector = publicBusinessSector, publicBusinessDescription = publicBusinessDescription,
        cvRequired = conditions.optBoolean("cvRequired"), urgent = conditions.optBoolean("urgent"), inclusive = conditions.optBoolean("inclusive"),
        status = conditions.optString("status", "published"),
        createdAtSeconds = conditions.optLong("createdAtSeconds"), updatedAtSeconds = conditions.optLong("updatedAtSeconds"),
        applicationDeadlineSeconds = if (conditions.has("applicationDeadlineSeconds") && !conditions.isNull("applicationDeadlineSeconds")) conditions.optLong("applicationDeadlineSeconds") else null,
        contractType = conditions.optString("contractType"), jornada = conditions.optString("jornada"), minimumEducation = conditions.optString("minimumEducation"),
        screeningQuestions = runCatching { com.google.gson.Gson().fromJson<List<pe.tuempuje.app.domain.model.ScreeningQuestion>>(conditions.optJSONArray("screeningQuestions")?.toString() ?: "[]", object : com.google.gson.reflect.TypeToken<List<pe.tuempuje.app.domain.model.ScreeningQuestion>>() {}.type) }.getOrDefault(emptyList()),
        experienceMonths = if (conditions.has("experienceMonths") && !conditions.isNull("experienceMonths")) conditions.optInt("experienceMonths") else null,
    )
    }

    companion object {
        fun from(account: String, opportunity: Opportunity) = SavedOpportunity(
            account, opportunity.id, opportunity.ownerId, opportunity.title,
            opportunity.organization, opportunity.category, opportunity.location,
            opportunity.pay, opportunity.duration, opportunity.description,
            opportunity.requirements, opportunity.vacancies, opportunity.selectedCount, opportunity.noExperienceRequired, opportunity.workMode,
            opportunity.publicBusinessName, opportunity.publicBusinessSector, opportunity.publicBusinessDescription,
            org.json.JSONObject().put("inclusive", opportunity.inclusive).put("urgent", opportunity.urgent).put("cvRequired", opportunity.cvRequired).put("status", opportunity.status).put("createdAtSeconds", opportunity.createdAtSeconds)
                .put("updatedAtSeconds", opportunity.updatedAtSeconds).put("applicationDeadlineSeconds", opportunity.applicationDeadlineSeconds)
                .put("contractType", opportunity.contractType).put("jornada", opportunity.jornada)
                .put("screeningQuestions", org.json.JSONArray(com.google.gson.Gson().toJson(opportunity.screeningQuestions)))
                .put("minimumEducation", opportunity.minimumEducation).put("experienceMonths", opportunity.experienceMonths).toString(),
        )
    }
}

@Dao
interface SavedOpportunityDao {
    @Query("SELECT * FROM saved_opportunities WHERE account = :account ORDER BY rowid DESC")
    fun observe(account: String): Flow<List<SavedOpportunity>>

    /** Las últimas guardadas con título, para el widget. */
    @Query("SELECT * FROM saved_opportunities WHERE title != '' ORDER BY rowid DESC LIMIT :limit")
    suspend fun latest(limit: Int): List<SavedOpportunity>

    @Query("SELECT COUNT(*) FROM saved_opportunities")
    suspend fun countAll(): Int

    @Query("SELECT EXISTS(SELECT 1 FROM saved_opportunities WHERE account = :account AND id = :id)")
    suspend fun contains(account: String, id: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(item: SavedOpportunity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun migrate(items: List<SavedOpportunity>)

    @Query("DELETE FROM saved_opportunities WHERE account = :account")
    suspend fun clearAccount(account: String)

    @Query("DELETE FROM saved_opportunities WHERE account = :account AND id = :id")
    suspend fun remove(account: String, id: String)
}

@Database(entities = [SavedOpportunity::class, SavedSearchRecord::class, ApplicationNoteRecord::class, HiddenOpportunityRecord::class], version = 6, exportSchema = false)
abstract class SavedDatabase : RoomDatabase() {
    abstract fun saved(): SavedOpportunityDao
    abstract fun career(): SavedCareerDao

    companion object {
        private val migration1To2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE saved_opportunities ADD COLUMN noExperienceRequired INTEGER")
            }
        }
        private val migration2To3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE saved_opportunities ADD COLUMN workMode TEXT")
                db.execSQL("ALTER TABLE saved_opportunities ADD COLUMN publicBusinessName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE saved_opportunities ADD COLUMN publicBusinessSector TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE saved_opportunities ADD COLUMN publicBusinessDescription TEXT NOT NULL DEFAULT ''")
            }
        }
        private val migration3To4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS saved_searches (account TEXT NOT NULL, id TEXT NOT NULL, payload TEXT NOT NULL, savedAt INTEGER NOT NULL, PRIMARY KEY(account, id))")
                db.execSQL("CREATE TABLE IF NOT EXISTS application_notes (account TEXT NOT NULL, opportunityId TEXT NOT NULL, note TEXT NOT NULL, PRIMARY KEY(account, opportunityId))")
            }
        }
        private val migration4To5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE saved_opportunities ADD COLUMN metadataJson TEXT NOT NULL DEFAULT ''")
            }
        }
        private val migration5To6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) { db.execSQL("CREATE TABLE IF NOT EXISTS hidden_opportunities (account TEXT NOT NULL, id TEXT NOT NULL, PRIMARY KEY(account, id))") }
        }
        @Volatile private var instance: SavedDatabase? = null

        fun get(context: Context): SavedDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, SavedDatabase::class.java, "tuempuje-guardados.db")
                .addMigrations(migration1To2, migration2To3, migration3To4, migration4To5, migration5To6)
                .build().also { instance = it }
        }
    }
}
