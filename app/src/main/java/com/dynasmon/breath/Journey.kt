package com.dynasmon.breath

import kotlinx.serialization.Serializable
import java.time.*
import java.util.UUID

fun uid() = UUID.randomUUID().toString()
fun Long.date(): LocalDate = LocalDate.ofEpochDay(this)
enum class Kind { FREE, USE, URGE, NOTE, NRT, COST }
enum class Status { UNKNOWN, TODAY, FREE, USED }
enum class Result { OPEN, MISSING, EXCEEDED, MET }
enum class Goal { NOW, DATE, REDUCE, STOPPED, LEARN }
enum class Gift { WEEK, DAYS, PARTY, HALF, CARE }
enum class Seen { PENDING, LATER, SEEN }

@Serializable
data class Entry(
    val day: Long, val kind: Kind, val id: String = uid(),
    val instant: Long? = null, val zone: String = ZoneId.systemDefault().id,
    val approximate: Boolean = false, val sessions: Int = 1,
    val trigger: String = "", val note: String = "", val intensity: Int? = null,
    val mood: Int? = null, val strategy: Int? = null, val outcome: Int? = null,
    val details: Map<String,String> = emptyMap()
) {
    fun localTime() = instant?.let { Instant.ofEpochMilli(it).atZone(ZoneId.of(zone)).toLocalTime() }
}

@Serializable
data class Routine(
    val name: String, val start: Int, val end: Int, val weekdays: Set<Int>,
    val trigger: String = "", val reminder: Boolean = false, val except: Set<Long> = emptySet(),
    val icon: Int = 0, val color: Int = 0, val id: String = uid()
) {
    fun occurs(day: Long) = day !in except && day.date().dayOfWeek.value in weekdays
    fun active(day: Long, minute: Int) = if (end > start) occurs(day) && minute in start until end
        else (occurs(day) && minute >= start) || (occurs(day-1) && minute < end)
}

@Serializable
data class Memory(val type: Gift, val index: Long, val day: Long, val seen: Seen = Seen.PENDING) {
    val key get() = "$type/$index"
    val party get() = type == Gift.PARTY || type == Gift.HALF
}

@Serializable
data class Journey(
    val version: Int = 1, val id: String = uid(), val ready: Boolean = false,
    val start: Long, val plan: Long? = null, val goal: Goal = Goal.NOW,
    val limit: Int = 0, val targets: Map<Long,Int> = emptyMap(),
    val name: String = "", val pets: List<Int> = listOf(0,1),
    val names: List<String> = listOf("Nico","Bebela","Milo","Nori","Lumi","Pipo","Yuki"),
    val lang: String = "", val theme: Int = 0, val currency: String = "BRL",
    val info: Map<String,String> = emptyMap(), val flags: Set<String> = emptySet(),
    val entries: List<Entry> = emptyList(), val memories: List<Memory> = emptyList(),
    val routines: List<Routine> = emptyList()
) {
    fun set(k: String, v: String) = copy(info = info + (k to v))
    fun flag(k: String, v: Boolean) = copy(flags = if (v) flags + k else flags - k)
    fun put(e: Entry): Journey {
        val list = entries.filterNot { it.id == e.id || (it.day == e.day && it.kind == Kind.FREE &&
            (e.kind == Kind.USE || e.kind == Kind.FREE)) }
        if (e.kind == Kind.FREE && list.any { it.day == e.day && it.kind == Kind.USE }) return this
        return copy(entries = list + e)
    }
    fun confirm(from: Long, through: Long, today: Long): Journey {
        val known = entries.filter { it.kind == Kind.FREE || it.kind == Kind.USE }.map { it.day }.toSet()
        val additions = (maxOf(start,from)..minOf(today,through)).filterNot(known::contains)
            .map { Entry(it,Kind.FREE) }
        return copy(entries = entries + additions)
    }
    fun rate() = (0..3).sumOf {
        val cost = info["price$it"].number()
        val days = info["duration$it"].number()
        if (days > 0) cost / days else 0.0
    }
}
fun String?.number() = this?.replace(',','.')?.toDoubleOrNull()?.takeIf { it.isFinite() && it in 0.0..1e10 } ?: 0.0

class History(val j: Journey, val today: Long) {
    val byDay = j.entries.groupBy { it.day }
    fun events(d: Long) = byDay[d].orEmpty()
    fun uses(d: Long) = events(d).filter { it.kind == Kind.USE }
    fun status(d: Long) = when {
        uses(d).isNotEmpty() -> Status.USED
        d == today -> Status.TODAY
        d < today && events(d).any { it.kind == Kind.FREE } -> Status.FREE
        else -> Status.UNKNOWN
    }
    val free = byDay.keys.filter { it >= j.start && status(it) == Status.FREE }.sorted()
    val last = j.entries.filter { it.kind == Kind.USE }.maxWithOrNull(
        compareBy<Entry> { it.day }.thenBy { it.instant ?: Long.MAX_VALUE })
    fun block(start: Long, cap: Int): Result {
        if (start + 7 > today) return Result.OPEN
        val days = start..start+6
        if (days.any { status(it) == Status.UNKNOWN || uses(it).any { e -> e.sessions == 0 } }) return Result.MISSING
        return if (days.any { uses(it).sumOf(Entry::sessions) > 1 } ||
            days.count { status(it) == Status.FREE } < 7-cap) Result.EXCEEDED else Result.MET
    }
    fun currentBlock() = j.plan?.takeIf { it <= today }?.let { it + (today-it)/7*7 }
    fun patterns(kind: Kind): Map<String,Set<Long>> {
        val pairs = j.entries.filter { it.kind == kind && it.day in today-13..today }.flatMap { e ->
            listOfNotNull(e.trigger.trim().lowercase().takeIf(String::isNotEmpty)?.let { "t:$it" },
                e.localTime()?.let { "h:${it.hour/3*3}" }, "d:${e.day.date().dayOfWeek.value}").map { it to e.day }
        }
        return pairs.groupBy({it.first},{it.second}).mapValues { it.value.toSet() }
            .filter { it.value.size >= 3 && j.info["$kind${it.key}"] !in listOf("2","3") }
    }
}

val gardenDays = listOf(1,3,7,14,30,60,90,180,365)

// Targets are snapshots. An award changes the next unfrozen block, never an existing one.
fun Journey.evaluate(today: Long): Journey {
    if (!ready) return this
    val history = History(this,today)
    val items = memories.associateByTo(linkedMapOf()) { it.key }
    fun grant(type: Gift, index: Long, day: Long = today): Boolean {
        val m = Memory(type,index,day)
        return items.putIfAbsent(m.key,m) == null
    }
    val blocks = targets.toMutableMap()
    var next = limit
    if (plan != null) {
        for (day in plan..today step 7) {
            val cap = blocks.getOrPut(day) { next }
            if (history.block(day,cap) == Result.MET && grant(Gift.WEEK,day)) next = maxOf(0,next-1)
        }
    }
    val count = history.free.size
    gardenDays.filter { it <= count }.forEach { grant(Gift.DAYS,it.toLong()) }
    for (n in 30..count step 30) grant(Gift.PARTY,n.toLong())
    var months = 6L
    while (start.date().plusMonths(months).toEpochDay() <= today) {
        grant(Gift.HALF,months,start.date().plusMonths(months).toEpochDay())
        months += 6
    }
    listOf(entries.isNotEmpty(),entries.size >= 10,entries.any { it.trigger.isNotBlank() } || !info["trigger"].isNullOrBlank(),
        entries.any { it.kind == Kind.URGE && it.outcome == 0 },
        entries.any { it.strategy != null && it.outcome in listOf(0,1) },
        entries.any { it.kind == Kind.USE && it.day < (history.free.lastOrNull() ?: Long.MIN_VALUE) },
        entries.any { it.kind == Kind.NOTE }).forEachIndexed { i,b -> if (b) grant(Gift.CARE,i.toLong()) }
    return copy(memories = items.values.toList(), targets = blocks, limit = next)
}

fun inQuietHours(hour: Int, start: Int, end: Int) =
    if (start <= end) hour in start until end else hour >= start || hour < end

fun dateTime(day: Long, minute: Int, zone: ZoneId): Long? {
    if (minute !in 0..1439) return null
    val local = day.date().atTime(minute/60,minute%60)
    return zone.rules.getValidOffsets(local).firstOrNull()?.let { local.toInstant(it).toEpochMilli() }
}
