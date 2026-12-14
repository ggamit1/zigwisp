package com.advika.arrowpuzzle

import android.app.Application
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Bundle
import android.view.HapticFeedbackConstants
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.core.view.WindowCompat

class MainActivity : ComponentActivity() {
    private val model: GameModel by viewModels()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by model.state.collectAsState()
            val game=state
            val dark=game?.options?.dark ?: isSystemInDarkTheme()
            val view=LocalView.current
            SideEffect {
                val bars=WindowCompat.getInsetsController(window,view)
                bars.isAppearanceLightStatusBars=!dark
                bars.isAppearanceLightNavigationBars=!dark
            }
            MaterialTheme(colorScheme=if(dark) NightColors else DayColors) {
                val panel=if(game==null) null else rememberSaveable {
                    mutableStateOf(if(game.draft!=null || game.lesson!=null) Panel.PLAY else Panel.HOME)
                }
                GlassBackdrop(game?.options ?: Options(dark=dark),panel?.value) {
                    if(game==null || panel==null) {
                        Column(horizontalAlignment=Alignment.CenterHorizontally) {
                            ZigwispBadge(92.dp)
                            Spacer(Modifier.height(14.dp))
                            BrandName(32.sp)
                            Spacer(Modifier.height(24.dp))
                            CircularProgressIndicator(Modifier.size(24.dp),strokeWidth=2.dp)
                        }
                    }
                    else GameScreen(game,model,panel)
                }
            }
        }
    }
}

private class Sounds(app: Application) {
    val pool=SoundPool.Builder().setMaxStreams(4).setAudioAttributes(
        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build()
    private val samples=listOf(R.raw.exit_note,R.raw.bump,R.raw.win).map { pool.load(app,it,1) }
    fun play(index: Int, rate:Float=1f) { pool.play(samples[index],.6f,.6f,1,0,rate) }
}

enum class Panel { HOME, PROFILE, PLAY, LEVELS, SETTINGS, EDITOR, RESET }

@Composable
private fun GameScreen(game: Game, model: GameModel, panelState: MutableState<Panel>) {
    var panel by panelState
    var mode by rememberSaveable { mutableStateOf(game.board.mode ?: Mode.CHALLENGE) }
    var homeSettings by rememberSaveable { mutableStateOf(false) }
    val board=game.board
    val turn=game.attempt
    val options=game.options
    val lesson=game.lesson
    var replay by remember { mutableIntStateOf(0) }
    val camera=remember(board,replay) { Camera() }
    val scope=rememberCoroutineScope()
    val view=LocalView.current
    val audio=remember { Sounds(model.getApplication()) }
    DisposableEffect(audio) { onDispose { audio.pool.release() } }
    val motions=remember(board,replay) { mutableStateMapOf<String,Motion>() }
    val blocked=motions.values.any { it.obstruction!=null }
    var hint by rememberSaveable(board.id) { mutableStateOf<String?>(null) }
    val pulse=remember { Animatable(0f) }
    for ((id,action) in motions) key(action) {
        LaunchedEffect(action) {
            val length=board.arrows.first { it.id==id }.cells.size
            val ms=when {
                action.obstruction!=null -> 450
                options.reduced -> 100
                else -> minOf(520,260+length*14)
            }
            val easing=if(action.obstruction==null) CubicBezierEasing(.28f,.05f,.52f,.94f) else LinearEasing
            action.progress.animateTo(1f,tween(ms,easing=easing))
            motions.remove(id)
        }
    }
    val focus=lesson?.arrow ?: hint
    LaunchedEffect(focus,options.reduced) {
        pulse.snapTo(0f)
        if (focus!=null && !options.reduced) repeat(4) {
            pulse.animateTo(1f,tween(450));pulse.animateTo(0f,tween(450))
        }
    }

    fun leave() {
        motions.clear()
        hint=null
        if (lesson!=null) {
            model.skipTutorial()
            panel=Panel.HOME
        } else if (game.draft!=null) {
            model.preview(null)
            panel=Panel.EDITOR
        } else panel=if(board.id<0) Panel.HOME else Panel.LEVELS
    }
    fun start(id: Int) {
        hint=null
        model.choose(id)
        model.state.value?.board?.mode?.let { mode=it }
        panel=Panel.PLAY
    }
    fun reset() {
        replay++
        hint=null
        model.restart()
        panel=Panel.PLAY
    }
    fun tap(id: String) {
        // A second tap can arrive before Compose has drawn the previous move.
        val live=model.state.value ?: return
        val attempt=live.attempt
        if (live.board!=board || id in motions || attempt.over || panel!=Panel.PLAY || id !in attempt.active) return
        val guide=live.lesson
        if(guide!=null && guide.arrow!=id) return
        val obstacle=board.blocker(id,attempt.active)
        motions[id]=Motion(obstacle?.first)
        if (hint==id) hint=null
        if (options.sound) when {
            obstacle!=null -> audio.play(1)
            attempt.active.size==1 -> audio.play(2)
            else -> audio.play(0,if(board.kids) 1f+(attempt.active.size%5)*.105f else 1f)
        }
        if (options.haptics) view.performHapticFeedback(if (obstacle!=null && !board.kids)
            HapticFeedbackConstants.LONG_PRESS else HapticFeedbackConstants.VIRTUAL_KEY)
        model.tap(id)
    }
    fun closeLevels() {
        if(mode==Mode.SHAPES) mode=Mode.CHALLENGE else panel=Panel.HOME
    }
    BackHandler(panel!=Panel.HOME) {
        when (panel) {
            Panel.PROFILE -> panel=Panel.HOME
            Panel.PLAY -> leave()
            Panel.LEVELS -> closeLevels()
            Panel.EDITOR -> panel=Panel.LEVELS
            else -> panel=Panel.PLAY
        }
    }

    if (panel==Panel.PROFILE) {
        ProfileScreen(game,{panel=Panel.HOME}) {
            model.saveProfile(it)
            panel=Panel.HOME
        }
        return
    }
    if (panel==Panel.HOME) {
        Home(game,::start,{ mode=it; panel=Panel.LEVELS },
            {model.settings(options.copy(dark=!options.dark))},{homeSettings=true},{panel=Panel.PROFILE})
        if(homeSettings) Settings(options,model::settings,{homeSettings=false},null,null)
        return
    }
    if (panel==Panel.LEVELS) {
        key(mode) { Levels(game,mode,::start,{ panel=Panel.EDITOR },{mode=Mode.SHAPES},::closeLevels) }
        return
    }
    if (panel==Panel.EDITOR) {
        Editor({panel=Panel.LEVELS}) { puzzle -> model.preview(puzzle);panel=Panel.PLAY }
        return
    }
    if (panel==Panel.PLAY && !turn.over && lesson!=Lesson.EXIT) {
        LifecycleResumeEffect(board,replay) {
            model.timing(board,true)
            onPauseOrDispose { model.timing(board,false) }
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize(),contentAlignment=Alignment.Center) {
        val compact=maxHeight<560.dp
        val message=when {
            blocked -> if(board.kids) "Try another arrow!" else "Blocked! Clear the marked path first."
            hint!=null -> "Tap the blue arrow to clear it."
            turn.over -> ""
            camera.zoom>1.001f -> "Drag to move  ·  Tap the percentage to fit"
            board.kids -> "Find a clear path!  ·  Unlimited hints"
            board.id==301 -> "Tap an arrow with a clear path ahead."
            board.id==302 -> "Tap anywhere along a line to send it out."
            board.id==1 && turn.active.size==board.ids.size -> "Find a clear exit  ·  Pinch or tap + to zoom"
            board.id>0 && !board.special && board.shape!="Maze" -> board.shape
            board.id==-1 -> "Tap anywhere on the arrow."
            board.id==-2 -> "Both arrows have a clear exit."
            board.id==-3 -> "Clear the top path before the one below it."
            board.id==-4 -> "Find the open exits on your own."
            else -> ""
        }
        Column(Modifier.widthIn(max=670.dp).fillMaxSize().padding(vertical=if(compact) 0.dp else 12.dp),
            horizontalAlignment=Alignment.CenterHorizontally) {
            Header(board,turn,compact,options.reduced,::leave,{ panel=Panel.SETTINGS })
            Spacer(Modifier.height(if(compact) 0.dp else 12.dp))
            // Scope gesture coroutines and remembered callbacks to a single puzzle.
            key(board,replay) {
                Board(board,turn,options,motions,camera,focus,{pulse.value},{ id -> tap(id) },
                    Modifier.fillMaxWidth().weight(1f))
            }
            if(lesson!=null) TutorialCard(lesson,compact,model::skipTutorial)
            else if(!compact || message.isNotEmpty()) Box(Modifier.height(if(compact) 23.dp else 42.dp),
                contentAlignment=Alignment.Center) {
                Text(message,color=if(blocked) Red else Slate,
                    textAlign=TextAlign.Center,fontSize=14.sp)
            }
            if(lesson==null) Row(horizontalArrangement=Arrangement.spacedBy(if(this@BoxWithConstraints.maxWidth<365.dp) 9.dp else 22.dp)) {
                Action("Hint",compact,turn.hints>0 && !turn.over && hint==null,if(board.kids) -1 else turn.hints) {
                    camera.adjust(1f,scope,options.reduced)
                    hint=board.hint(turn.active)
                    if (hint!=null) model.hint()
                }
                ZoomControls(camera,options.reduced,compact)
                Action("Grid",compact,active=options.dots) { model.settings(options.copy(dots=!options.dots)) }
            }
            Spacer(Modifier.height(if(compact) 2.dp else 10.dp))
        }
    }
    when(panel) {
        Panel.SETTINGS -> Settings(options,model::settings,{panel=Panel.PLAY},{panel=Panel.RESET},
            if(game.draft==null) ({start(-1)}) else null)
        Panel.RESET -> Prompt("Restart this level?","The timer, arrows, hearts and hints will reset.",
            "Restart",::reset,"Cancel",{panel=Panel.PLAY})
        else -> if (turn.over && motions.isEmpty()) {
            if (!turn.won) {
                Prompt("Out of hearts","Try again with three fresh hearts.","Try again",::reset,
                    when { board.id==0 -> "Editor"; board.id<0 -> "Home"; else -> "Levels" },::leave)
            } else {
                val next=if(board.id==-4) game.resume(Mode.CHALLENGE) else board.nextId
                val nextChapter=game.levels.firstOrNull { it.id==next }?.difficulty
                val challenge=Mode.CHALLENGE.ids
                val shapes=Mode.SHAPES.ids
                val body=when {
                    board.id==0 -> "Your puzzle works! Return to the editor to refine it."
                    board.id==-4 -> "Practice complete! Ready for Challenge?"
                    board.id<0 -> "You found every open exit!"
                    board.kids -> "You cleared the ${board.shape.lowercase()}!  ★"
                    board.special -> "${board.shape} cleared!  ·  ${shapes.count { it in game.completed }} of ${shapes.size} shapes"
                    challenge.all { it in game.completed } -> "All ${challenge.size} challenge levels cleared!"
                    nextChapter!=null && nextChapter!=board.difficulty -> "Level ${board.number} complete! Next up is $nextChapter."
                    turn.hearts==3 -> "Perfect clear  ·  Level ${board.number}"
                    else -> "Level ${board.number} complete  ·  ${turn.hearts} of 3 hearts left"
                }
                val primary=when {
                    board.id==0 -> "Edit puzzle"
                    next==null -> "All levels"
                    board.id==-4 -> "Play Challenge"
                    board.kids || board.special -> "Next shape"
                    else -> "Next level"
                }
                Celebration(board,turn.time.savedMs,body,primary,{if(next==null) leave() else start(next)},::reset,::leave,options.reduced)
            }
        }
    }
}
