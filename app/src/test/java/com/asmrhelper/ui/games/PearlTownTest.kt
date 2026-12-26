package com.asmrhelper.ui.games

import org.junit.Assert.*
import org.junit.Test
import android.content.SharedPreferences
import java.lang.reflect.Proxy
import kotlin.random.Random
import java.time.LocalDateTime

class PearlTownTest {
    private fun perft(p:Position,d:Int):Int=if(d==1)p.moves().size else p.moves().sumOf {perft(p.after(it),d-1)}
    @Test fun chessTrees() {
        val w=Position.start(false)
        assertEquals(20,perft(w,1))
        assertEquals(400,perft(w,2))
        assertEquals(8902,perft(w,3))
        val e=Position.start(true)
        assertEquals(44,perft(e,1))
        assertEquals(1920,perft(e,2))
        assertEquals(79666,perft(e,3))
    }
    @Test fun specialMoves(){
        val p=Position(false,"r...k..r"+"........".repeat(6)+"R...K..R")
        val castles=p.moves().filter { it.special==2 }
        assertEquals(2,castles.size)
        assertEquals("R....RK.",p.after(castles.last()).board.takeLast(8))
        val pawn=Position(false,"....k..."+"P......."+"........".repeat(5)+"....K...")
        assertEquals(4,pawn.moves(8).size)
        var game=Position.start(false)
        listOf(52 to 36,8 to 16,36 to 28,11 to 27).forEach { (x,y) ->
            game=game.after(game.moves(x).single{it.to==y})
        }
        val take=game.moves().single{it.special==1}
        assertEquals('.',game.after(take).board[27])
        assertEquals('P',game.after(take).board[19])
    }
    @Test fun bothAIsMakeLegalMoves(){
        for(east in listOf(true,false)){
            var p=Position.start(east)
            for(d in 0..2){
                val step=p.choose(d,Random(37))!!
                assertTrue(step in p.moves())
                p=p.after(step)
                assertFalse(p.inCheck(!p.white))
            }
        }
    }
    @Test fun dialogues(){
        for(i in 0..8){
            if(i==4)continue
            assertEquals(300,voice(i).distinct().size)
            assertTrue(voice(i).all{it.isNotBlank()})
            assertEquals(300,(topics(60)+(65..189)).distinct().size)
            assertEquals(65,topics(0).size)
        }
        assertEquals(150,botLines.flatten().distinct().size)
        assertEquals("圣诞快乐！",salutation(LocalDateTime.of(2026,12,25,10,20)))
        assertEquals("早上好！",salutation(LocalDateTime.of(2026,12,26,8,20)))
    }
    @Test fun access(){
        assertEquals(8,residents.mapNotNull { it.game }.distinct().size)
        residents.forEachIndexed { id,r-> assertEquals(id,townTarget(r.x.toFloat(),r.y.toFloat())) }
        assertNull(townTarget(-70f,30f))
        assertEquals(58,(1..29).fold(0.toInt()){v,_->bondAfter(v)})
        assertEquals(60,bondAfter(110))
        assertEquals(60,bondAfter(112))
    }
    private fun memory():SharedPreferences {
        val data=mutableMapOf<String,Any>()
        val edit=Proxy.newProxyInstance(javaClass.classLoader,arrayOf(SharedPreferences.Editor::class.java)) { self,m,a ->
            when(m.name){
                "putInt","putString","putBoolean","putLong" -> {data[a[0] as String]=a[1];self}
                "remove" -> {data.remove(a[0] as String);self}
                "apply" -> null
                else -> error(m.name)
            }
        }
        val p=Proxy.newProxyInstance(javaClass.classLoader,arrayOf(SharedPreferences::class.java)) { _,m,a ->
            when(m.name){
                "contains" -> data.containsKey(a[0] as String)
                "getInt","getString","getBoolean","getLong" -> data[a[0] as String]?:a[1]
                "edit"->edit
                else->error(m.name)
            }
        } as SharedPreferences
        return p
    }
    @Test fun rewardsAndStory(){
        val p=memory()
        val day=LocalDateTime.of(2026,12,25,8,0)
        for(id in listOf(0,1,2,3,5,6,7,8)){
            repeat(29){p.finishRound(id)}
            talk(p,id,day,true)
            assertFalse(p.getBoolean("gift$id",false))
            p.finishRound(id)
            assertEquals(60,p.getInt("bond$id",0))
            assertFalse(p.getBoolean("gift$id",false))
            val gift=talk(p,id,day,true)
            assertTrue(p.getBoolean("gift$id",false))
            assertNotEquals(gift,talk(p,id,day,true))
        }
        val old=memory()
        old.edit().putInt("bond1",112).putBoolean("gift1",true).apply()
        migrateBonds(old)
        assertEquals(60,old.getInt("bond1",0))
        assertTrue(old.getBoolean("gift1",false))
        old.edit().putInt("bond3",12).apply()
        assertTrue(talk(old,3,day,true).asking)
        answer(old,3,0,day)
        answer(old,3,0,day)
        assertEquals(15,old.getInt("bond3",0))
        assertTrue(talk(old,3,day.plusDays(2),true).text.contains("没来"))
        assertTrue(talk(old,2,day,true).text.contains("圣诞"))
        repeat(80){talk(old,2,day,false)}
        assertEquals(1,old.getInt("bond2",0))
    }
    @Test fun garden(){
        val p=memory()
        val a=Garden(p)
        assertEquals(24,crops.size)
        assertEquals(32500L,harvestAt(1000,45,true))
        assertTrue(crops.all{it.sale>it.price})
        p.edit().putInt("coins",9000).apply()
        a.plot(8,0,1000,2,0)
        assertEquals(32500L,a.ready(8))
        a.buy("land",40)
        assertEquals(32500L,a.ready(10))
        assertEquals(-1,a.n("plot8",-1))
        a.plot(10,0,32501,1,0,0)
        assertEquals(1,a.count(0))
        a.sell(0,0)
        assertEquals(8963,a.money)
        p.edit().putInt("store0/0",3).apply()
        a.order(7,100,false)
        assertEquals(0,a.count(0))
        assertEquals(8988,a.money)
        a.order(7,100,false)
        assertEquals(8988,a.money)
        repeat(4){a.buy("land",200)}
        assertEquals(8,a.side)
        p.edit().putInt("store2/0",2).apply()
        a.process(0,500)
        assertEquals(0,a.count(2))
        a.process(0,250000)
        assertEquals(-1,a.n("job",-1))
        assertFalse(a.available(23))
        p.edit().putBoolean("gift8",true).apply()
        assertTrue(a.available(23))
    }
    @Test fun dungeon(){
        assertEquals(80,relics.distinct().size)
        assertEquals(80,tales.distinct().size)
        assertTrue(tales.all{it.size==4})
        val old=Tower()
        old.legacy("5,22,55,11,1,2,1,9,0,0,1,-1")
        assertEquals(5,old.floor)
        assertEquals(22,old.hp)
        val t=Tower()
        t.start(0)
        t.act(1)
        val first=t.n("armor")
        t.act(1)
        assertTrue(t.n("armor")<first*2)
        val saved=Tower(org.json.JSONObject(t.data.toString()))
        assertEquals(t.n("ap"),saved.n("ap"))
        assertEquals(t.enemy,saved.enemy)
        for(id in relics.indices){
            val s=Tower()
            s.start(id%5)
            s.grant(id)
            s.enter(2)
            repeat(10){ s.act(0); s.act(1); s.act(4) }
            assertTrue(s.hp in 0..s.n("max"))
        }
    }
    @Test fun fullRuns(){
        for(job in jobs.indices){
            val t=Tower(rng=Random(job))
            t.start(job)
            repeat(1000){
                when(t.phase){
                    "fight"->if(t.n("ap")>0)t.act(0) else t.act(4)
                    "loot"->t.choose(3)
                    "room"->t.choose(if(t.room in listOf(5,7,8,9))0 else 2)
                    "route"->t.choose(t.routes().first())
                    "victory"->{t.choose(0);assertEquals(31,t.floor);return}
                }
            }
        }
        fail("No winning run")
    }

    @Test fun expandFullPlots(){
        val p=memory()
        val farm=Garden(p)
        p.edit().putInt("coins",40000).apply()
        for(side in 3..7){
            val editor=p.edit()
            for(i in 0 until side*side){
                editor.putInt("plot$i",i%4).putLong("planted$i",100L+i)
                    .putBoolean("wet$i",i%2==0).putLong("fast$i",i*2L)
            }
            editor.apply()
            farm.buy("land",100)
            assertEquals(side+1,farm.side)
            for(y in 0..side)for(x in 0..side){
                val old=y*side+x
                val i=y*(side+1)+x
                if(y==side||x==side)assertEquals(-1,farm.n("plot$i",-1))
                else {
                    assertEquals(old%4,farm.n("plot$i"))
                    assertEquals(harvestAt(100L+old,crops[old%4].seconds,old%2==0)-2L*old,farm.ready(i))
                }
            }
        }
    }
    @Test fun eachEventResolves(){
        for(ev in tales.indices)for(choice in 0..2){
            val t=Tower(rng=Random(ev))
            t.start(1)
            t.enter(3)
            t.grant(1)
            t.put("story",ev)
            if(choice<2)assertTrue(t.decision(choice,true).contains(tales[ev][choice+2]))
            t.choose(choice,true)
            assertTrue("$ev / $choice",t.phase in listOf("loot","fight","route"))
        }
    }
    @Test fun milestonesAndPromises(){
        val p=memory()
        val first=LocalDateTime.of(2026,12,3,7,0)
        for(n in 0L..6L)talk(p,1,first.plusDays(n),true)
        assertTrue(p.getBoolean("boat",false))
        for(i in 0..8){
            if(i==4)continue
            p.edit().putInt("bond$i",60).putBoolean("gift$i",true).putInt("prank",4).apply()
            val a=talk(p,i,first.plusDays(7),true)
            assertTrue(a.asking)
            answer(p,i,1,first.plusDays(7))
            assertFalse(talk(p,i,first.plusDays(8),true).asking)
        }
        val c=memory()
        repeat(2){c.finishRound(5,-1,123)}
        assertTrue(talk(c,5,first,true).text.contains("卡住"))
        assertEquals(123,c.getInt("best5",0))
    }
}
