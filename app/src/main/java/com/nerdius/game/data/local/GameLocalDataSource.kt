package com.nerdius.game.data.local

import android.content.Context
import com.nerdius.game.data.model.GameData
import com.nerdius.game.data.model.TutorialData
import com.nerdius.game.data.model.UserSettings
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/** Save files for one player. The guest keeps the original file names so existing saves carry over. */
class GameLocalDataSource(private val context: Context, userKey: String = AccountStore.GUEST) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    private val suffix = if (userKey == AccountStore.GUEST) "" else "_$userKey"
    private val gameFile = File(context.filesDir, "game_state$suffix.json")
    private val settingsFile = File(context.filesDir, "user_settings$suffix.json")

    fun loadGameData(): GameData {
        return try {
            if (gameFile.exists()) {
                val content = gameFile.readText()
                json.decodeFromString<GameData>(content)
            } else {
                val initial = GameData(
                    expeditions = mutableListOf(TutorialData.createTutorialExpedition())
                )
                saveGameData(initial)
                initial
            }
        } catch (e: Exception) {
            e.printStackTrace()
            val fallback = GameData(
                expeditions = mutableListOf(TutorialData.createTutorialExpedition())
            )
            saveGameData(fallback)
            fallback
        }
    }

    fun saveGameData(gameData: GameData) {
        try {
            val content = json.encodeToString(gameData)
            gameFile.writeText(content)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun loadUserSettings(): UserSettings {
        return try {
            if (settingsFile.exists()) {
                val content = settingsFile.readText()
                json.decodeFromString<UserSettings>(content)
            } else {
                val initial = UserSettings()
                saveUserSettings(initial)
                initial
            }
        } catch (e: Exception) {
            UserSettings()
        }
    }

    fun saveUserSettings(settings: UserSettings) {
        try {
            val content = json.encodeToString(settings)
            settingsFile.writeText(content)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
