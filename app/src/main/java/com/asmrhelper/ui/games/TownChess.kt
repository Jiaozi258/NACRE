package com.asmrhelper.ui.games

import kotlin.math.*
import kotlin.random.Random

internal data class Turn(val from:Int,val to:Int,val promote:Char=' ',val special:Int=0)

// Uppercase moves north. special 1 = en passant, 2 = castling.
internal data class Position(
    val east:Boolean, val board:String, val white:Boolean=true,
    val rights:String="KQkq", val ep:Int=-1, val silent:Int=0
) {
    val width get()=if(east) 9 else 8
    val rows get()=if(east) 10 else 8
    companion object {
        fun start(east:Boolean):Position {
            val top=if(east) "rnbakabnr........."+".c.....c."+"p.p.p.p.p........."
                else "rnbqkbnrpppppppp................"
            return Position(east,top+top.chunked(if(east)9 else 8).reversed().joinToString("").uppercase(),
                rights=if(east) "" else "KQkq")
        }
    }
    fun inCheck(side:Boolean=white):Boolean {
        val king=board.indexOf(if(side)'K' else 'k')
        if(king<0)return true
        for(i in board.indices) if(board[i]!='.' && board[i].isUpperCase()!=side && attacks(i,king))return true
        return false
    }
    private fun between(i:Int,j:Int):Int {
        val step=(j%width-i%width).sign+width*(j/width-i/width).sign
        var k=i+step
        var n=0
        while(k!=j){ if(board[k]!='.')n++;k+=step }
        return n
    }
    private fun attacks(i:Int,j:Int):Boolean {
        if(i==j)return false
        val w=width
        val x=j%w
        val y=j/w
        val a=x-i%w
        val b=y-i/w
        val dx=abs(a)
        val dy=abs(b)
        val up=board[i].isUpperCase()
        val palace=x in 3..5 && (if(up)y>=7 else y<=2)
        val straight=a==0 || b==0
        val step=if(up)-1 else 1
        return when(board[i].lowercaseChar()){
            'p' -> if(!east) dx==1 && b==step else
                (a==0 && b==step) || (dx==1 && b==0 && if(up)i/w<=4 else i/w>=5)
            'r' -> straight && between(i,j)==0
            'c' -> straight && between(i,j)==(if(board[j]=='.')0 else 1)
            'n' -> dx*dy==2 && (!east || board[i+a/2+(b/2)*w]=='.')
            'b' -> if(east) dx==2 && dy==2 && (if(up)y>=5 else y<=4) &&
                board[(i+j)/2]=='.' else dx==dy && between(i,j)==0
            'a' -> palace && dx==1 && dy==1
            'q' -> (straight || dx==dy) && between(i,j)==0
            'k' -> if(east) (palace && dx+dy==1) ||
                (a==0 && board[j].lowercaseChar()=='k' && between(i,j)==0) else max(dx,dy)==1
            else -> false
        }
    }

    fun moves(only:Int?=null): List<Turn> {
        val out=ArrayList<Turn>()
        fun allow(t:Turn){ if(!after(t).inCheck(white))out.add(t) }
        for(i in board.indices){
            val ch=board[i]
            if(only!=null && i!=only || ch=='.' || ch.isUpperCase()!=white)continue
            for(j in board.indices){
                if(board[j]!='.' && (board[j].isUpperCase()==white || board[j].lowercaseChar()=='k'))continue
                if(!east && ch.lowercaseChar()=='p'){
                    val step=if(white)-8 else 8
                    if(j==ep && attacks(i,j)){allow(Turn(i,j,special=1));continue}
                    if(board[j]=='.'){
                        if(j!=i+step && !(i/8==(if(white)6 else 1) && i+step*2==j && board[i+step]=='.'))continue
                    }else if(!attacks(i,j))continue
                    if(j/8==0 || j/8==7){for(c in "QRBN")allow(Turn(i,j,c));continue}
                }else if(!attacks(i,j))continue
                allow(Turn(i,j))
            }
            if(!east && ch.lowercaseChar()=='k' && i==(if(white)60 else 4) && !inCheck()){
                for(dir in listOf(-1,1)){
                    val flag=if(dir==1)'K' else 'Q'
                    val r=i+if(dir==1)3 else -4
                    if((if(white) flag else flag.lowercaseChar()) in rights && board[r]==(if(white)'R' else 'r')
                        && between(i,r)==0 && !after(Turn(i,i+dir)).inCheck(white))
                        allow(Turn(i,i+dir*2,special=2))
                }
            }
        }
        return out
    }
    fun after(t:Turn):Position {
        val a=board.toCharArray()
        val i=t.from
        val j=t.to
        val ch=a[i]
        a[i]='.'
        a[j]=if(t.promote==' ')ch else if(white)t.promote else t.promote.lowercaseChar()
        if(t.special==1)a[j+if(white)8 else -8]='.'
        if(t.special==2){
            val r=if(j>i)i+3 else i-4
            a[(i+j)/2]=a[r];a[r]='.'
        }
        val next=rights.filter { f ->
            val corner=when(f){'Q'->56;'K'->63;'q'->0;else->7}
            corner!=i && corner!=j && i!=(if(f.isUpperCase())60 else 4)
        }
        return Position(east,a.concatToString(),!white,next,
            if(!east && ch.lowercaseChar()=='p' && abs(i-j)==16)(i+j)/2 else -1,
            if(board[j]!='.' || ch.lowercaseChar()=='p')0 else silent+1)
    }
    fun draw():Boolean {
        if(silent >= (if(east)120 else 100))return true
        val pieces=board.lowercase().filter { it!='.' && it!='k' }
        return if(east) pieces.all { it=='a'||it=='b' }
            else pieces.isEmpty() || pieces.length==1 && pieces[0] in "nb" ||
                pieces.all { it=='b' } && board.indices.filter { board[it].lowercaseChar()=='b' }
                    .map { (it%8+it/8)%2 }.distinct().size==1
    }
    private fun value(c:Char)=when(c.lowercaseChar()){
        'r' -> if(east)900 else 500
        'c' -> 460
        'p' -> 100
        'n' -> if(east)410 else 310
        'b' -> if(east)200 else 325
        'a' -> 200
        'q' -> 920
        else -> 0
    }
    private fun score():Int {
        var s=0
        for(i in board.indices){
            val c=board[i]
            if(c=='.')continue
            val progress=if(c.isUpperCase()) rows-1-i/width else i/width
            val bonus=when(c.lowercaseChar()){
                'p'->progress*6+if(east && progress>=5)93 else 0
                'n','c','b'->18-abs(i%width-4)*3-abs(i/width-4)*2
                else -> 0
            }
            s+=(value(c)+bonus)*(if(c.isUpperCase()==white)1 else -1)
        }
        return s
    }
    fun choose(level:Int,random:Random=Random.Default):Turn? {
        val options=moves()
        if(level==0)return options.randomOrNull(random)
        var nodes=0
        fun search(pos:Position,depth:Int,lower:Int,upper:Int):Int {
            if(depth<=0 || ++nodes>2100 || Thread.currentThread().isInterrupted)return pos.score()
            val choices=pos.moves()
            if(choices.isEmpty())return if(east || pos.inCheck()) -90000-depth else 0
            if(pos.draw())return 0
            var best=lower
            for(m in choices.sortedByDescending { value(pos.board[it.to]) }){
                best=max(best,-search(pos.after(m),depth-1,-upper,-best))
                if(best>=upper)break
            }
            return best
        }
        var high=-100000
        var result:Turn?=null
        for(m in options.shuffled(random).sortedByDescending { value(board[it.to]) }){
            val s= -search(after(m),level,-100000,-high)
            if(s>high){ high=s;result=m }
        }
        return result
    }
}

internal fun Position.oriented(index:Int,first:Boolean)=if(first)index else board.lastIndex-index
