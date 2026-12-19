package com.asmrhelper.ui.games

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class PigeonTest {
    @Test fun worldHasFortyDistinctRoomsAndEightChiefs() {
        assertEquals(4,districts.size)
        assertEquals(40,districts.flatMap { it.sites }.map { it.title }.distinct().size)
        assertEquals(8,districts.flatMap { it.chiefs }.map { it.title }.distinct().size)
        repeat(120) { seed ->
            val maps = List(3) { Journey(Run(seed.toLong(),Bird.POST,chapter=it)) }
            assertEquals(3,maps.map { it.districtIndex }.distinct().size)
            maps.forEach { assertEquals(10,it.sites.distinct().size) }
        }
    }

    @Test fun allRoomsHaveEscapeAndEveryActionWorksWithEmptyInventory() {
        val seen = mutableSetOf<String>()
        repeat(80) { seed ->
            for (stop in 0..4) for (side in 0..1) {
                val run=Run(seed.toLong(),Bird.COOK,stop=stop,side=side,phase=Flight.SITE,beak=null,feather=0,meat=1)
                val game=Journey(run)
                seen+=game.page.title
                assertTrue(game.page.moves.any { it.apply(run).meat>0 })
                game.page.moves.indices.forEach { assertEquals(stop+1,game.act(it).stop) }
            }
        }
        assertEquals(40,seen.size)
    }

    @Test fun simulatedTripsIncludeBothBirdsAndEndlessMode() {
        var wins=0
        var deaths=0
        var longest=0
        val byBird=mutableSetOf<Bird>()
        repeat(600) { seed ->
            val bird=Bird.entries[seed%2]
            val rng=Random(seed)
            var nest=Nest().start(seed.toLong(),bird,true)
            for(i in 0 until 220) {
                val r=nest.run!!
                assertTrue(r.meat in 0..r.cap && r.feather in 0..6 && r.chase in 0..6)
                assertTrue(r.belly.size<=2 && r.armor in 0..6 && r.flock in 0..3)
                if(i%19==0) assertEquals(nest,NestCodec.decode(NestCodec.encode(nest)))
                if(r.phase==Flight.END) break
                val game=Journey(r)
                val moves=game.page.moves
                assertTrue(moves.isNotEmpty())
                if (r.phase==Flight.BOSS) moves.forEach { assertTrue(it.apply(r).hp < r.hp) }
                longest=maxOf(longest,r.chapter)
                val items=game.inventory()
                val inv = items.isNotEmpty() && rng.nextInt(6)==0
                val index=when {
                    inv -> rng.nextInt(items.size)
                    r.phase==Flight.LETTER -> if(seed%5==0 && r.chapter<8) moves.lastIndex else 0
                    seed%4<2 || seed%5==0 -> moves.indices.maxBy {
                        val t=moves[it].apply(r)
                        t.meat*4 + t.feather + t.armor*2 + t.flock - t.hp*2 - t.chase - if(t.stop==r.stop && t.phase==r.phase) 1 else 0
                    }
                    else -> rng.nextInt(moves.size)
                }
                val next=nest.play(r,index,inv)
                assertEquals(i+1,next.run!!.step)
                assertSame(next,next.play(r,index,inv))
                nest=next
            }
            assertEquals(Flight.END,nest.run!!.phase)
            assertEquals(1,nest.wins+nest.losses)
            assertSame(nest,nest.abandon())
            if(nest.wins>0) byBird+=bird
            wins+=nest.wins
            deaths+=nest.losses
        }
        println("600 trips: wins=$wins, losses=$deaths, deepest=${longest+1}")
        assertEquals(2,byBird.size)
        assertTrue(deaths>0)
        assertTrue(longest>=5)
    }

    @Test fun savingCannotRerollOrDuplicateEndings() {
        val r=Run(Long.MAX_VALUE,Bird.COOK,phase=Flight.LETTER,chapter=2,stop=5,
            talents=setOf(Talent.HEAVY,Talent.TECH),belly=listOf(Cargo.BOLT,Cargo.KEY),meat=12)
        val n=NestCodec.decode(NestCodec.encode(Nest(r)))
        assertEquals(r,n.run)
        val endless=n.play(n.run!!,Journey(r).page.moves.lastIndex)
        assertEquals(3,endless.run!!.chapter)
        assertEquals(8,endless.run!!.meat)
        assertEquals(setOf(Talent.TECH),endless.run!!.talents)
        val done=n.play(n.run!!,0)
        assertEquals(1,done.wins)
        assertSame(done,done.play(done.run!!,0))
        assertTrue(runCatching { NestCodec.decode("not a save") }.isFailure)
    }

    @Test fun everyBuildHasReachableRewardsAndInventoryCannotPrintItems() {
        val offers=mutableSetOf<String>()
        for (seed in 0L..60L) {
            val pick=Run(seed,Bird.POST,phase=Flight.PICK,stop=2)
            Journey(pick).page.moves.forEach { offers+=it.title }
        }
        assertTrue(offers.containsAll(Talent.entries.map { it.title }))
        for (cargo in Cargo.entries) {
            val r=Run(18,Bird.POST,beak=cargo,belly=listOf(Cargo.BOLT,Cargo.INK))
            val n=Nest(r)
            for ((i,move) in Journey(r).inventory().withIndex()) {
                val after=n.play(r,i,true)
                assertTrue(move.title,after.run!!.belly.size<=2)
                assertTrue(after.run!!.beak==null || after.run!!.belly.size<2)
                assertSame(after,after.play(r,i,true))
            }
        }
    }

    @Test fun dailySeedDoesNotConsumeOrReceiveLegacy() {
        val initial=Nest(parcel=Cargo.CHIP)
        val daily=initial.start(31,Bird.POST,true)
        assertSame(daily,daily.start(99,Bird.COOK,false))
        assertEquals(Cargo.KEY,daily.run!!.beak)
        assertEquals(Cargo.CHIP,daily.abandon().parcel)
        val normal=initial.start(31,Bird.POST,false)
        assertEquals(Cargo.CHIP,normal.run!!.beak)
        assertNull(normal.parcel)
    }
}
