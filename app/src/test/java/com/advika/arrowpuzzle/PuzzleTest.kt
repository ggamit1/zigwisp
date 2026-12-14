package com.advika.arrowpuzzle

import org.junit.Assert.*
import androidx.datastore.preferences.core.*
import org.junit.Test
import java.io.File
import kotlin.random.Random

class PuzzleTest {
    companion object {
        private val levels = readLevels(File("src/main/assets/levels.json").readText())
    }
    // Small fixture with two blockers on one exit ray.
    private val first = Puzzle(1,8,6,"Fixture",listOf(
        Arrow("A",listOf(Cell(0,2),Cell(1,2),Cell(1,0),Cell(0,0))),
        Arrow("B",listOf(Cell(2,0),Cell(2,3))),
        Arrow("C",listOf(Cell(3,1),Cell(5,1),Cell(5,0))),
        Arrow("D",listOf(Cell(4,2),Cell(6,2),Cell(6,0))),
        Arrow("E",listOf(Cell(7,4),Cell(5,4),Cell(5,3)))
    ))

    @Test fun profileRestoresAllAvatarsAndKeepsPuzzleProgress() {
        assertEquals(50,Avatar.entries.size)
        assertEquals(50,Avatar.entries.map { it.label }.distinct().size)
        assertEquals(PlayerProfile(),restore(levels,emptyPreferences()).profile)
        for (avatar in Avatar.entries) {
            val saved=preferencesOf(stringPreferencesKey("display_name") to "  Sky  ",
                stringPreferencesKey("avatar") to avatar.name,
                stringPreferencesKey("v2_level_301") to "2:1:A,B",
                timeKey(301) to 1234L,
                booleanPreferencesKey("dark_mode") to true)
            val restored=restore(levels,saved)
            assertEquals(PlayerProfile("Sky",avatar),restored.profile)
            assertEquals(Attempt(setOf("A","B"),2,1,PlayTime(1234)),restored.attempt)
            assertTrue(restored.options.dark)
            assertEquals(restored.profile,restored.withAttempt(Attempt(emptySet())).profile)
        }
    }

    @Test fun invalidProfileValuesUseSafeDefaults() {
        assertEquals(PlayerProfile(),PlayerProfile.restore("  ","unknown"))
        assertEquals(PlayerProfile("Player",Avatar.Panda),PlayerProfile.restore("x".repeat(21),"Panda"))
        val emoji="🌟".repeat(20)
        assertEquals(emoji,PlayerProfile.restore(emoji,null).name)
    }

    @Test fun everyBoardClearsWithHintsOrRandomFreeMoves() {
        assertEquals(200,levels.size)
        assertEquals(12,levels.count { it.kids })
        assertEquals(24,levels.filter { it.special }.map { it.shape }.distinct().size)
        assertEquals(4,levels.count { it.id<0 })
        assertEquals(levels.size,levels.distinctBy { b -> b.arrows.map { it.points }.toSet() }.size)
        for (b in levels) repeat(20) { seed ->
            var attempt = Attempt(b.ids)
            val random=Random(seed)
            repeat(b.arrows.size) {
                val free=attempt.active.filter { b.blocker(it,attempt.active)==null }
                assertTrue(b.hint(attempt.active) in free)
                attempt=attempt.tap(b, if(seed==0) b.hint(attempt.active)!! else free.random(random))
            }
            assertTrue(attempt.won)
            assertEquals(3,attempt.hearts)
            assertNull(b.hint(attempt.active))
        }
    }

    @Test fun challengeRunsInDisplayOrderWithStableSaveIds() {
        assertEquals(levels.size,levels.map { it.id }.distinct().size)
        val mode=Mode.CHALLENGE
        val track=mode.ids.map { id -> levels.single { it.id==id } }
        assertEquals(160,track.size)
        assertEquals((1..30).toList(),mode.ids.filter { it in 1..30 })
        val chapters=List(10) { "Beginner" } + List(10) { "Medium" } +
            List(30) { "Hard" } + List(50) { "Expert" } + List(60) { "Master" }
        var game=Game(levels)
        var lastDepth=0
        for ((index,level) in track.withIndex()) {
            assertEquals(mode,level.mode)
            assertEquals("Level ${index+1}",level.title)
            assertEquals(chapters[index],level.difficulty)
            assertEquals(track.getOrNull(index+1)?.id,level.nextId)
            assertEquals(level.id,game.unlocked(mode))
            assertTrue(game.canPlay(level.id))
            level.nextId?.let { assertFalse(game.canPlay(it)) }
            game=game.copy(current=level.id).withAttempt(Attempt(emptySet()))
            level.nextId?.let { assertEquals(it,game.homeLevel) }
            if(index<20) {
                assertEquals(index+3,level.ids.size)
                var active=level.ids
                var depth=0
                while(active.isNotEmpty()) {
                    active=active.filter { level.blocker(it,active)!=null }.toSet()
                    depth++
                }
                assertTrue(depth>=lastDepth)
                lastDepth=depth
            }
        }
        assertEquals(160,game.completed.size)
    }

    @Test fun insertedBoardsKeepPreviousUnlocksWithoutSkippingNewPuzzlesOnFreshInstalls() {
        val completed=stringSetPreferencesKey("completed") to setOf("1","2")
        val old=restore(levels,preferencesOf(completed))
        assertTrue(old.canPlay(401))
        assertTrue(old.canPlay(3))
        assertFalse(old.canPlay(4))
        val fresh=restore(levels,preferencesOf(completed,intPreferencesKey("challenge_unlock") to 401))
        assertTrue(fresh.canPlay(401))
        assertFalse(fresh.canPlay(402))
        assertFalse(fresh.canPlay(3))
    }

    @Test fun tutorialMovesAreSafeAndSkippingPersists() {
        var game=restore(levels,emptyPreferences())
        assertEquals(301,game.homeLevel)
        for (step in Lesson.entries) {
            assertEquals(step,game.lesson)
            val turn=game.attempt.tap(game.board,step.arrow)
            assertEquals(3,turn.hearts)
            game=game.withAttempt(turn)
        }
        assertNull(game.lesson)
        assertFalse(game.tutorial)
        assertTrue(game.attempt.won)
        assertEquals(302,game.homeLevel)
        val skipped=restore(levels,preferencesOf(booleanPreferencesKey("tutorial_pending") to false,
            booleanPreferencesKey("dark_mode") to true))
        assertNull(skipped.lesson)
        assertTrue(skipped.options.dark)
        val partial=restore(levels,preferencesOf(booleanPreferencesKey("tutorial_pending") to true,
            stringPreferencesKey("v2_level_301") to "3:2:A,B"))
        assertEquals(Lesson.BLOCKER,partial.lesson)
    }

    @Test fun upgradesKeepAccessToExistingChallengeAndMediumProgress() {
        val saved=preferencesOf(intPreferencesKey("current") to 312,
            stringSetPreferencesKey("completed") to setOf("1","301","311","999"),
            stringSetPreferencesKey("perfect") to setOf("301","311"),
            stringPreferencesKey("v2_level_312") to "2:1:A,B")
        val restored=restore(levels,saved)
        assertFalse(restored.tutorial)
        assertEquals(312,restored.homeLevel)
        assertEquals("Level 12",restored.board.title)
        assertEquals(Attempt(setOf("A","B"),2,1),restored.attempt)
        assertEquals(setOf(301,311),restored.perfect)
        assertEquals(setOf(1,301,311),restored.completed)
        assertTrue(restored.canPlay(302))
        assertTrue(restored.canPlay(2))
        assertFalse(restored.canPlay(3))
        assertEquals(313,restored.withAttempt(Attempt(emptySet())).homeLevel)
        assertEquals(312,restored.copy(current=101).resume(Mode.CHALLENGE))
    }

    @Test fun touchPaddingRespectsNearbyPathsAndZoom() {
        val dense=touchRadius(30f,2f)
        assertEquals("A",first.hit(-.68f,2f,dense,first.ids))
        assertNull(first.hit(-1f,2f,dense,first.ids))
        assertEquals("B",first.hit(1.55f,1f,dense,first.ids))
        assertNull(first.hit(1.5f,1f,dense,first.ids))
        assertEquals("A",first.hit(1.5f,1f,dense,first.ids-"B"))
        assertEquals("A",first.hit(-.39f,0f,touchRadius(124f,2f),first.ids))
        assertEquals("A",first.hit(-.32f,0f,touchRadius(320f,2f),first.ids))
        assertNull(first.hit(-.48f,0f,touchRadius(320f,2f),first.ids))
    }

    @Test fun timerCountsOnlyActiveIntervalsAndResetsOnReplay() {
        val running=PlayTime().resume(1500).resume(1900)
        assertEquals(1700L,running.elapsed(3200))
        val paused=running.pause(3350).pause(4500)
        assertEquals(1850L,paused.elapsed(80000))
        val resumed=paused.resume(90000)
        val move=Attempt(first.ids,time=resumed).tap(first,"A")
        assertEquals(3120L,move.time.pause(91270).savedMs)
        assertEquals(0L,Attempt(first.ids).time.savedMs)
        assertEquals("00:00",formatTime(0))
        assertEquals("01:00.07",formatTime(60079,true))
        assertEquals("1:00:02",formatTime(3602000))
    }

    @Test fun oldSavesStartAtZeroAndTimedSavesRestorePaused() {
        val prefs=preferencesOf(intPreferencesKey("current") to 301,
            stringPreferencesKey("v2_level_301") to "3:2:A,C",
            stringPreferencesKey("v2_level_311") to "3:1:A,B",
            timeKey(301) to 42371L)
        val restored=restore(levels,prefs)
        assertEquals(PlayTime(42371),restored.attempt.time)
        assertEquals(PlayTime(),restored.attempts.getValue(311).time)
        assertEquals(43371L,restored.attempt.time.resume(8000).elapsed(9000))
    }

    @Test fun nearestBlockerAndHeartLoss() {
        assertEquals(Cell(5,2) to "D",first.blocker("E",first.ids))
        assertEquals(Cell(5,1) to "C",first.blocker("E",first.ids-"D"))
        assertNull(first.blocker("E",first.ids-"D"-"C"))
        var turn=Attempt(first.ids)
        repeat(3) { turn=turn.tap(first,"E") }
        assertTrue(turn.over)
        assertFalse(turn.won)
        assertEquals(0,turn.hearts)
        assertEquals(turn,turn.tap(first,"C"))
        assertEquals(turn,turn.tap(first,"E"))
    }

    @Test fun lineHeadAndEmptySpaceHitTests() {
        assertEquals("A",first.hit(.6f,2.1f,.4f,first.ids))
        assertEquals("A",first.hit(0f,0f,.4f,first.ids))
        assertNull(first.hit(0f,0f,.4f,first.ids-"A"))
        assertNull(first.hit(1.5f,1f,.55f,first.ids))
        assertNull(first.hit(-2f,0f,.4f,first.ids))
        val move=Attempt(first.ids).tap(first,"A")
        assertEquals(move,move.tap(first,"A"))
        assertEquals(move,move.tap(first,"missing"))
    }

    @Test fun clearingAndReplayingKeepsUnlocks() {
        val clear=Game(levels,current=1).withAttempt(Attempt(emptySet()))
        assertEquals(2,clear.unlocked(Mode.CHALLENGE))
        assertEquals(setOf(1),clear.perfect)
        val replay=clear.withAttempt(Attempt(first.ids,1))
        assertEquals(2,replay.unlocked(Mode.CHALLENGE))
        assertEquals(clear.perfect,replay.perfect)
    }

    @Test fun challengingCampaignAndShapes() {
        val main=Mode.CHALLENGE.ids.drop(20).map { id -> levels.single { it.id==id } }
        assertEquals("Heart",main[0].shape)
        assertEquals("Triangle",main[1].shape)
        assertTrue(main.last().ids.size>=120)
        val shapes=levels.filter { it.special }.map { it.shape }.toSet()
        for (chapter in main.groupBy { it.difficulty }.values) {
            val added=chapter.filter { it.id>=400 }
            assertTrue(added.all { it.shape in shapes && it.mask.isNotEmpty() })
            assertTrue(added.map { it.shape }.containsAll(listOf("House","Cottage","Tree","Rabbit","Elephant","Fish")))
        }
        for (b in main) {
            assertTrue(b.ids.size>=25)
            assertTrue(b.ids.count { b.blocker(it,b.ids)==null } <= b.ids.size/6)
            var waves=0
            var active=b.ids
            while(active.isNotEmpty()) {
                active=active.filter { b.blocker(it,active)!=null }.toSet()
                waves++
            }
            assertTrue(waves>=9)
        }
        for(b in levels) assertTrue(b.grid.containsAll(b.arrows.flatMap { it.cells }))
    }

    @Test fun bonusBoardsDoNotUnlockChallengeLevels() {
        for(id in listOf(101,201)){
            val clear=Game(levels,current=id).withAttempt(Attempt(emptySet()))
            assertTrue(id in clear.completed)
            assertEquals(301,clear.unlocked(Mode.CHALLENGE))
        }
        val b=levels.first { it.kids }
        val blocked=b.ids.first { b.blocker(it,b.ids)!=null }
        val attempt=Attempt(b.ids)
        assertEquals(attempt,attempt.tap(b,blocked))
        for(last in listOf(30,112,224)) assertNull(levels.first { it.id==last }.nextId)
    }

    @Test fun upgradesKeepCompletionButDiscardObsoletePaths() {
        val v1=preferencesOf(intPreferencesKey("current") to 3,
            stringSetPreferencesKey("completed") to setOf("1","2"),
            stringPreferencesKey("level_3") to "1:1:ABC",
            stringPreferencesKey("options") to "00101")
        val updated=restore(levels,v1)
        assertEquals(3,updated.unlocked(Mode.CHALLENGE))
        assertEquals(updated.board.ids,updated.attempt.active)
        assertFalse(updated.options.sound)
        val v2=preferencesOf(intPreferencesKey("current") to 30,
            stringPreferencesKey("v2_level_30") to "2:1:Z,b,105")
        assertEquals(setOf("Z","b","105"),restore(levels,v2).attempt.active)
    }

    @Test fun finalBoardZoomBoundsAndReset() {
        val camera=Camera()
        val level=levels.first { it.id==30 }
        val viewport=androidx.compose.ui.unit.IntSize(1080,1440)
        camera.resize(viewport,level,1080f/(level.width+.9f))
        val zero=androidx.compose.ui.geometry.Offset.Zero
        camera.gesture(10f,zero,androidx.compose.ui.geometry.Offset(-8000f,8000f))
        assertEquals(5f,camera.zoom)
        assertTrue(camera.pan.x in -2200f..-1900f)
        assertTrue(camera.pan.y in 1300f..1700f)
        camera.gesture(.1f,zero,zero)
        assertEquals(1f,camera.zoom)
        assertEquals(zero,camera.pan)
    }

    @Test fun invalidLayoutsAreRejected() {
        fun arrow(name:String,x:Int,y:Int,u:Int,v:Int)=Arrow(name,listOf(Cell(x,y),Cell(u,v)))
        val right=arrow("A",0,1,1,1)
        for (other in listOf(arrow("B",3,1,2,1),arrow("B",1,0,1,2),arrow("B",4,0,4,2))) {
            assertThrows(IllegalArgumentException::class.java) { Puzzle(0,4,4,"Test",listOf(right,other)) }
        }
        assertThrows(IllegalArgumentException::class.java) { arrow("X",0,0,1,1) }
    }
}
