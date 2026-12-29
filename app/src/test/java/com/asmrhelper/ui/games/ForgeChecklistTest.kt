package com.asmrhelper.ui.games

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class ForgeChecklistTest {
    private fun battle(j:Int=0,a:Int=0,vararg gear:Int,foe:Int=0,up:Boolean=true)=Tower(rng=Random(351)).apply{
        startForge(j,0)
        put("awake",a);put("up",if(up)1 else 0)
        for(id in gear)give(id)
        put("floor",1+10*(if(foe>=20)foe-20 else foe/4))
        put("variant",foe%4);put("room",if(foe>=20)1 else 0)
        forgeFight()
        put("full",500);put("enemy",500);put("max",500);put("hp",500)
    }
    private fun Tower.expect(vararg pairs:Pair<String,Int>){
        for((key,v) in pairs)assertEquals("$job.$awake $key at t="+n("turn"),v,n(key))
    }
    private fun Tower.moves(vararg actions:Int){
        for(a in actions){assertTrue("illegal $job.$awake $a",allowed(a));act(a)}
    }

    @Test fun knightCriticalAndBurn(){
        with(battle(0,1,11,19)){
            assertFalse(allowed(2))
            assertEquals(12,critChance)
            moves(0);assertEquals(24+8*n("misses"),critChance)
            moves(0);assertEquals(minOf(100,96+8*n("misses")),critChance)
            put("hits",3);put("critDouble",0);assertEquals(36+8*n("misses"),critChance)
        }
        with(battle(0,2,4,6,10,17,foe=20)){
            expect("battleStr" to 2)
            moves(1,0,4);expect("secondBonus" to 8)
            put("ap",5);repeat(5){moves(0)}
            expect("basic" to 6,"fire" to 14)
            assertEquals(102,burnFormula)
            put("room",0);forgeFight();expect("battleStr" to 0)
        }
        with(battle(0,1,3,12,20)){
            put("ap",3);put("addedCrit",100)
            moves(0,0);assertEquals(475,enemy);assertEquals(12,manualPreview)
            moves(1);enemyBlow(10,true);expect("feathers" to 0,"armor" to 15)
        }
    }
    @Test fun knightGuard(){
        with(battle(0,4,7,15,16,23,24,27)){
            expect("armor" to 16)
            put("hex0",1);put("frail",1);put("playerFire",8);put("root",1)
            moves(2);expect("reserve" to 1,"frail" to 0,"playerFire" to 0,"root" to 0,"hex0" to 1)
            enemyBlow(8,true);expect("guardCarry" to 8,"pierceNext" to 12)
            moves(4);expect("armor" to 16)
            put("shield",12);moves(0);expect("shield" to 12,"pierceNext" to 0)
        }
        with(battle(0,1,18,23)){
            assertEquals(9,manualPreview);moves(1);assertEquals(6,manualPreview)
            put("room",2);hurt(250);expect("plating" to 6,"fire" to 0)
        }
    }
    @Test fun poison(){
        with(battle(1,1,1,2,3,10,12,19)){
            moves(0);expect("poison" to 4,"armor" to 6,"open" to 1)
            assertTrue(enemy<=485)
            moves(0);expect("poison" to 11,"venomHigh" to 3)
            val old=enemy;moves(4);expect("poison" to 9,"enemy" to old-21)
        }
        with(battle(1,1,11,20)){
            moves(2);expect("poison" to 6)
            moves(4);expect("poison" to 6)
            moves(2);expect("poison" to 11)
        }
        with(battle(1,1,14,17)){
            moves(2);expect("armor" to 10,"weak" to 2,"open" to 3,"poison" to 2)
        }
    }
    @Test fun cutsAndThorns(){
        with(battle(1,2,5,6,8,14,15,16,17,21,22,23)){
            put("hp",400)
            moves(2,2);expect("armor" to 13,"hp" to 402,"enemy" to 480,"thorns" to 3)
            moves(4);expect("thorns" to 6,"armor" to 10)
            moves(2);expect("hp" to 404)
            assertEquals(0,basicCost(0));moves(0);expect("ap" to 1,"freeBasic" to 0)
            put("attack",31);put("move",0);val old=hp
            moves(4);assertEquals(old+3,hp)
        }
        with(battle(1,3,16,23)){
            enemyBlow(90,true);expect("guardCarry" to 5,"thorns" to 5)
        }
    }
    @Test fun rogue(){
        with(battle(2,1,15,20,24)){
            expect("plating" to 3)
            repeat(3){put("extraDodge",100);enemyBlow(8)}
            expect("twin" to 1,"extraEnergy" to 1,"plating" to 9)
            put("shield",7);moves(0)
            assertTrue(enemy==487||enemy==481)
            expect("twin" to 0,"basic" to 1,"hits" to 1)
            moves(4);expect("ap" to 3)
        }
        with(battle(2,3,15,16,22,23)){
            put("plating",3);put("extraDodge",-100)
            moves(0,1);put("doubleHit",0);enemyBlow(8,true)
            expect("doubleHit" to 1,"plating" to 3)
            put("extraDodge",-100);enemyBlow(3,true);expect("plating" to 4)
            put("plating",1);put("extraDodge",-100);enemyBlow(3,true)
            expect("plating" to 0,"armor" to 13)
        }
        with(battle(2,1,16,18)){
            expect("armor" to 6);moves(4,4,4)
            expect("waste" to 2,"guardCarry" to 0)
        }
    }
    @Test fun cannon(){
        with(battle(3,3,1,9,11,13,19,22)){
            moves(2);expect("armor" to 6,"guardTotal" to 6)
            put("ap",5);moves(2);expect("armor" to 14,"guardTotal" to 8,"enemy" to 448)
            moves(2);expect("armor" to 31,"guardTotal" to 25)
            moves(2);expect("armor" to 68,"guardTotal" to 37)
            forgeFight();expect("guardTotal" to 0)
        }
        with(battle(3,1,14,20)){
            put("playerFire",3);put("brittle",3);put("ap",3)
            moves(2,2,4);expect("enemy" to 460,"playerFire" to 0,"ice" to 1,"brittle" to 0)
            put("ap",3);moves(2,2,4);expect("enemy" to 420,"ice" to 1)
        }
    }
    @Test fun starTransitions(){
        with(battle(3,2,1,11,13,14,19,20,21,22)){
            put("frail",3);moves(2,2);expect("armor" to 23,"frail" to 0)
            put("ap",3);moves(0,0,0);expect("freeze" to 1,"ice" to 0)
            moves(4);expect("armor" to 12,"ice" to 1)
            put("turn",5);moves(2);expect("ap" to 5,"armor" to 17)
            moves(2,2,2);expect("ap" to 3,"armor" to 36)
        }
        with(battle(3,3,7,10,15,16,17,18,20,21,23,24)){
            assertEquals(3,forgeThreat)
            put("ap",5);moves(0,1,1);expect("armor" to 23,"scales" to 8)
            val old=enemy;moves(0);assertTrue(old-enemy>=18)
            moves(4);expect("armor" to 16)
            val before=enemy;moves(4);expect("open" to 2,"enemy" to before-4,"armor" to 12)
        }
        with(battle(3,2,23,foe=1)){
            moves(2,2,2,2);expect("enemy" to 485)
        }
        with(battle(3,0,18)){moves(4);expect("hp" to 500)}
    }
    @Test fun commonGear(){
        with(battle(1,2,25,26,27,31,35,36)){
            expect("armor" to 4)
            put("hp",20);assertEquals(18,potion(false));moves(3);assertEquals(12,potion(false))
            takeHit(100);expect("hp" to 100,"armor" to 12,"saved" to 1)
            moves(4,4);expect("ap" to 8,"tempAp" to 2)
            moves(0,0,0,0,0,4);expect("ap" to 5,"tempAp" to 0)
            repeat(2){
                put("enemy",1);val old=n("gold");moves(0)
                expect("gold" to old+11);forgeFight()
                expect("ap" to 2,"bank" to 0)
            }
        }
    }
    @Test fun campAndShop(){
        with(battle(4,1,10,11)){
            change("camp");assertEquals(103,campHeal);choose(111)
            assertFalse(owns(11));expect("permaPlate" to 5)
            change("camp");choose(1);expect("strength" to 2)
            put("room",0);put("variant",0);forgeFight()
            expect("plating" to 5,"armor" to 5)
            val saved=Tower(JSONObject(data.toString()))
            saved.expect("permaPlate" to 5,"strength" to 2)
            change("market");openShop();put("gold",100)
            choose(8);expect("gold" to 95);choose(8);expect("gold" to 83)
            choose(8);expect("gold" to 83)
        }
    }
    @Test fun distributions(){
        with(battle()){
            for(r in 1..2){
                put("room",r)
                val counts=IntArray(3)
                repeat(1500){reward();counts[item(n("pick0")).rarity]++}
                if(r==1){
                    assertTrue(counts[0] in 750..900&&counts[1] in 450..600&&counts[2] in 100..200)
                }else assertTrue(counts[0]==0&&counts[2] in 1125..1275)
            }
        }
    }
    @Test fun mineAndGarden(){
        with(battle()){assertEquals(listOf(3,3),(0..1).map{hitPart(it,strikes())})}
        with(battle(foe=1)){expect("attack" to 0);moves(4);expect("attack" to 12)}
        with(battle(foe=2)){expect("shield" to 16);moves(0,4);assertTrue(n("shield") in 7..10)}
        with(battle(foe=3)){moves(4);expect("gold" to 10,"stolen" to 6);put("enemy",1);moves(0);expect("gold" to 22)}
        with(battle(foe=4)){moves(0,0);expect("hp" to 496)}
        with(battle(foe=6)){moves(4);assertEquals(0,manualPreview);moves(1);assertEquals(6,manualPreview)}
        with(battle(foe=7)){put("enemy",200);put("attack",14);moves(4);expect("enemy" to 212)}
    }
    @Test fun bellAndCity(){
        with(battle(foe=8)){moves(4,4);expect("attack" to 24)}
        with(battle(foe=9)){moves(0);expect("enemy" to 499);moves(0);assertTrue(enemy<=493)}
        with(battle(foe=10)){put("enemy",400);moves(4,4);expect("enemy" to 410,"hp" to 494)}
        with(battle(foe=11)){
            var doubles=0
            repeat(1000){forgeFight();if(strikes()==2)doubles++}
            assertTrue(doubles in 340..460)
            val old=enemy;moves(4);assertEquals(old-3,enemy)
        }
        with(battle(foe=12)){moves(4);expect("playerFire" to 8)}
        with(battle(foe=14)){moves(4);expect("frail" to 3,"brittle" to 3);assertEquals(4,manualPreview)}
        with(battle(foe=15)){
            expect("shield" to 12,"attack" to 9);moves(4);expect("attack" to 16)
            moves(4,4);expect("shield" to 18,"attack" to 15)
        }
        with(battle(foe=16)){assertEquals(listOf(2,3,5),(0..2).map{hitPart(it,strikes())})}
        with(battle(foe=17)){moves(4);expect("attack" to 17)}
    }
    @Test fun elites(){
        with(battle(foe=20)){
            moves(1,1);expect("enemyStr" to 8,"attack" to 14);moves(4);expect("hp" to 498)
        }
        with(battle(foe=21)){
            put("enemy",200);moves(4,1,4);expect("root" to 1,"hp" to 489,"enemy" to 201)
            moves(4);expect("root" to 0)
        }
        with(battle(foe=22)){
            moves(0,4,0,4,1);assertFalse(allowed(0));assertFalse(allowed(3))
            moves(4);assertTrue(allowed(0))
        }
        with(battle(foe=23)){
            expect("enemyPlate" to 20,"shield" to 20,"attack" to 16)
            moves(0,4);expect("shield" to 19,"attack" to 10)
            moves(4);expect("brittle" to 3,"frail" to 3,"vulnerable" to 3,"attack" to 0)
            moves(4);expect("attack" to 36);hurt(250)
            assertEquals(0,forgeThreat);val old=hp;moves(4,4,4);expect("hp" to old,"attack" to 22)
        }
        with(battle(0,1,foe=24)){
            val a=n("forecast")-1
            moves(a,a,4);expect("frail" to 1,"vulnerable" to 1,"barrage" to 6,"attack" to 12)
            assertEquals(7,strikes())
            val expected=hp-forgeThreat;moves(4,4);expect("hp" to expected,"barrage" to 0,"enemyStr" to 3)
        }
    }

    @Test fun thirdAttackAndControlLimits(){
        with(battle(0,3,19)){
            moves(0,0,4);assertEquals(60,thirdCrit)
            moves(2);assertEquals(0,thirdCrit)
            forgeFight();assertEquals(0,thirdCrit)
        }
        with(battle(3,2,21,31,36)){
            moves(4,4);expect("ap" to 9,"tempAp" to 2)
            moves(4);expect("ap" to 7,"tempAp" to 0)
            moves(4,2,2,2,2,2,2)
            expect("ap" to 5,"tempAp" to 0)
            moves(4);expect("ap" to 7)
            forgeFight();expect("ap" to 3)
        }
        with(battle(0,3,15)){
            put("pact",3);put("hex1",1);put("playerPoison",3);put("frail",1)
            put("vulnerable",1);put("entangle",6)
            moves(2)
            expect("pact" to 3,"hex1" to 1,"frail" to 0,"vulnerable" to 0,"playerPoison" to 0,"entangle" to 0)
        }
    }
    @Test fun speechAndMerchant(){
        with(battle()){
            expect("line" to 1)
            change("market");openShop();put("gold",0);choose(0);expect("line" to 26)
            put("gold",100);put("hexShop",0);put("slot5",19);choose(5);expect("line" to 28)
            choose(10);expect("line" to 30)
        }
        with(battle(1,1)){
            moves(2);expect("line" to 6)
            put("enemy",1);moves(4);expect("line" to 15)
        }
    }
}
