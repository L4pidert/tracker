package com.diarytasks.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.diarytasks.db.AppDatabase
import java.io.File

/** Каталог данных приложения (вне проекта, переживает переустановку). */
object AppPaths {
    fun dataDir(): File {
        val os = System.getProperty("os.name").lowercase()
        val dir = when {
            "win" in os -> File(System.getenv("APPDATA") ?: System.getProperty("user.home"), "DiaryTasks")
            "mac" in os -> File(System.getProperty("user.home"), "Library/Application Support/DiaryTasks")
            else -> File(System.getProperty("user.home"), ".local/share/diary-tasks")
        }
        dir.mkdirs()
        return dir
    }
}

object DatabaseFactory {
    /** Открывает (или создаёт) базу в каталоге данных приложения. */
    fun create(): AppDatabase {
        val file = File(AppPaths.dataDir(), "diary.db")
        val isNew = !file.exists()
        val driver = JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}")
        if (isNew) {
            AppDatabase.Schema.create(driver)
        } else {
            val current = currentVersion(file)
            val target = AppDatabase.Schema.version
            if (current < target) {
                AppDatabase.Schema.migrate(driver, current, target)
            }
        }
        return AppDatabase(driver)
    }

    /** База в памяти — для юнит-тестов. */
    fun createInMemory(): AppDatabase {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        AppDatabase.Schema.create(driver)
        return AppDatabase(driver)
    }

    private fun currentVersion(file: File): Long {
        java.sql.DriverManager.getConnection("jdbc:sqlite:${file.absolutePath}").use { conn ->
            conn.createStatement().executeQuery("PRAGMA user_version").use { rs ->
                return if (rs.next()) rs.getLong(1) else 0L
            }
        }
    }
}
