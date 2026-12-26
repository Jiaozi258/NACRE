package com.asmrhelper.ui.games

import android.content.SharedPreferences
import java.time.LocalDateTime

// Columns use identical context indices, but each reply is written as a complete line.
internal val botLines by lazy { listOf(voice8,voice9,voice10) }
internal fun voice(id:Int)=when(id){
    0->voice0;1->voice1;2->voice2;3->voice3;5->voice4;6->voice5;7->voice6;8->voice7
    else->error("向导按语气选取")
}
internal val townDates=listOf(101,214,308,312,401,501,504,520,601,602,701,801,901,910,1001,1002,1007,1031,1101,1111,1201,1221,1224,1225,1231)
internal fun topics(bond:Int):List<Int> = buildList {
    addAll(0..64)
    if(bond>=12){addAll(190..224);addAll(225..234)}
    if(bond>=24){addAll(235..244);addAll(265..274)}
    if(bond>=36){addAll(245..254);addAll(275..284)}
    if(bond>=48){addAll(255..264);addAll(285..294)}
    if(bond>=60)addAll(295..299)
}
internal fun dailySpeech(p:SharedPreferences,id:Int,now:LocalDateTime,bond:Int,newDay:Boolean):Speech{
    val day=now.toLocalDate().toEpochDay().toInt()
    val count=p.getInt("talkCount$id",0)
    val date=townDates.indexOf(now.monthValue*100+now.dayOfMonth)
    val hour=when(now.hour){in 5..10->0;in 11..13->1;in 14..17->2;in 18..22->3;else->4}
    val week=when(now.dayOfWeek.value){1->90;5->92;6->93;7->94;else->91}
    val pool=topics(bond)
    val e=p.edit().putInt("talkCount$id",count+1)
    fun pick(key:String,choices:List<Int>):Int{
        val k="script$id/$key"
        val i=p.getInt(k,0)
        e.putInt(k,i+1)
        return choices[(i*31+id*3)%choices.size]
    }
    val idx=when{
        date>=0 && p.getInt("holiday$id",0)!=day->{e.putInt("holiday$id",day);125+date}
        newDay&&day%4==0->week
        newDay->pick("hour$hour",List(5){65+hour*5+it})
        count%9==5->pick("weather${weather(now)}",List(5){95+weather(now)*5+it})
        count%7==3->pick("game",(150..189).toList())
        count%3==2&&bond>=12->pick("close",pool.drop(65))
        else->pick("free",(0..64).toList())
    }
    e.apply()
    val text=voice(id)[idx]
    val mood=when{
        idx in 247..249||idx==279||listOf("怕","累","舍不得","想念","没睡","难过").any{text.contains(it)}->"sad"
        text.contains("！")||idx in 125..149||idx>=255->"happy"
        else->"normal"
    }
    val greeting=if(newDay&&date<0&&hour==0&&!text.startsWith("早"))"早上好！" else ""
    return Speech(greeting+text,mood)
}
