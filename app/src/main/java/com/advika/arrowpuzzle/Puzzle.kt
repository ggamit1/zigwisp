package com.advika.arrowpuzzle

import com.google.gson.JsonParser
import kotlin.math.*

// Keep a comfortable hit area in dp, including the tip at high zoom.
// The cell cap prevents an empty lane from selecting its neighbour.
internal fun touchRadius(pitchPx: Float, density: Float) =
    (26f*density/pitchPx).coerceIn(.36f,.74f)

data class Cell(val x: Int, val y: Int) {
    operator fun plus(other: Cell) = Cell(x + other.x, y + other.y)
    fun directionFrom(other: Cell) = Cell((x - other.x).sign, (y - other.y).sign)
}

data class Arrow(val id: String, val points: List<Cell>) {
    val head = points.last()
    val direction = head.directionFrom(points[points.lastIndex - 1])
    val heading = when {
        direction.x == 1 -> "right"
        direction.x == -1 -> "left"
        direction.y == 1 -> "down"
        else -> "up"
    }
    val cells = buildList {
        add(points.first())
        points.zipWithNext { from, to ->
            require((from.x == to.x) xor (from.y == to.y)) { "Draw horizontal or vertical lines." }
            val step = to.directionFrom(from)
            var p = from
            while (p != to) {
                p += step
                add(p)
            }
        }
    }

    fun distance(x: Float, y: Float): Float {
        var squared = Float.MAX_VALUE
        for (i in 1 until points.size) {
            val a = points[i-1]
            val b = points[i]
            val dx = x - x.coerceIn(min(a.x,b.x).toFloat(), max(a.x,b.x).toFloat())
            val dy = y - y.coerceIn(min(a.y,b.y).toFloat(), max(a.y,b.y).toFloat())
            squared = min(squared, dx*dx + dy*dy)
        }
        return sqrt(squared)
    }
}

// Space new boards between pairs of original puzzles, keeping each chapter's
// opening and finale in place. Save IDs are independent of display numbers.
private fun expandChapter(original: IntRange, additions: IntRange) = buildList {
    val pairs = original.chunked(2)
    val extra = additions.toList()
    val gaps = pairs.lastIndex
    addAll(pairs.first())
    for (i in 0 until gaps) {
        addAll(extra.subList(i * extra.size / gaps, (i + 1) * extra.size / gaps))
        addAll(pairs[i + 1])
    }
}

enum class Mode(val label: String, val ids: List<Int>) {
    CHALLENGE("Challenge",(301..320) + expandChapter(1..10,401..420) +
        expandChapter(11..20,501..540) + expandChapter(21..30,601..650)),
    SHAPES("Shapes",(201..224).toList()), KIDS("Kids",(101..112).toList());

    fun number(id: Int) = ids.indexOf(id)+1
    fun next(id: Int) = ids.getOrNull(number(id))
}

class Puzzle(val id: Int, val width: Int, val height: Int, val difficulty: String, val arrows: List<Arrow>,
             val shape:String="", val mask:List<String> = emptyList()) {
    val mode = Mode.entries.firstOrNull { id in it.ids }
    val kids get() = mode==Mode.KIDS
    val special get() = mode==Mode.SHAPES
    val number get() = mode?.number(id) ?: id
    val title get() = when {
        kids -> "Kids · $shape"
        special -> shape
        id==0 -> "Playtest"
        id<0 -> "Practice ${-id}"
        else -> "Level $number"
    }
    val nextId get() = when {
        mode!=null -> mode.next(id)
        id in -3..-1 -> id-1
        else -> null
    }
    val grid = buildList {
        for (x in 0 until width) for (y in 0 until height)
            if (mask.isEmpty() || mask[y][x]=='#') add(Cell(x,y))
    }
    val ids = arrows.map { it.id }.toSet()
    private val occupancy = mutableMapOf<Cell, String>()
    private val exits: Map<String, List<Pair<Cell, String>>>

    init {
        require(width in 2..40 && height in 2..40 && arrows.isNotEmpty()) { "Draw at least one arrow." }
        require(ids.size == arrows.size)
        arrows.forEach { arrow ->
            arrow.cells.forEach {
                require(inside(it) && occupancy.put(it, arrow.id) == null) { "Paths cannot overlap or cross." }
            }
        }
        exits = arrows.associate { arrow ->
            var point = arrow.head + arrow.direction
            arrow.id to buildList {
                while (inside(point)) {
                    occupancy[point]?.let { add(point to it) }
                    point += arrow.direction
                }
            }
        }
        var remaining = ids
        while (remaining.isNotEmpty()) {
            val free = remaining.filter { blocker(it, remaining) == null }
            require(free.isNotEmpty()) { "Deadlock. Reverse or redraw an arrow to open an exit." }
            remaining = remaining - free.toSet()
        }
    }

    private fun inside(p: Cell) = p.x in 0 until width && p.y in 0 until height
    fun blocker(id: String, active: Set<String>) = exits.getValue(id).firstOrNull { it.second in active }

    fun hint(active: Set<String>): String? {
        // Count single blockers in one pass, including paths crossing the same ray twice.
        val opens = mutableMapOf<String,Int>()
        val free = mutableListOf<String>()
        for (path in active) {
            val barriers=exits.getValue(path).mapNotNull { it.second.takeIf(active::contains) }.distinct()
            if (barriers.isEmpty()) free.add(path)
            if (barriers.size==1) {
                val id=barriers.first()
                opens[id]=(opens[id] ?: 0)+1
            }
        }
        return free.maxByOrNull { opens[it] ?: 0 }
    }

    fun hit(x: Float, y: Float, radius: Float, active: Set<String>): String? {
        var nearest: String? = null
        var best = Float.POSITIVE_INFINITY
        for (path in arrows) if (path.id in active) {
            val d = path.distance(x,y)
            if (d>radius) continue
            if (abs(d-best)<.001f) nearest = null
            else if (d<best) {
                best = d
                nearest = path.id
            }
        }
        return nearest
    }
}

fun readLevels(json: String): List<Puzzle> = JsonParser.parseString(json).asJsonArray.map { element ->
    val obj = element.asJsonObject
    val paths = obj.getAsJsonObject("paths").entrySet().map { (id, path) ->
        Arrow(id, path.asJsonArray.map {
            val pt = it.asJsonArray
            Cell(pt[0].asInt, pt[1].asInt)
        })
    }
    Puzzle(obj["id"].asInt,obj["width"].asInt,obj["height"].asInt,obj["difficulty"].asString,paths,
        obj["shape"]?.asString.orEmpty(),obj["mask"]?.asJsonArray?.map { it.asString }.orEmpty())
}

// Only accumulated play time is saved. A monotonic start timestamp belongs to this process.
data class PlayTime(val savedMs: Long=0, val startedAt: Long?=null) {
    fun elapsed(now: Long) = savedMs + (startedAt?.let { (now-it).coerceAtLeast(0) } ?: 0L)
    fun resume(now: Long) = if (startedAt==null) copy(startedAt=now) else this
    fun pause(now: Long) = PlayTime(elapsed(now))
}

internal fun formatTime(ms: Long, precise: Boolean=false): String {
    fun digits(value: Long) = value.toString().padStart(2,'0')
    val seconds=ms/1000
    val hours=if(seconds>=3600) "${seconds/3600}:" else ""
    val fraction=if(precise) ".${digits(ms/10%100)}" else ""
    return "$hours${digits(seconds/60%60)}:${digits(seconds%60)}$fraction"
}

data class Attempt(val active: Set<String>, val hearts: Int = 3, val hints: Int = 2,
                   val time: PlayTime = PlayTime()) {
    val won get() = active.isEmpty()
    val over get() = won || hearts == 0
    fun tap(board: Puzzle, id: String): Attempt = when {
        over || id !in active -> this
        board.blocker(id,active) != null -> if(board.kids) this else copy(hearts=hearts-1)
        else -> copy(active=active-id)
    }
}
