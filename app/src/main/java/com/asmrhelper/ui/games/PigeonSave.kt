package com.asmrhelper.ui.games

import org.json.JSONArray
import org.json.JSONObject

internal data class Nest(val run:Run? = null, val wins:Int = 0, val losses:Int = 0,
    val endings:List<String> = emptyList(), val parcel:Cargo? = null, val best:Int = 0) {
    fun start(seed:Long, bird:Bird, daily:Boolean): Nest {
        if (run!=null && run.phase!=Flight.END) return this
        val fresh = Run(seed,bird,daily)
        return if (!daily && parcel!=null) copy(parcel=null,run=fresh.copy(beak=parcel)
            .note("上一只鸽子留下了${parcel.title}，替换初始物品。"))
            else copy(run=fresh)
    }
    fun abandon(): Nest = if (run==null || run.phase==Flight.END) this
        else record(run.finish("中途回巢"))
    fun play(expected:Run,index:Int,inventory:Boolean=false):Nest {
        if (run!==expected || run.phase==Flight.END) return this
        val game = Journey(run)
        val next = if (inventory) {
            val move=game.inventory().getOrNull(index) ?: return this
            move.apply(run).copy(step=run.step+1).note(move.title)
        } else {
            if(index !in game.page.moves.indices) return this
            game.act(index)
        }
        return record(next)
    }
    private fun record(next:Run):Nest {
        val current = copy(run=next,best=maxOf(best,next.chapter*6+next.stop+(if(next.phase==Flight.LETTER || next.phase==Flight.END && next.hp==0 && next.stop==5)1 else 0)))
        if (next.phase!=Flight.END) return current
        val success=next.meat>0 && next.ending!="中途回巢"
        return current.copy(wins=wins+if(success)1 else 0,losses=losses+if(success)0 else 1,
            endings=(endings+next.ending).distinct(),parcel=if(next.daily) parcel else next.mailed?:next.beak)
    }
}

internal object NestCodec {
    private fun JSONArray.strings() = List(length()) { getString(it) }
    private fun JSONObject.cargo(key:String) = optString(key).takeIf { it.isNotBlank() }?.let(Cargo::valueOf)
    fun encode(n:Nest) = JSONObject().apply {
        put("version",1)
        put("wins",n.wins); put("losses",n.losses); put("best",n.best)
        put("endings",JSONArray(n.endings)); put("parcel",n.parcel?.name?:"")
        n.run?.let { r ->
            put("run",JSONObject().apply {
                put("seed",r.seed.toString()); put("bird",r.bird.name); put("daily",r.daily)
                put("chapter",r.chapter); put("stop",r.stop); put("phase",r.phase.name); put("side",r.side)
                put("meat",r.meat); put("feather",r.feather); put("chase",r.chase); put("armor",r.armor)
                put("flock",r.flock); put("lies",r.lies); put("beak",r.beak?.name?:"")
                put("belly",JSONArray(r.belly.map { it.name })); put("talents",JSONArray(r.talents.map { it.name }))
                put("rat",r.rat); put("rescued",r.rescued); put("flew",r.flew)
                put("echo",r.echo?.name?:""); put("scouted",r.scouted); put("hp",r.hp)
                put("round",r.round); put("step",r.step); put("ending",r.ending)
                put("log",JSONArray(r.log)); put("mailed",r.mailed?.name?:"")
            })
        }
    }.toString()

    fun decode(text:String): Nest {
        val root=JSONObject(text)
        require(root.getInt("version")==1)
        val run=root.optJSONObject("run")?.run {
            Run(getString("seed").toLong(),Bird.valueOf(getString("bird")),getBoolean("daily"),
                getInt("chapter"),getInt("stop"),Flight.valueOf(getString("phase")),getInt("side"),
                getInt("meat"),getInt("feather"),getInt("chase"),getInt("armor"),getInt("flock"),
                getInt("lies"),cargo("beak"),getJSONArray("belly").strings().map(Cargo::valueOf),
                getJSONArray("talents").strings().map(Talent::valueOf).toSet(),getBoolean("rat"),
                getBoolean("rescued"),getBoolean("flew"),cargo("echo"),getBoolean("scouted"),
                getInt("hp"),getInt("round"),getInt("step"),getString("ending"),
                getJSONArray("log").strings(),cargo("mailed"))
        }
        if (run!=null) {
            require(run.stop in 0..5 && run.side in 0..1 && run.chapter>=0 && run.step>=0 && run.round>=0)
            require(run.meat in 0..run.cap && run.feather in 0..6 && run.chase in 0..6 && run.armor in 0..6)
            require(run.flock in 0..3 && run.belly.size<=2 && run.lies in 0..2)
            require(run.phase==Flight.END || run.meat>0)
            require(when(run.phase) {
                Flight.FORK,Flight.SITE -> run.stop<5
                Flight.PICK -> run.stop==2 || run.stop==4
                Flight.BOSS -> run.stop==5 && run.hp>0
                Flight.LETTER -> run.stop==5 && run.hp==0 && run.chapter%3==2
                Flight.END -> run.ending.isNotBlank()
            })
        }
        return Nest(run,root.getInt("wins"),root.getInt("losses"),root.getJSONArray("endings").strings(),
            root.cargo("parcel"),root.getInt("best"))
    }
}
