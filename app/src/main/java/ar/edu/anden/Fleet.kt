package ar.edu.anden

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.google.gson.JsonElement
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET

data class Robot(val id: String, val sector: String, val battery: Int)

data class RobotResponse(val id: String?, val sector: String?, val battery: JsonElement?)

interface FleetApi {
    @GET("fleet") suspend fun read(): List<RobotResponse?>
}

class InvalidRound(message: String) : Exception(message)

class FleetStore(context: Context) : SQLiteOpenHelper(context, "anden.db", null, 2) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE fleet(id TEXT PRIMARY KEY, sector TEXT NOT NULL, battery INTEGER NOT NULL)")
        db.execSQL("INSERT INTO fleet VALUES ('DEMO-01','Taller (muestra)',68)")
        createReviews(db)
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) createReviews(db)
    }

    private fun createReviews(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE reviews(robot_id TEXT NOT NULL PRIMARY KEY)")
    }

    fun reviewedIds(): Set<String> = readableDatabase.query(
        "reviews", arrayOf("robot_id"), null, null, null, null, null
    ).use { cursor ->
        buildSet { while (cursor.moveToNext()) add(cursor.getString(0)) }
    }

    fun markReviewed(id: String) {
        val values = ContentValues().apply { put("robot_id", id) }
        writableDatabase.insertWithOnConflict("reviews", null, values, SQLiteDatabase.CONFLICT_IGNORE)
    }

    fun read(): List<Robot> = readableDatabase.rawQuery(
        "SELECT id,sector,battery FROM fleet ORDER BY id", null
    ).use { cursor ->
        buildList {
            while (cursor.moveToNext()) add(Robot(cursor.getString(0), cursor.getString(1), cursor.getInt(2)))
        }
    }

    fun replace(rows: List<Robot>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("fleet", null, null)
            rows.forEach { robot ->
                val values = ContentValues().apply {
                    put("id", robot.id)
                    put("sector", robot.sector)
                    put("battery", robot.battery)
                }
                db.insertOrThrow("fleet", null, values)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }
}

class FleetRepository(context: Context) {
    private val store = FleetStore(context)
    private val api = Retrofit.Builder().baseUrl("http://localhost:8765/")
        .addConverterFactory(GsonConverterFactory.create()).build().create(FleetApi::class.java)

    fun local() = store.read()
    fun reviewedIds() = store.reviewedIds()
    fun markReviewed(id: String) = store.markReviewed(id)

    suspend fun refresh(): List<Robot> {
        val rows = api.read().map { entry ->
            val id = entry?.id?.takeIf { it.isNotBlank() } ?: throw InvalidRound("Unidad sin ID.")
            val value = entry?.battery
            val battery = value?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }
                ?.asString?.toIntOrNull()
            if (battery == null || battery !in 0..100) {
                throw InvalidRound("Batería inválida en $id: ${value ?: "ausente"}; debe ser un entero entre 0 y 100.")
            }
            Robot(id, entry?.sector ?: throw InvalidRound("Unidad $id sin sector."), battery)
        }
        store.replace(rows)
        return local()
    }
    fun close() = store.close()
}
