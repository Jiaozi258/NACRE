precision mediump float;
uniform sampler2D cover;
uniform mediump int layer;
uniform float cool;
uniform highp float time;
varying vec2 uv;
varying vec3 N;
varying float depth;
void main(){
    vec3 base=texture2D(cover,uv).rgb;
    float t=float(time);
    vec3 col=base;
    float a=1.;
#if MODEL == 12
    float mask=1.-smoothstep(.19,.48,max(base.r,max(base.g,base.b))-min(base.r,min(base.g,base.b)));
    mask=max(mask,1.-smoothstep(.08,.26,max(base.r,max(base.g,base.b))));
    vec3 paper=texture2D(cover,vec2(.095+.135*uv.y,.06+uv.x*.17)).rgb;
    if(uv.x<.033||uv.y>.975)mask=0.;
#elif MODEL == 15
    float mask=1.-smoothstep(.155,.29,base.r-base.g);
    if(distance(uv,vec2(.49,.446))<.038)mask=1.;
    vec3 paper=texture2D(cover,uv+vec2(.28,0.)).rgb;
#else
    float mask=1.;
    vec3 paper=texture2D(cover,vec2(.09+.02*uv.x,.735+.066*uv.y)).rgb;
#endif
    if(layer==0){
#if MODEL == 15
        float region=(1.-smoothstep(.122,.153,abs(uv.x-.497)))*(1.-smoothstep(.16,.193,abs(uv.y-.529)));
        col=mix(base,paper,region);
#elif MODEL == 12
        if (uv.x>.061 && uv.x<.44 && uv.y>.227 && uv.y<.976)
            col=mix(base,paper,smoothstep(.04,.64,mask));
#else
        float margin=(1.-smoothstep(.384,.41,abs(uv.x-.42)))*(1.-smoothstep(.44,.47,abs(uv.y-.508)));
        if (uv.y>.586 && uv.x<.294) margin=0.;
        col=mix(base,paper,margin);
#endif
    }else if(layer==2){
        col=vec3(.045,.008,.005);
        a=mask*.33;
#if MODEL == 19
        discard;
#endif
    }else if(layer==3){
        if(mask<.26) discard;
#if MODEL == 19
        mask=smoothstep(.018,.078,length(base-paper));
        if (mask<.14) discard;
#endif
        vec3 n=normalize(N);
        vec3 L=normalize(vec3(mix(-.74,.74,cool)+.28*sin(t*.6),-.45,.84));
        float diffuse=dot(n,L);
        float spec=pow(max(0.,dot(n,normalize(L+vec3(0.,0.,1.)))),18.);
        float rim=pow(1.-abs(n.z),3.);
#if MODEL == 12
        vec3 alloy=mix(vec3(1.,.63,.16),vec3(.27,.72,1.),cool);
        col=base*(.78+.34*diffuse)+alloy*(.27*spec+.19*rim+.052*max(diffuse,0.));
#elif MODEL == 15
        col=base*(.82+.34*diffuse)+vec3(1.,.74,.57)*(.09*spec+.155*rim)+.04*depth;
#else
        col=base*(.87+.22*diffuse)+vec3(.17,.13,.06)*rim;
#endif
    }
#if MODEL == 19
    if(layer==0 || layer==3){
        vec2 g=(uv+vec2(.012*sin(t*.48),t*.023))*vec2(15.,13.);
        vec2 id=floor(g);
        float rnd=fract(sin(dot(mod(id,41.),vec2(4.17,23.81)))*137.5);
        float dust=1.-smoothstep(.007,.046,length(fract(g)-(.24+rnd*.52)));
        if(layer==0||rnd>.82)col+=vec3(.19,.16,.11)*dust*(.45+.5*sin(rnd*7.+t));
    }
#endif
    gl_FragColor=vec4(col,a);
}