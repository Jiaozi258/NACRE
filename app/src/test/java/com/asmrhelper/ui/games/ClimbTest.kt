package com.asmrhelper.ui.games

import kotlin.random.Random
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class ClimbTest {
    private fun game(job:Int=0,rank:Int=0,pact:Int=1,seed:Int=0) =
        Tower(rng=Random(seed)).apply{startClimb(job,rank,pact)}
    private fun Tower.restore()=Tower(JSONObject(data.toString()),Random(22))

    @Test fun everyBranchHasTheRequiredFightsAndReconverges(){
        for(rank in 0..5)for(seed in 0..59){
            val t=game(rank=rank,seed=seed)
            for(area in 0..4)with(t){
                put("floor",area*10+1)
                buildRegion()
                for(a in 0..1)for(b in 0..1){
                    val rooms=(0..9).map{c->node(c,if(!split(c))0 else if(c<5)a else b)/10}
                    assertEquals(2,rooms.count{it>2})
                    assertEquals(if(rank<2)1 else 2,rooms.count{it==1})
                    assertEquals(2,rooms.last())
                    assertFalse(rooms.zipWithNext().any{it.first>2&&it.second>2})
                    assertTrue(rooms.count{it==5||it==6||it==9}<=1)
                }
                put("floor",area*10+n("first")+1);change("route")
                put("path${step-1}",1)
                assertFalse(canEnter(step,0));assertTrue(canEnter(step,1))
                assertFalse(canEnter(step+1,1))
                val saved=restore()
                for(c in 0..9)for(i in 0..1)assertEquals(node(c,i),saved.node(c,i))
                assertFalse(saved.canEnter(step,0))
            }
        }
    }
    @Test fun allStoriesAndRelicsHaveWorkingChoices(){
        assertEquals(105,stories.size);assertEquals(relics.size,climbEffects.size)
        for(e in stories.indices)for(i in 0..2)for(friend in listOf(true,false)){
            val t=game()
            with(t){
                change("room");put("room",3);put("story",e);put("gold",60);put("curse",2);grant(14)
                assertEquals(3,roomLabels(friend).size)
                choose(i,friend)
                assertNotEquals("event $e choice $i: $message","room",phase)
                assertTrue(n("gold")>=0&&hp in 1..n("max"))
            }
        }
        for(i in relics.indices)with(game()){
            grant(i);act(0);act(1);act(4)
            assertTrue(has(i))
            assertTrue(relicLabel(i).isNotBlank())
        }
    }
    @Test fun curseAndOpeningLossAreAppliedOnce(){
        val t=game(0,4,2)
        assertEquals(70,t.n("max"));assertEquals(63,t.hp)
        assertEquals(t.hp,t.restore().hp)
        with(game(2,3,3)){
            assertEquals(1,n("frail")+n("vulnerable"))
            act(4)
            assertEquals(0,n("frail")+n("vulnerable"))
        }
    }
    @Test fun finalPairCannotBeLootedOrSkipped(){
        with(game(0,5,1)){
            put("floor",50);put("room",2);grant(3);put("revived",1);startEncounter()
            assertTrue(sealedTurn)
            assertFalse(canAct(3))
            val hpBefore=hp;act(0);assertEquals(hpBefore,hp)
            act(4);assertEquals(2,n("turn"))
            put("enemy",1);put("poison",3);put("pot",3)
            val health=hp;val cash=n("gold")
            act(4)
            assertTrue(sealedTurn);assertEquals(1,n("turn"))
            assertEquals(health,hp);assertEquals(cash,n("gold"))
            assertEquals(3,n("pot"));assertEquals(1,n("revived"))
            assertEquals(0,n("poison"));assertEquals(1,n("secondBoss"))
            with(restore()){
                act(4);put("enemy",1);act(0)
                assertEquals("victory",phase);assertEquals(2,n("battles"))
                act(0);assertEquals(2,n("battles"))
                choose(0);assertEquals(51,floor);assertEquals("route",phase);assertEquals(1,n("endless"))
            }
        }
    }
    @Test fun battleCostsAndDamagePreview(){
        for(rank in 0..5)for(zone in 0..4)for(type in 0..2)for(variant in 0..3){
            with(game(rank=rank,pact=3)){
                put("floor",zone*10+1);put("room",type);put("variant",variant);startEncounter()
                act(1);val before=hp;val predicted=threat+passiveLoss
                act(4)
                assertEquals(predicted,before-hp)
            }
        }
    }
    @Test fun turnLimitOnControlAndLeech(){
        for(job in 1..3)with(game(job)){
            put("enemy",200);put("hp",30)
            if(job==1){
                grant(17);repeat(3){act(0)}
                assertEquals(32,hp)
            }else{
                act(2);assertEquals(0,threat);act(4);act(2)
                assertTrue(n("control")>0)
                assertEquals(0,n("evade")+n("freeze"))
            }
        }
    }
    @Test fun cannotDuplicateLootOrForgeAndNoOldSaveMigration(){
        val old=Tower().apply{start(3)}
        assertFalse(old.restore().fifty)
        with(game(4,2)){
            put("room",1);offerRelics()
            assertEquals(2,offers);choose(2);assertEquals("loot",phase)
            val item=n("pick0")
            choose(0);assertTrue(has(item))
            assertTrue(smelting(item));assertFalse(has(item));assertEquals(1,n("found$item"))
            grant(26);assertFalse(smelting(26))
            val saved=restore();assertFalse(saved.smelting(26))
            val gold=saved.n("gold");saved.choose(3)
            assertEquals(gold,saved.n("gold"))
        }
    }
    @Test fun tradeIsOptionalAndCannotBeClaimedTwice(){
        with(game(rank=2)){
            put("floor",9);put("room",1);offerRelics()
            assertTrue(tradeCost>0)
            val target=n("pick0")
            put("gold",tradeCost-1);choose(0)
            assertFalse(has(target));assertEquals("loot",phase)
            put("gold",tradeCost)
            with(restore()){
                choose(0);assertTrue(has(target))
                assertEquals(0,n("gold"));assertEquals(10,floor)
                val saved=data.toString()
                choose(3);assertEquals(saved,data.toString())
            }
        }
    }

    @Test fun eliteCounterResetsAfterChangingTactics(){
        with(game()){
            put("room",1);startEncounter()
            repeat(2){act(1);act(4)}
            assertTrue(readGuard)
            val reduced=guardValue
            act(0);act(4)
            assertFalse(readGuard);assertTrue(guardValue>reduced)
        }
    }

    @Test fun savesCannotSkipARoomOrDuplicateBossSupply(){
        var run=game(rank=2)
        repeat(50){i->
            assertEquals(i+1,run.floor)
            if(run.phase=="route")run.choose((0..1).first{run.canEnter(run.step,it)})
            run=run.restore()
            if(run.phase=="room"){run.choose(2)}
            else {
                assertEquals("fight",run.phase)
                run.put("enemy",1);run.put("shield",0);run.act(0)
                if(run.phase=="loot")run.choose(3)
                if(run.phase=="supply"){
                    val stock=run.n("pot")
                    run=run.restore()
                    run.choose(1)
                    assertEquals(stock+1,run.n("pot"))
                    assertEquals("route",run.phase)
                }
            }
        }
        assertEquals("victory",run.phase)
        assertEquals(40,run.n("battles"))
    }

    @Test fun concessionBypassesReviveInNewTower(){
        with(game(2,4)){
            grant(3);concede()
            assertEquals("lost",restore().phase)
            assertEquals(0,hp)
        }
    }
}
