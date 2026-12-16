package com.dynasmon.breath
import org.junit.Assert.*
import org.junit.Test
import java.time.*

class RulesTest {
    val day = LocalDate.of(2027,8,31).toEpochDay()
    val j = Journey(ready=true,start=day,plan=day,limit=4)
    fun week(n:Int, count:Int=1) = j.copy(entries=(0..6).map { Entry(day+it, if(it<n) Kind.USE else Kind.FREE,sessions=count) })
    @Test fun weeks() {
        assertEquals(3,week(4).evaluate(day+7).limit)
        assertEquals(4,week(5).evaluate(day+7).limit)
        assertEquals(4,week(1,2).evaluate(day+7).limit)
        assertEquals(4,week(1,0).evaluate(day+7).limit)
        assertEquals(4,week(0).evaluate(day+6).limit)
        val all=j.confirm(day,day+42,day+42).evaluate(day+42)
        assertEquals(listOf(4,3,2,1,0,0,0),all.targets.values.toList())
        assertEquals(6,all.memories.count { it.type==Gift.WEEK })
    }
    @Test fun late() {
        val late=j.evaluate(day+8).confirm(day,day+6,day+8).evaluate(day+8)
        assertEquals(4,late.targets[day+7])
        assertEquals(3,late.evaluate(day+14).targets[day+14])
        assertEquals(late,late.evaluate(day+8))
    }
    @Test fun anniversaries() {
        val dates=j.evaluate(day.date().plusYears(3).toEpochDay()).memories.filter {it.type==Gift.HALF}
        assertEquals(listOf(6L,12L,18L,24L,30L,36L),dates.map { it.index })
        assertEquals("2028-02-29",dates[0].day.date().toString())
        assertEquals("2028-08-31",dates[1].day.date().toString())
        assertEquals("2029-02-28",dates[2].day.date().toString())
    }
    @Test fun edits() {
        for (n in listOf(30,60,120,180,210,390)) {
            val a=j.confirm(day,day+n,day+n).evaluate(day+n-1)
            assertEquals(n/30-1,a.memories.count { it.type==Gift.PARTY })
            val b=a.evaluate(day+n)
            val c=b.put(Entry(day,Kind.USE)).confirm(day,day+n,day+n).evaluate(day+n)
            assertEquals(n-1,History(c,day+n).free.size)
            val restored=c.copy(entries=b.entries).evaluate(day+n)
            assertEquals(b.memories.filter { it.party },restored.memories.filter { it.party })
            assertTrue(restored.memories.containsAll(b.memories))
            assertEquals(restored.memories.size,restored.memories.distinctBy { it.key }.size)
            assertEquals(n/30,b.memories.count { it.type==Gift.PARTY })
        }
    }
    @Test fun separate() {
        val a=week(0).put(Entry(day,Kind.NRT)).evaluate(day+7)
        assertEquals(7,History(a,day+7).free.size)
        assertEquals(Status.TODAY,History(a,day+6).status(day+6))
        assertNull(dateTime(LocalDate.of(2026,3,8).toEpochDay(),150,ZoneId.of("America/New_York")))
    }
    @Test fun patterns() {
        val a=j.copy(entries=(0..4).map { Entry(day+it%3,Kind.URGE,trigger="coffee") })
        assertTrue(History(a,day+3).patterns(Kind.USE).isEmpty())
        assertEquals(3,History(a,day+3).patterns(Kind.URGE)["t:coffee"]?.size)
        assertTrue(History(a.set("URGEt:coffee","3"),day+3).patterns(Kind.URGE).isEmpty())
    }
    @Test fun nights() {
        assertTrue(inQuietHours(0,22,7)); assertFalse(inQuietHours(7,22,7))
        assertTrue(Routine("a",1320,120,setOf(day.date().dayOfWeek.value)).active(day+1,60))
    }
    @Test fun portable() {
        val b=Codec.backup(j,"test-only-password")
        assertTrue(runCatching { Codec.restore(b,"wrong-password",day) }.isFailure)
        assertEquals(j.evaluate(day),Codec.restore(b,"test-only-password",day))
    }
}
