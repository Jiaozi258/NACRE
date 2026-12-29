package com.asmrhelper.ui.games

import kotlin.random.Random

/** Offline, repeatable balance probe. Does not ship in the APK. */
internal object ClimbSimulation {
    private val builds = mapOf(
        5 to listOf(23),6 to listOf(17),7 to listOf(9,14,48),8 to listOf(9,10),
        9 to listOf(25,43,77),10 to listOf(34,74,33),11 to listOf(21,30,70),
        12 to listOf(22,29,55),13 to listOf(49,65,66),14 to listOf(51,52,31),
        15 to listOf(35,42,17),16 to listOf(0,9,10),17 to listOf(19,20,74),
        21 to listOf(19,20,74),22 to listOf(35,42,17),23 to listOf(49,65,66),24 to listOf(34,19,63)
    )
    private val priority = listOf(49,65,35,34,63,37,66,48,3,20,23,17,42,19,74,36,14,15,25,21,22,56,12,50,51,8,11,18,24,45)
    private fun Tower.tactic():Int {
        val ap=n("ap")
        val atk=n("power")+1
        if(ap==0)return 4
        if(enemy+n("shield")<=atk)return 0
        if(canAct(2) && job in 2..3 && n("control")==0 && threat>0)return 2
        if(canAct(2) && enemy+n("shield")<=atk*ap+when(job){1->8;3->n("magic");4->2+n("forge");else->0} &&
            (job!=1 || enemy>atk*ap))return 2
        if(threat>0 && n("guards")==0 && enemy+n("shield")>ap*atk && guardValue>0)return 1
        if(canAct(2) && (job!=1 || enemy<=atk*ap+8))return 2
        return 0
    }
    @JvmStatic fun main(args:Array<String>){
        val count=args[0].toInt()
        for(rank in args[1].split(',').map(String::toInt))for(mode in args[2].split(',').map(String::toInt)){
            val scores=IntArray(5)
            val sites=IntArray(5)
            var won=0;var first=0;var fights=0;var turns=0;var actionCount=0
            for(job in 0..4)for(seed in 0 until count){
                val t=Tower(rng=Random(seed))
                t.startClimb(job,rank,if(args.size>3)args[3].toInt() else 1+seed%3)
                builds[mode]?.forEach(t::grant)
                var steps=0
                with(t){
                    while(phase!="lost"&&phase!="victory"){
                        check(++steps<2500){"stuck $phase $floor $message"}
                        when(phase){
                            "fight"->{
                                val before=n("battles")
                                val turn=n("turn")
                                val a=when{
                                    sealedTurn->4
                                    mode!=0 && canAct(3) && (hp<=n("max")-18 || hp<=threat+passiveLoss)->3
                                    n("ap")==0->4
                                    mode>=19 && n("guards")==0->1
                                    (mode==3 || mode>=19) && canAct(2)->2
                                    mode==4 || mode==17 || mode==18->tactic()
                                    mode==9 || mode==10->1
                                    mode==14 && canAct(2)->2
                                    else->0
                                }
                                act(a);actionCount++
                                if(a==4)turns++
                                if(n("battles")>before){fights++;if(turn==1)first++}
                            }
                            "route"->{
                                val lanes=(0..1).filter{canEnter(step,it)}
                                val lane=if(mode==2 || mode==4 || mode==18 || mode==20)lanes.maxBy {
                                    when(node(step,it)/10){
                                        4->8;5->if(hp<n("max")-10)7 else 1;8->6;6->5;9->4;3->2
                                        else->if(node(step,it)%10==1)1 else 0
                                    }
                                } else lanes.first()
                                choose(lane)
                            }
                            "room"->{
                                val selection=when(room){
                                    5->if(hp<n("max")-9)0 else 1
                                    4->if(n("pot")==0)0 else 1
                                    6->if(hp>20)0 else 1
                                    8->0
                                    9->if(hp>20)0 else 2
                                    else->2
                                }
                                choose(selection)
                                if(phase=="room")choose(2)
                            }
                            "loot"->{
                                choose(if(mode==0 || mode==1 || mode==18 || n("gold")<tradeCost)3 else if(mode==4 || mode==2 || mode==20)
                                    (0 until offers).maxBy{val item=n("pick$it")
                                        if(item==10 || item==26 || item==9)-2 else 100-(priority.indexOf(item).takeIf{it>=0}?:99)}
                                    else if(mode==3 || mode==19)0 else 3)
                            }
                            "supply"->choose(if(hp<=n("max")-16)0 else 1)
                            else->error(phase)
                        }
                    }
                    if(phase=="victory"){won++;scores[job]++}
                    sites[job]+=floor
                }
            }
            println("$rank $mode "+scores.joinToString(" ")+" | $won / ${count*5} | "+
                sites.joinToString(" "){(it/count).toString()}+" | $first $fights $turns $actionCount")
        }
    }
}
