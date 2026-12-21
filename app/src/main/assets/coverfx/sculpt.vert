precision highp float;
attribute vec3 pos,normal;
uniform highp float time;
uniform mediump int layer;
uniform mediump float cool;
varying mediump vec2 uv;
varying mediump vec3 N;
varying mediump float depth;
void main(){
    uv=pos.xy;
    float phase=time*.65;
#if MODEL == 12
    vec2 pivot=vec2(.22,.52);
    vec2 turn=vec2(.116*sin(phase),.045*cos(phase));
#elif MODEL == 15
    vec2 pivot=vec2(.49,.60);
    vec2 turn=vec2(.25*sin(phase),.06*cos(phase));
#else
    vec2 pivot=vec2(.52,.45);
    vec2 turn=vec2(.088*cos(phase),.146*sin(phase));
#endif
    vec2 cs=cos(turn),sn=sin(turn);
    mat3 yaw=mat3(cs.x,0.,-sn.x,0.,1.,0.,sn.x,0.,cs.x);
    mat3 pitch=mat3(1.,0.,0.,0.,cs.y,-sn.y,0.,sn.y,cs.y);
    mat3 rot=pitch*yaw;
    vec3 world=rot*vec3(pos.xy-pivot,pos.z);
    N=rot*normal;
    depth=world.z;
    // Underpainted sheet, shadow and opaque volumes, in that order.
    vec2 p=pos.xy;
    float z=-.9;
    float w=1.;
    if(layer==2){
#if MODEL == 15
        p=vec2(pivot.x+world.x+pos.z*(.34+.19*sin(phase)),.658+(p.y-.66)*.13+pos.z*.09);
#else
        p=pivot+world.xy+vec2(mix(.14,-.14,cool),.09)*pos.z;
#endif
        z=-.82;
    }
    if(layer==3){
        w=1.-world.z*.28;
        p=pivot+world.xy/w;
        z=world.z*1.7;
    }
    gl_Position=vec4((p*2.-1.)*vec2(1.,-1.)*w,-z*w,w);
}