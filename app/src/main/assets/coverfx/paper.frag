precision highp float;
uniform sampler2D cover;
uniform float time;
uniform vec3 energy;
varying mediump vec2 uv;
const float PI=3.14159265;
const vec3 ice=vec3(.39,.84,1.), amber=vec3(1.,.63,.18), rose=vec3(1.,.19,.45);
vec3 art(vec2 p){return texture2D(cover,p).rgb;}
float lum(vec3 rgb){return dot(rgb,vec3(.27,.58,.15));}
float sat(float x){return clamp(x,0.,1.);}
float wave(float x){return .5+.5*sin(x);}
float band(float x,float w){return 1.-smoothstep(0.,w,abs(x));}
float bell(vec2 d){return max(0.,1.-dot(d,d));}
float oval(vec2 p,float x,float y,float w,float h){return bell((p-vec2(x,y))/vec2(w,h));}
float rect(vec2 p,float x,float y,float w,float h){
    vec2 d=abs(p-vec2(x,y))-vec2(w,h);return 1.-smoothstep(-.006,.006,max(d.x,d.y));
}
float rnd(vec2 p){vec3 q=fract(vec3(p.xyx)*.1031);q+=dot(q,q.yzx+33.33);return fract((q.x+q.y)*q.z);}
float noise(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);
    return mix(mix(rnd(i),rnd(i+vec2(1,0)),f.x),mix(rnd(i+vec2(0,1)),rnd(i+1.),f.x),f.y);}
float edge(vec2 p){vec2 d=vec2(.003,0.);
    return sat(2.*length(vec2(lum(art(p+d)-art(p-d)),lum(art(p+d.yx)-art(p-d.yx)))));}
float run(float position,float speed,float width){return band(position-mix(-width,1.+width,fract(time*speed)),width);}
float spark(vec2 d,float size){
    d=abs(d)/size;
    return .65*bell(d*2.)+band(d.x,.045)*band(d.y,1.)+band(d.y,.045)*band(d.x,1.);
}
float motes(vec2 p,float n,float drift){
    vec2 g=p*n+vec2(0.,time*drift);
    float h=rnd(floor(g));return smoothstep(.36,.9,h)*bell((fract(g)-.22-.55*h)*9.)*wave(h*35.+time*2.);
}
vec3 spectral(float t){return .54+.46*cos(6.283*t+vec3(.2,2.3,4.5));}
void main(){
    vec2 p=uv,d=p-.5;
    float x=p.x,y=p.y,r=length(d),t=time;
    vec3 c=art(p),o=c;
    float l=lum(c),k=max(c.r,max(c.g,c.b))-min(c.r,min(c.g,c.b));
    float red=sat(3.*(c.r-max(c.g,c.b))),blue=sat(3.*(c.b-c.r));
    float v=wave(t*1.24),grain=rnd(floor(p*420.));
    float bass=energy.x,mid=energy.y,treble=energy.z;
    /*material*/
    gl_FragColor=vec4(clamp(o,0.,1.),1.);
}
