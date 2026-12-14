package com.advika.arrowpuzzle

import android.app.Application
import android.content.Context
import android.os.SystemClock
import androidx.datastore.preferences.core.*
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

private val Context.storage by preferencesDataStore(
    name="arrow_puzzle", corruptionHandler=ReplaceFileCorruptionHandler { emptyPreferences() }
)

data class Options(
    val dots: Boolean = true, val sound: Boolean = true, val haptics: Boolean = true,
    val reduced: Boolean = false, val contrast: Boolean = false, val dark: Boolean = false
)

data class PlayerProfile(val name: String="Player", val avatar: Avatar=Avatar.Fox) {
    companion object {
        const val MAX_NAME=20

        fun restore(name: String?, avatar: String?): PlayerProfile {
            val display=name?.trim()?.takeIf { it.isNotEmpty() && it.codePointCount(0,it.length)<=MAX_NAME }
            return PlayerProfile(display ?: "Player",Avatar.entries.firstOrNull { it.name==avatar } ?: Avatar.Fox)
        }
    }
}

data class Game(
    val levels: List<Puzzle>,
    val current: Int = Mode.CHALLENGE.ids.first(),
    val attempts: Map<Int,Attempt> = emptyMap(),
    val completed: Set<Int> = emptySet(),
    val perfect: Set<Int> = emptySet(),
    val options: Options = Options(),
    val draft: Puzzle? = null,
    val tutorial: Boolean = false,
    val profile: PlayerProfile = PlayerProfile(),
    val previousUnlock: Int? = null
) {
    val board get() = draft ?: levels.first { it.id == current }
    val attempt get() = attempts[board.id] ?: Attempt(board.ids)
    fun unlocked(mode: Mode): Int {
        if (mode!=Mode.CHALLENGE) return mode.ids.last()
        // Players upgrading from separate tracks can still open their furthest attempt.
        val cleared=mode.ids.indexOfLast { it in completed }
        val reached=mode.ids.indexOfLast { it in attempts || it==current || it==previousUnlock }
        return mode.ids[maxOf(cleared+1,reached).coerceAtMost(mode.ids.lastIndex)]
    }
    fun canPlay(id: Int) = id !in Mode.CHALLENGE.ids ||
        Mode.CHALLENGE.number(id)<=Mode.CHALLENGE.number(unlocked(Mode.CHALLENGE))

    fun resume(mode: Mode): Int {
        if (current in mode.ids) {
            if (attempts[current]?.won!=true) return current
            mode.next(current)?.let { return it }
        }
        return mode.ids.lastOrNull { attempts[it]?.over==false }
            ?: mode.ids.firstOrNull { it !in completed && canPlay(it) } ?: mode.ids.first()
    }
    val homeLevel get() = board.mode?.let { resume(it) }
        ?: if (attempt.won) board.nextId ?: resume(Mode.CHALLENGE) else current

    fun withAttempt(value: Attempt): Game {
        val id = board.id
        val clear = id>0 && value.won
        return copy(
            attempts=attempts+(id to value),
            tutorial=tutorial && !value.over,
            completed=if (clear) completed+id else completed,
            perfect=if (clear && value.hearts==3) perfect+id else perfect
        )
    }
}

private val nameKey = stringPreferencesKey("display_name")
private val avatarKey = stringPreferencesKey("avatar")
private val currentKey = intPreferencesKey("current")
private val unlockKey = intPreferencesKey("challenge_unlock")
private val finishedKey = stringSetPreferencesKey("completed")
private val perfectKey = stringSetPreferencesKey("perfect")
private val darkKey = booleanPreferencesKey("dark_mode")
private val tutorialKey = booleanPreferencesKey("tutorial_pending")
private val optionsKey = stringPreferencesKey("options")
private fun key(id:Int) = stringPreferencesKey("v2_level_$id")

internal fun timeKey(id:Int) = longPreferencesKey("play_ms_$id")

internal fun restore(levels: List<Puzzle>, values: Preferences): Game {
    val playable = levels.filter { it.id>0 }.map { it.id }.toSet()
    fun ids(key: Preferences.Key<Set<String>>) =
        values[key].orEmpty().mapNotNull { it.toIntOrNull() }.filter { it in playable }.toSet()
    val attempts = levels.mapNotNull { level ->
        val fields = values[key(level.id)]?.split(':') ?: return@mapNotNull null
        if (fields.size != 3) return@mapNotNull null
        val hearts = fields[0].toIntOrNull()?.takeIf { it in 0..3 } ?: return@mapNotNull null
        val hints = fields[1].toIntOrNull()?.takeIf { it in 0..2 } ?: return@mapNotNull null
        val active = fields[2].split(",").filter(String::isNotEmpty).toSet()
        if (!level.ids.containsAll(active)) return@mapNotNull null
        val elapsed=values[timeKey(level.id)]?.coerceAtLeast(0L) ?: 0L
        level.id to Attempt(active,hearts,hints,PlayTime(elapsed))
    }.toMap()
    val o = values[optionsKey].orEmpty()
    val options = if (o.length==5) Options(o[0]=='1',o[1]=='1',o[2]=='1',o[3]=='1',o[4]=='1') else Options()
    val id = values[currentKey]?.takeIf { n -> levels.any { it.id==n } } ?: Mode.CHALLENGE.ids.first()
    val tutorial=(values[tutorialKey] ?: values.asMap().isEmpty()) && id==Mode.CHALLENGE.ids.first()
    val completed=ids(finishedKey)
    // Before the expansion, clearing ID 2 unlocked ID 3 even if it was never opened.
    val previousUnlock=values[unlockKey] ?: completed.filter { it in 1..29 }.maxOrNull()?.plus(1)
    return Game(levels,id,attempts,completed,ids(perfectKey),
        options.copy(dark=values[darkKey] ?: false),tutorial=tutorial,
        previousUnlock=previousUnlock,
        profile=PlayerProfile.restore(values[nameKey],values[avatarKey]))
}

class GameModel(app: Application): AndroidViewModel(app) {
    private val store = app.storage
    private val mutable = MutableStateFlow<Game?>(null)
    val state: StateFlow<Game?> = mutable

    init {
        viewModelScope.launch {
            val levels = withContext(Dispatchers.Default) {
                readLevels(app.assets.open("levels.json").bufferedReader().use { it.readText() })
            }
            val values = try { store.data.first() } catch (_: IOException) { emptyPreferences() }
            mutable.value = restore(levels,values)
        }
    }

    private fun change(block: (Game)->Game) {
        val old = mutable.value ?: return
        val fresh = block(old)
        if (fresh == old) return
        mutable.value = fresh
        val now=SystemClock.elapsedRealtime()
        viewModelScope.launch {
            try {
                store.edit { prefs ->
                    prefs[nameKey] = fresh.profile.name
                    prefs[avatarKey] = fresh.profile.avatar.name
                    prefs[currentKey] = fresh.current
                    prefs[unlockKey] = fresh.unlocked(Mode.CHALLENGE)
                    prefs[darkKey] = fresh.options.dark
                    prefs[tutorialKey] = fresh.tutorial
                    prefs[finishedKey] = fresh.completed.map(Int::toString).toSet()
                    prefs[perfectKey] = fresh.perfect.map(Int::toString).toSet()
                    with(fresh.options) {
                        prefs[optionsKey] = listOf(dots,sound,haptics,reduced,contrast)
                            .joinToString("") { if (it) "1" else "0" }
                    }
                    for ((id,turn) in fresh.attempts) if (id!=0) {
                        prefs[timeKey(id)] = turn.time.elapsed(now)
                        prefs[key(id)] = "${turn.hearts}:${turn.hints}:${turn.active.joinToString(",")}"
                    }
                }
            } catch (_: IOException) {
                // Keep the live session. The next action retries the complete snapshot.
            }
        }
    }

    fun saveProfile(profile: PlayerProfile) = change { it.copy(profile=profile) }
    fun skipTutorial() = change { it.copy(tutorial=false) }
    fun settings(options: Options) = change { it.copy(options=options) }
    fun timing(board: Puzzle, running: Boolean) = change { game ->
        val turn=game.attempt
        if (game.board!=board || turn.over) return@change game
        val now=SystemClock.elapsedRealtime()
        game.withAttempt(turn.copy(time=if(running) turn.time.resume(now) else turn.time.pause(now)))
    }
    fun tap(id: String) = change { game ->
        val now=SystemClock.elapsedRealtime()
        val turn=game.attempt.tap(game.board,id)
        game.withAttempt(if(turn.over) turn.copy(time=turn.time.pause(now)) else turn)
    }
    fun hint() = change {
        val t = it.attempt
        if (it.board.kids || t.hints==0 || t.over) it else it.withAttempt(t.copy(hints=t.hints-1))
    }
    fun restart() = change { it.withAttempt(Attempt(it.board.ids)) }
    fun choose(id: Int) = change { game ->
        val level = game.levels.firstOrNull { it.id==id } ?: return@change game
        if (!game.canPlay(level.id)) game
        else {
            val next = game.copy(current=id,draft=null,tutorial=false)
            if (next.attempt.over) next.withAttempt(Attempt(next.board.ids)) else next
        }
    }
    fun preview(board: Puzzle?) = change {
        it.copy(draft=board,attempts=it.attempts-0)
    }
}
