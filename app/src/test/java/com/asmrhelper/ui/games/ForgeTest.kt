package com.asmrhelper.ui.games

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class ForgeTest {
    private fun fight(j:Int,a:Int=0,up:Boolean=false,vararg items:Int)=Tower(rng=Random(7)).apply{
        startForge(j,0)
        put("awake",a);put("up",if(up)1 else 0)
        for(id in items)give(id)
        put("room",0);put("variant",2);forgeFight()
        put("enemy",200);put("full",200);put("shield",0)
    }

    @Test fun allRoutes(){
        val layouts=hashSetOf<String>()
        for(i in 0 until 1200){
            val t=Tower(rng=Random(i))
            t.startForge(i%5,i%6,2)
            with(t){
                put("floor",1+i%5*10);drawRegion()
                layouts+=(0..9).joinToString{(node(it,0)/10).toString()}
                assertTrue(n("shop") in 2..7 && n("camp") in 3..8)
                assertTrue(kotlin.math.abs(n("shop")-n("camp"))>1)
                assertTrue((0..9).any{split(it)&&node(it,0)/10!=node(it,1)/10})
                fun checkPath(path:List<Int>){
                    val c=path.size
                    if(c==10){
                        assertEquals(1,path.count{it==4});assertEquals(1,path.count{it==5})
                        assertEquals(if(rank>=2)2 else 1,path.count{it==1})
                        assertEquals(0,path.first());assertEquals(2,path.last())
                        assertFalse(path.zipWithNext().any{it.first==1&&it.second==1})
                        assertFalse(path.windowed(3).any{w->w.all{it>=3}})
                        return
                    }
                    change("route");put("floor",level*10+c+1)
                    val legal=(0..1).filter{canEnter(c,it)}
                    assertTrue(legal.isNotEmpty())
                    for(l in legal){put("path$c",l);checkPath(path+node(c,l)/10)}
                }
                checkPath(emptyList())
            }
        }
        assertTrue(layouts.size>100)
    }

    @Test fun pools(){
        assertEquals(40,ashLines.distinct().size)
        assertEquals(132,forgePool.sumOf{it.size})
        for((g,items) in forgePool.withIndex()){
            assertEquals(if(g<5)listOf(10,8,6) else listOf(6,4,2),(0..2).map{i->items.count{it.rarity==i}})
        }
        for(j in 0..4)for(a in 1..4)with(fight(j,a)){
            repeat(50){
                reward()
                val offers=(0..2).map{n("pick$it")}.filter{it>0}
                assertEquals(offers.distinct(),offers)
                assertTrue(offers.all{!owns(it)&&it<=36})
                if(j==0&&a==1)assertFalse(offers.any{it in 14..15})
                if(j==0&&a==2)assertFalse(15 in offers)
                offers.firstOrNull()?.let{give(it)}
            }
        }
    }

    @Test fun allGearPairsAndAwakenings(){
        for(j in 0..4)for(a in 1..4)for(id in 1..36)for(other in id+1..36){
            with(fight(j,a,id%2==0,id,other)){
                repeat(5){
                    if(phase=="fight"){
                        if(allowed(1)&&it%2==1)act(1)
                        var used=0
                        while(allowed(2)||allowed(0)){
                            assertTrue(++used<10)
                            act(if(allowed(2))2 else 0)
                        }
                        if(phase=="fight")act(4)
                    }
                    assertTrue(n("ap")>=0&&n("armor")>=0&&n("plating")>=0&&n("shield")>=0&&enemy>=0)
                    assertTrue(hp in 0..n("max")&&critChance<=100&&dodgeChance<=100)
                }
                forgeFight()
                assertEquals(0,n("doubleHit")+n("basic")+n("sharp")+n("loaded")+n("trick")+n("freeze"))
            }
        }
    }

    @Test fun counters(){
        with(fight(0)){
            act(2);assertEquals(9,n("armor"));enemyBlow(13)
            assertEquals(191,enemy);assertEquals(78,hp)
        }
        with(fight(0,1)){
            assertFalse(allowed(2));act(0);assertTrue(critChance>=10)
        }
        with(fight(0,2,true,21)){
            put("basic",3);put("fire",4);act(2)
            assertEquals(175,enemy) // round(4 × 1.2) × (3 + 2)
        }
        with(fight(0,3)){
            put("shield",7);act(2);assertEquals(4,n("armor"))
        }
        with(fight(1,1)){
            act(2);assertEquals(4,n("poison"));assertEquals(5,n("armor"))
            act(4);assertEquals(191,enemy);assertEquals(3,n("poison"))
        }
        with(fight(1,2,true,6,14,21)){
            act(2);act(2);assertEquals(13,n("armor"));assertEquals(180,enemy)
        }
        with(fight(1,3)){
            enemyBlow(42);assertEquals(69,hp);assertEquals(195,enemy)
        }
    }
    @Test fun rogueAndCannon(){
        with(fight(2,2)){
            act(1);act(2);act(4);assertFalse(allowed(2));act(0)
            assertTrue(enemy<=176);assertEquals(0,n("boost"));assertEquals(0,n("doubleHit"))
        }
        with(fight(2,3)){
            assertEquals(7,n("armor"));assertEquals(7,n("plating"));assertFalse(allowed(2))
            put("extraDodge",-16);put("move",17);put("variant",0);enemyBlow(n("attack"))
            assertEquals(6,n("plating"));forgeFight();assertEquals(7,n("plating"))
        }
        with(fight(3,1)){
            act(2);act(4);val before=hp;act(2);assertEquals(174,enemy);act(4)
            assertEquals(before,hp);assertEquals(1,skillPrice)
        }
        with(fight(3,2)){
            act(2);act(2);assertEquals(7,n("armor"));act(2)
            assertEquals(2,n("ap"));assertEquals(0,form)
        }
        with(fight(3,3)){
            act(0);assertEquals(2,n("armor"));val h=enemy
            act(1);assertEquals(h-3,enemy);assertEquals(8,n("armor"))
        }
    }
    @Test fun forge(){
        with(fight(4,1,true,1,11)){
            act(1);act(2);assertEquals(5,n("armor"));assertEquals(14,n("sharp"))
            act(4);act(0);assertEquals(0,n("sharp"))
        }
        with(fight(4,2)){
            act(2);act(2);act(4);assertEquals(196,enemy);assertEquals(2,n("fire"))
        }
        with(fight(4,3,true)){
            repeat(5){act(2);act(4)};assertEquals(6,n("built"))
        }
    }
    @Test fun cursesAndReset(){
        with(fight(2,3,false,35)){
            put("hp",1);put("enemy",1);acquireHex(0);act(0)
            assertEquals(13,hp);assertEquals(1,n("saved"))
            forgeFight();put("shield",0);put("hp",1);put("enemy",1);act(0);assertEquals("lost",phase)
        }
        with(fight(1,3,false,33)){
            acquireHex(0);acquireHex(1);acquireHex(3)
            assertEquals(9,potion(false));assertEquals(4,guardAmount)
            act(1);act(4);assertEquals(70,hp)
            assertEquals(6,guardAmount);assertFalse(acquireHex(2))
        }
        with(fight(2,2)){
            put("room",2);put("floor",50);put("rank",5);put("pact",1);forgeFight()
            assertTrue(stunned);act(4);assertEquals(1,n("turn"));act(2);put("enemy",1);act(0)
            assertEquals(1,n("secondBoss"));assertEquals(0,n("trick"));assertEquals(16,n("gold"))
            assertEquals(1,n("pot"));assertTrue(stunned)
        }
    }
    @Test fun shopAndSave(){
        with(fight(2)){
            change("market");openShop();put("gold",200)
            val first=n("slot0");choose(0);choose(0)
            assertEquals(182,n("gold"));assertTrue(owns(first))
            choose(100+first);assertEquals(188,n("gold"))
            choose(8);choose(8);choose(8)
            assertEquals(171,n("gold"));assertEquals(-1,n("slot0"))
            assertFalse((0..5).any{n("slot$it")==first})
            val clone=Tower(JSONObject(data.toString()))
            for(i in 0..5)assertEquals(n("slot$i"),clone.n("slot$i"))
            clone.choose(7);clone.choose(6);assertEquals(2,clone.n("large")+clone.n("pot"))
            assertTrue(clone.modern)
        }
    }
    @Test fun eventPagesAndDraft(){
        val pairs=mutableSetOf<Set<Int>>()
        repeat(150){seed->
            with(Tower(rng=Random(seed))){
                startForge(0,0);put("floor",10);put("room",2);forgeFight()
                give(14);give(15);put("enemy",1);act(0)
                assertEquals("awaken",phase)
                val pair=setOf(n("option0"),n("option1"))
                assertEquals(2,pair.size);pairs.add(pair)
                if(1 in pair){choose(1);assertFalse(owns(14)||owns(15));assertFalse(allowed(2))}
            }
        }
        assertEquals(6,pairs.size)
        for(s in stories.indices)for(i in 0..1)with(fight(0)){
            change("event");put("story",s);give(1);put("gold",80)
            assertTrue(eventLabel(i,true).isNotBlank())
            choose(i,true);assertTrue(hp>0&&n("gold")>=0)
        }
    }
    @Test fun noUniversalReadOrThaw(){
        with(fight(0,3)){
            put("floor",20);put("room",2);put("rank",5);forgeFight()
            repeat(3){
                put("attack",0);act(2);act(4)
            }
            assertEquals(82,hp)
        }
        with(fight(3,1)){
            put("room",1);put("rank",5);put("loaded",1);act(2);act(4)
            assertEquals(2,n("cold"));assertEquals(7,n("attack"))
            act(2);act(4);assertEquals(1,n("cold"))
            act(2);assertEquals(0,n("freeze"));assertEquals(2,n("weak"))
            act(4);assertEquals(0,n("cold"))
            forgeFight();assertEquals(0,n("cold"))
        }
    }

    @Test fun countersStayWithEnemy(){
        with(fight(1,2)){
            put("floor",40);put("room",2)
            act(2);act(2);act(4);assertTrue(intercept)
            val before=enemy
            act(2);assertEquals(before,enemy);assertFalse(intercept)
            act(2);assertTrue(enemy<before)
        }
        with(fight(0,1)){
            put("floor",20);put("room",2);put("ap",5)
            repeat(3){act(0)};assertTrue(readBasic)
            act(1);assertFalse(readBasic)
        }
        with(fight(4)){
            put("floor",10);put("room",2)
            repeat(2){act(1);act(4)}
            assertTrue(breach);assertEquals(3,guardable(8,6))
            act(0);act(4);assertFalse(breach)
        }
        with(fight(0)){
            put("floor",50);put("room",2);put("enemy",95)
            act(1);act(4);assertTrue(resisted(2))
            val preview=manualPreview;act(1);assertEquals(preview,n("armor"))
            act(4);act(4);assertFalse(resisted(2))
        }
    }

    @Test fun newRotations(){
        with(fight(0,2)){
            assertFalse(allowed(2))
            act(0);act(0);assertEquals(2,n("fire"))
            act(4);act(0);assertEquals(5,n("fire"))
            put("basic",14);assertEquals(60,burnFormula)
            put("ap",2);act(2);assertEquals(2,n("fire"))
        }
        with(fight(3,2,true)){
            act(2);act(0);act(2)
            assertEquals(10,n("armor"));assertEquals(0,n("ap"))
            act(2);assertEquals(1,n("ap"));act(2);assertFalse(allowed(2))
            act(4);act(2);act(2);act(2);act(2);act(2)
            assertEquals(1,n("ap"));assertEquals(0,form)
        }
        with(fight(4,1)){
            assertTrue(allowed(2));act(2);assertEquals(6,n("sharp"))
            act(0);assertEquals(2,n("armor"));assertEquals(0,n("sharp"))
        }
        with(fight(4,3)){
            act(2);act(4);assertEquals(2,n("armor"))
            repeat(2){act(2);act(4)}
            val before=enemy;act(2);assertEquals(before-17,enemy)
        }
    }

    @Test fun energyAndRelicBoundaries(){
        with(fight(1,2,false,22,31,36)){
            act(2);act(2);act(4)
            act(2);assertEquals(0,basicCost(0));act(2);act(4)
            assertEquals(4,n("ap"));act(0);assertEquals(4,n("ap"))
            act(1);assertEquals(3,n("ap"));act(0);assertEquals(2,n("ap"))
            act(4);assertEquals(4,n("ap"))
            repeat(12){debuff("weak",1);debuff("open",2)}
            assertEquals(3,n("weak"));assertEquals(4,n("open"))
        }
        with(fight(3,3,true)){
            put("ap",6);repeat(3){act(0)};assertEquals(4,n("armor"))
            val before=enemy;repeat(3){act(1)};assertEquals(before-6,enemy)
        }
        with(fight(2,2,true,21)){
            act(2);act(0);act(1)
            assertEquals(1,n("extraMark"));assertEquals(1,n("doubleHit"))
            forgeFight();assertEquals(0,n("extraMark"))
        }
        with(fight(2,1)){
            put("dodgesMiss",6);assertEquals(100,dodgeChance)
            assertFalse(enemyBlow(12));assertEquals(40,dodgeChance)
        }
        with(fight(1,3)){
            act(4);takeHit(43);act(4);assertTrue(shell)
            val life=hp;takeHit(12);assertEquals(life-1,hp)
            act(4);assertFalse(shell)
        }
    }

    @Test fun compassPersistsChoice(){
        with(fight(0,4,false,34)){
            change("event");put("story",8);choose(3)
            val alt=n("alternate")-1
            assertTrue(alt in stories.indices && alt!=8)
            choose(3);assertEquals(8,n("story"))
            val restored=Tower(JSONObject(data.toString()))
            restored.choose(4);assertEquals(alt,restored.n("story"))
            assertEquals(0,restored.n("alternate"))
        }
    }
    @Test fun chessBothSides(){
        for(east in listOf(true,false)){
            val p=Position.start(east)
            for(i in p.board.indices){
                assertEquals(i,p.oriented(i,true));assertEquals(i,p.oriented(p.oriented(i,false),false))
            }
            val q=p.after(p.choose(0)!!)
            assertFalse(q.white)
            assertTrue(q.moves().all{q.board[it.from].isLowerCase()})
        }
    }
}
