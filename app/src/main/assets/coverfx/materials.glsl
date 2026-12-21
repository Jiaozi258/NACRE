// @1
    float signMask=rect(p,.49,.53,.32,.25)*smoothstep(.34,.68,k);
    o+=signMask*vec3(.18,.12*wave(6.*y-t),.20*wave(5.*y+t))*(.24+.76*wave(8.*y-1.55*t));
    vec2 g=p*vec2(17.,8.);
    float h=rnd(vec2(floor(g.x),3.));
    g.y-=t*(.24+h*.46);
    vec2 q=(fract(g)-vec2(.28+.43*h,.5))*vec2(1.,1.85);
    float drop=band(length(q),.15)*smoothstep(.33,.78,rnd(floor(g)));
    o=mix(o,art(p-q*.45)+.4*band(q.y+.045,.024),drop);
// @2
    float emboss=lum(art(p+vec2(.003,-.003))-art(p-vec2(.003,-.003)));
    o+=(vec3(.9,.96,1.)+.24*c)*emboss*run(x+.24*y,.148,.28)*1.45;
// @3
    float a=fract(t*.19),fog=noise(vec2(x*32.+t*1.7,y*34.+t));
    vec2 mist=p-vec2(.76+.09*a,.405-.10*a);
    o+=vec3(.69,.62,.49)*bell(mist/vec2(.09+.16*a,.05+.11*a))*sin(a*PI)*(.24+.51*fog);
    o+=.25*edge(p)*oval(p,.828,.41,.14,.105)*wave(6.28*a-1.6);
// @4
    vec2 water=vec2(x*8.+sin(y*17.+t),y*15.+sin(x*16.-t));
    float pool=band(sin(water.x*2.+t)+sin(water.y*1.6-t*.7)+sin(water.x+water.y),.36);
    o+=blue*ice*pool*(.08+.25*(1.-y))*(1.-oval(p,.52,.5,.28,.39));
// @5
    float gold=sat((c.r-c.b)*3.)*smoothstep(.27,.68,l);
    float arc=atan(d.y+.04,d.x-.09);
    o+=amber*gold*(.25+.72*edge(p))*pow(wave(arc-1.47*t),6.);
    o+=motes(vec2(x,y+.11*sin(6.*x+t*.3)),12.,.02)*vec3(1.,.9,.68)*smoothstep(.28,.46,r);
// @6
    float dusk=wave(t*.57);
    o*=1.-.22*dusk*rect(p,.5,.51,.5,.40);
    o+=vec3(1.,.67,.21)*(.3+.65*wave(t*.82-1.))*oval(p,.565,.76,.081,.134)*(.24+l);
    o-=.062*smoothstep(.45,.59,noise(vec2(x*12.+t*.65,y*5.)))*rect(p,.55,.69,.29,.22);
// @7
    float paper=oval(p,.51,.118,.105,.088);
    float lag=pow(wave(t*1.5),2.)*.009;
    for(int j=1;j<=3;j++){
        float offset=float(j)*lag;
        o+=paper*.19*(art(p-vec2(offset*.45,offset))-art(p+vec2(offset*.45,offset)));
    }
// @8
    float leak=run(x-y*.18,.105,.14)*smoothstep(.22,.77,r);
    o.r+=leak*(.25+art(p+vec2(.008,0.)).r-c.r);
    o.gb*=1.-.36*leak;
// @9
    float bar=floor((x-.226)*36.);
    float level=bar<1.?bass:bar<2.?mid:treble;
    float meter=rect(p,.267,.29,.045,.174)*step(.24,fract(y*50.));
    float fill=.459-.34*max(level,.14+.1*wave(t*3.+bar));
    o=mix(o, mix(vec3(.16,1.,.33),amber,smoothstep(.28,.4,.5-y)),meter*(.08+.72*step(fill,y)));
    o+=meter*band(y-fill+.027,.012)*rose;
    o+=.12*amber*(1.-bass)*edge(p)*oval(p,.17,.12,.27,.23)*v;
// @10
    float shade=wave(10.*noise(p*5.+vec2(t*.34,0.))+t*.4);
    o*=1.-.22*shade*smoothstep(.64,.88,y);
    o+=amber*rect(p,.48,.536,.43,.113)*sat((c.r-c.b)*2.8)*run(x,.153,.096)*.68;
// @11
    float path=.34-.14*x+.1*sin(x*4.);
    float head=fract(t*.126)*1.6-.14;
    o+=vec3(.82,.92,1.)*band(y-path,.005)*band(x-head,.38)*(.5+.5*grain);
    o+=ice*edge(p)*run(x+.35*y,.126,.18)*.72*step(y,.5);
    o*=1.-.13*wave(5.*x-1.14*t)*step(y,.69);
// @13
    vec2 jewel=vec2(.46+.063*cos(t*1.5),.765+.113*sin(t*1.5));
    o+=vec3(1.,.92,.7)*edge(p)*bell((p-jewel)/.094)*1.24;
    o+=spark(p-vec2(.47,.766),.087)*pow(v,9.);
    o.r+=.105*red*wave(t*1.24-.85)*smoothstep(.21,.48,r);
// @14
    float dawn=run(x,.087,.19);
    o+=ice*dawn*(edge(p)*.62+.07)*smoothstep(.23,.4,r);
    o+=.26*ice*edge(p)*oval(p,.5,.28,.43,.24)*pow(wave(.55*t-2.),3.);
// @16
    vec2 j=(p-vec2(.507,-.02))/.14;
    float day=smoothstep(-.23,.23,j.x+.38*j.y-.84*sin(.63*t));
    o+=vec3(.31,.24,.17)*(day-.5)*smoothstep(.0,.29,bell(j));
    o+=c*k*(1.+.4*grain)*run(1.-y+.29*x,.172,.163)*step(.3,y);
// @17
    float sea=.13+.29*wave(.74*t);
    float field=smoothstep(.26,.5,r)*(1.-k);
    o+=field*(ice*band(y-.5+sea,.104)+vec3(.9)*band(y-.5-sea,.074))*.29;
// @18
    float nearFog=noise(vec2(x*4.-t*.24,y*8.)),farFog=noise(vec2(x*3.+t*.096,y*5.));
    o=mix(o,vec3(.72,.77,.74),.39*nearFog*wave(t*.73)*(1.-l)+.31*farFog*wave(t*.73-1.5)*l);
// @20
    float etch=run(r*1.68+.14*grain,.185,.32);
    o+=vec3(.74,.84,.95)*etch*(edge(p)+l*.38)*(.5+grain);
// @21
    o+=.22*spectral(.5*y+.12*sin(t*.7))*smoothstep(.18,.47,r)*(.35+.65*v);
    float glitter=oval(p,.45,.41,.125,.133)*sat(2.*k);
    o+=spark(vec2(fract(x*33.),fract(y*33.))-.5,.49)*glitter*pow(wave(34.*rnd(floor(p*33.))+t*3.),3.)*2.3;
// @22
    float tide=.454+.037*sin(t*1.23+x*3.)-.18*(x-.5);
    o+=ice*.22*band(y-tide,.014+.019*grain)*blue;
    vec2 fire=p-vec2(.5,.657);
    float angle=atan(fire.y*2.,fire.x)+length(fire)*30.;
    o+=amber*oval(p,.5,.657,.221,.095)*(.17+.72*l)*wave(2.*angle-t*2.);
    o+=amber*.23*oval(p,.5,.72,.19,.11)*wave(t*1.23-.72);
// @26
    o+=red*vec3(.44,.16,.09)*run(1.-y+.16*sin(9.*x),.18,.22)*(.32+edge(p)+grain*.33);
// @27
    float sun=band(x-.32*y-.10-.39*sin(t*.52),.18);
    o+=amber*sun*(.08+.29*edge(p))*smoothstep(.18,.3,r);
    o+=vec3(.12,.095,.08)*v*rect(p,.32,.15,.09,.16);
// @28
    float lawn=sat((c.g-c.r)*6.+.21)*smoothstep(.28,.62,y)*smoothstep(.16,.35,r);
    o+=lawn*vec3(.22,.32,.075)*run(y+.16*noise(p*6.+t*.2),.26,.14);
    o*=1.-.22*oval(p,.21,.19,.25,.22)*noise(p*21.+vec2(t*.44,0.));
// @29
    float axis=abs(fract(t*.16)-.5);
    o+=amber*step(x,.5)*band(x-axis,.039)*(.22+edge(p)*.61);
    o+=spark(p-vec2(.398,.24),.062)*band(axis-.398,.12);
// @30
    vec2 lamp=vec2(.559,.43)+vec2(.082,.07)*sin(.94*t);
    float orange=sat((c.r-c.b)*3.);
    o+=orange*(vec3(1.,.89,.57)*bell((p-lamp)/.055)*(.33+.61*v)+amber*.29*band(x+y-.96-.106*sin(t),.095));
// @31
    float makeup=rect(p,.5,.335,.426,.145)*smoothstep(.21,.5,k);
    o=mix(o,spectral(x*.55+.17*sin(t*.73)*sign(d.x)),.48*makeup);
// @32
    float angle=.88*t+.32*sin(.88*t);
    vec2 star=p-vec2(.892+.078*cos(angle),.502+.139*sin(angle));
    o=mix(o,vec3(.85,.054,.04),(bell(star/.015)+.24*bell(star/.042))*(.6+.34*cos(angle)));
// @33
    float track=.88-.53*x+.052*sin(x*7.);
    float path=band(y-track,.004)*step(.39,fract(38.*x))*run(x,.142,.26)*smoothstep(.7,.98,l);
    o-=.54*path+.22*band(y-track,.015)*run(x,.142,.24)*smoothstep(.72,.97,l);
// @34
    float frame=band(max(abs(d.x)*1.33,abs(d.y))-.252,.012);
    o+=vec3(.95,.74,.55)*frame*pow(wave(atan(d.y,d.x)-t),5.)*(.6+.4*grain);
// @35
    float gliss=pow(wave(18.*y+t*3.+5.*x),5.);
    o+=ice*edge(p)*rect(p,.642,.366,.325,.36)*gliss*(.34+treble+mid*.4);
// @36
    float ink=sat(3.*(c.g-c.r))*step(.412,x);
    o+=vec3(.43,1.,.25)*ink*run(y*.65+x*.36,.172,.23);
    o+=ink*vec3(.18,.34,.11)*wave(11.*y-t);
// @37
    float glow=oval(p,.145,.292+.07*sin(t),.25,.29);
    o+=amber*glow*(.18*noise(p*11.+t*.35)+motes(p,8.,.5));
    o+=vec3(.24,.085,.02)*pow(wave(t*.52),4.)*band(x,.24);
// @38
    float shade=band(x*.31-y-.12+.93*fract(t*.133),.12)+.7*band(x*.31-y+.08+.93*fract(t*.133),.047);
    o*=1.-.25*shade*step(.392,x);
// @39
    float dye=.006*v*grain;
    vec3 wet=art(p+vec2(dye,-dye));
    o=mix(o,wet,.73*max(red,sat(wet.r-wet.g))*step(.36,x));
// @40
    float swell=sin(x*38.+t*1.6+sin(47.*y-t))*.006+sin(y*56.-t)*.003;
    float cube=blue*rect(p,.5,.52,.236,.174);
    float top=step(y,.458-.19*abs(x-.42));
    o=mix(o,art(p+vec2(swell*(1.-top),swell*(.64+top))),cube);
    o+=cube*ice*max(0.,swell)*(.2+top)*21.;
// @41
    float crack=edge(p)*smoothstep(.44,.83,noise(p*8.+vec2(t*.131,.0)));
    o+=vec3(1.,.27,.029)*crack*pow(wave(17.*x+21.*y-1.55*t),4.)*.76;
// @42
    float scan=run(1.-y,.13,.041);
    o+=scan*(grain-.4)*.4;
    o.b+=blue*band(y-.15,.13)*v*(art(p+vec2(.009,0.)).b-o.b);
// @43
    float foliage=smoothstep(.56,.89,l)*rect(p,.5,.4,.49,.237);
    o+=foliage*(wave(t*1.48+17.*rnd(floor(p*15.)))-.5)*vec3(.16,.26,.46);
    o-=foliage*vec3(.01,.12,.27)*oval(p,.76,.31,.097,.097)*v;
// @44
    float dust=rnd(floor(p*(288.+2.*floor(t*4.))));
    o+=(dust-.5)*.126*rect(p,.5,.46,.5,.25)*wave(t*1.22+step(.5,x)*PI);
    o+=rose*.1*band(x-.5,.025)*pow(wave(2.44*t),4.);
// @45
    vec2 shift=vec2(.008*pow(v,2.),0.);
    o+=rect(p,.47,.47,.183,.096)*.64*(art(p-shift)-art(p+shift));
// @46
    float fire=oval(p,.678,.39,.15,.19)*red;
    o+=vec3(1.,.54,.16)*(fire*v*.67+motes(p,24.,2.)*oval(p,.705,.257,.16,.23));
    o-=vec3(.01,.098,.13)*v*band(r-.453,.043)*smoothstep(.78,1.,l);
// @47
    float sky=step(y,.43)*smoothstep(.18,.49,l);
    o=mix(c,art(p+vec2(.005*sin(t*.5+y*6.),.002*cos(t*.6))),sky);
    o+=.08*sky*noise(vec2(x*9.+t*.19,y*26.));
    o+=amber*oval(p,.52,.315+.012*sin(t),.018,.009)*v;
// @48
    float road=run(x+.13*y,.22,.084)+run(.99-y,.193,.102);
    o+=ice*road*edge(p)*step(.39,y)*(.81-.5*l);
    o.b+=.24*road*step(.6,y);
// @49
    float heat=run(1.-y+.14*noise(p*8.),.123,.25);
    o+=mix(vec3(.82,.09,.045),ice,smoothstep(.28,.79,l))*heat*(.081+.89*edge(p))*step(.23,y);
// @50
    float plume=red*(.51+.49*noise(12.*p+.26*t));
    o=mix(o,art(p-d*(.022+.029*v)),plume);
    o+=amber*.31*plume*run(r*1.7,.24,.16);
// @51
    vec2 wing=p-vec2(.5,.46);
    float veins=edge(p)*step(y,.52)*band(length(wing)-fract(t*.24+bass*.05)*.63,.097);
    o+=vec3(.96,.67,.42)*veins*(.6+mid)*(.5+grain);
// @52
    float water=smoothstep(.55,.84,y);
    float ripple=sin(78.*y+t*2.+sin(x*14.))*.009;
    o=mix(o,art(p+water*vec2(ripple,-.036*v*(y-.55))),water);
    o+=water*.16*band(fract(y*5.+t*.24)-.5,.053);
// @53
    float wing=band(abs(d.x)-.276,.219)*band(y-.44,.38);
    o+=amber*wing*edge(p)*run(abs(d.x)*2.,.117,.36);
    o+=vec3(.12,.07,.014)*wing*v;
// @54
    float beat=max(bass,.33*pow(wave(t*5.3),7.));
    o.r-=red*beat*(.16+.2*wave(floor(10.*y)+t*3.));
    o+=vec3(.9)*edge(p)*oval(p,.57,.38,.11,.09)*beat;
// @55
    float channel=mix(bass,treble,sat(abs(d.x)*2.));
    float gain=.08*sin(t*3.-17.*abs(d.x))+.52*channel+.12*mid;
    float warp=smoothstep(.05,.14,abs(d.x))*(1.-smoothstep(.38,.51,abs(d.x)));
    o=art(vec2(x,.5+d.y/(1.+gain*warp)));
// @56
    float room=floor(6.*x)+floor(4.*y)*6.;
    float light=pow(wave(room*1.71+t*1.52),3.);
    o*=1.+smoothstep(.12,.39,k)*(light*.72-.27);
    o+=amber*light*.19*k;
// @57
    float ring=pow(wave(17.*r+atan(d.y,d.x)-t*2.),6.);
    float split=pow(wave(17.*r-atan(d.y,d.x)-t*2.),8.);
    o+=vec3(1.,.88,.58)*(ring+.69*split)*edge(p)*k;
// @58
    float crayon=wave(12.*x-9.*y+t);
    vec2 shift=.007*vec2(sin(t),cos(.72*t))*grain;
    o+=.85*(art(p+shift)-c)*crayon*smoothstep(.25,.72,k);
    o+=spectral(.09*t)*edge(p)*crayon*.27;
// @59
    float beam=band(x-.28*y-.34-.33*sin(t*.42),.20);
    o+=amber*beam*(.1+.41*edge(p))*smoothstep(.23,.41,r);
    o+=vec3(.12,.07,.03)*band(y-.87,.148)*wave(t*.42-1.3);
// @60
    float road=smoothstep(.39,.91,y);
    float lights=band(abs(d.x)-.06-.35*road,.018+.082*road);
    o+=ice*road*lights*run(y,.36,.24)*.43;
// @61
    float stripe=smoothstep(.58,.82,l)*smoothstep(.59,.81,y);
    o*=1.-stripe*.37*band(y+.063*x-.27*sin(.97*t)-.82,.15);
// @62
    float curl=atan(d.y,d.x)+6.*r;
    o+=vec3(.57,.72,.8)*edge(p)*pow(wave(curl+t),7.)*(1.-l)*(.5+.5*grain);
// @63
    vec2 disk=p-vec2(.50,.64);
    float shine=pow(wave(atan(disk.y*3.,disk.x)-t*1.2),7.);
    o+=shine*band(disk.y,.153)*edge(p)*.67;
    o*=1.-.145*band(x-.5,.32)*wave(26.*y-t);
// @64
    vec2 printGrid=p*156.;
    float dotSize=.11+.31*wave(x*4.-t*.81);
    float dots=band(length(fract(printGrid)-.5),dotSize);
    o+=(dots-.2)*.32*l*(1.-l)*4.;
// @65
    float ridge=rect(p,.5,.49,.32,.39);
    float crest=band(y-.93+fract(.238*t)*.99,.129)*band(d.x,.258);
    float height=.018+.044*bass+.018*mid;
    o=art(p+vec2(0.,crest*height*ridge*(.58+.42*sin(52.*x+3.*t))));
// @66
    float fog=noise(vec2(x*5.+t*.18,y*3.))+noise(vec2(x*16.-t*.29,y*6.))*.44;
    float trees=smoothstep(.24,.68,l);
    o=mix(o,vec3(.91,.93,.92),trees*sat(fog-.4)*.48);
    o+=vec3(.117)*trees*band(x-.14*y-.42,.095)*v;
// @67
    float flame=sat((c.b-c.r)*4.)*rect(p,.34,.582,.254,.32);
    float flicker=noise(p*17.+vec2(0.,t*2.9));
    o=mix(o,art(p+vec2(.014*(flicker-.5),0.)),flame);
    o+=ice*flame*(.07+.31*wave(52.*y-t*5.));
// @68
    float instant=rect(p,.50,.42,.446,.368);
    float develop=wave(.79*t-.87*y);
    o=mix(c,mix(vec3(.93,.79,.63),c,.66),instant*develop);
    o+=.15*instant*edge(p)*band(y-.62,.19)*wave(.79*t-1.5);
// @70
    float satin=smoothstep(.48,.88,l)*smoothstep(.46,.77,y);
    o+=vec3(.23,.19,.17)*satin*wave(23.*l+6.*x-1.92*t);
    o-=.13*satin*run(x+.17*y,.131,.25);
// @71
    float sea=blue*step(.44,y);
    o+=ice*.42*sea*pow(wave(185.*y+12.*noise(p*18.)-t*2.),3.);
    vec2 offset=vec2(.006*pow(wave(.7*t),6.),0.);
    o.r+=step(y,.38)*k*(art(p+offset).r-c.r);
// @72
    o+=vec3(1.,.95,.82)*edge(p)*band(y-.689,.164)*run(1.-x,.164,.17)*.84;
    o+=ice*.086*blue*wave(.71*t+.9*x);
// @73
    float guard=smoothstep(.29,.51,r);
    float trail=band(y-.53+.14*x,.045)*run(x,.21,.26)+band(y-.67-.08*x,.028)*run(1.-x,.27,.25);
    o+=vec3(.76,.065,.02)*guard*trail;
// @74
    float halo=band(length((p-vec2(.52,.56))*vec2(1.,.86))-.35,.027);
    o+=amber*halo*pow(wave(atan(d.y,d.x)+t*.65),7.)*pow(1.-l,3.);
    o+=amber*.21*edge(p)*v*smoothstep(.26,.44,r);
// @75
    float fabric=band(l-.105,.145)*oval(p,.52,.72,.53,.35);
    o+=vec3(.19,.18,.23)*fabric*run(.75*x+.25*y,.152,.32);
    o+=.27*edge(p)*smoothstep(.53,.81,l)*band(y-.69,.28)*run(x,.152,.11);
// @76
    float jewel=oval(p,.18,.53,.12,.107)*wave(t*2.)+oval(p,.82,.54,.12,.11)*wave(t*2.-2.)+oval(p,.49,.16,.15,.13)*wave(t*2.-4.);
    o+=amber*edge(p)*jewel;
    o+=amber*band(y-.825,.075)*k*run(x,.219,.16);
// @77
    vec2 tile=floor(p*99.);
    float facets=pow(wave(13.*rnd(tile)+t*3.4),5.);
    o+=vec3(.74,.9,1.)*facets*sat(4.*l)*smoothstep(.44,.63,y)*band(x-.5-.32*sin(.92*t),.21);
// @78
    float strip=band(y-.734,.18);
    o+=edge(p)*strip*(ice*run(1.-x,.143,.135)+amber*run(x,.286,.075));
    o+=.27*amber*run(x+.21*y,.286,.064)*smoothstep(.314,.51,r);
// @79
    float track=length(vec2(d.x,d.y+.047*sin(d.x*11.)));
    float pass=band(track-.36*fract(t*.225),.063);
    o+=rose*pass*(.31+.92*edge(p))*smoothstep(.03,.22,k);
    o+=spark(vec2(.5,.5)-p,.083)*pow(v,8.);
// @80
    float paper=smoothstep(.245,.48,r)*run(x+.18*y,.094,.32);
    o+=paper*((grain-.5)*.18+.31*edge(p))*(1.-l);
// @81
    float glaze=sat(5.*(c.g-max(c.r,c.b)))*step(y,.555);
    o+=vec3(.43,1.,.76)*glaze*band(x+.23*y+.12*l-.52-.22*sin(.97*t),.073);
// @82
    float knock=max(bass,.26*pow(wave(4.7*t),6.))*step(y,.271);
    o.r-=knock*red*.31;
    o-=knock*edge(p)*vec3(.21,.085,.09);
// @83
    float ray=wave(24.*atan(d.y,d.x)+4.*r);
    o+=spectral(r+.14*t)*k*ray*run(r*1.8,.24,.238)*smoothstep(.27,.42,r);
// @84
    float beat=max(.29*pow(wave(t*5.4),4.),bass);
    float pleat=wave(11.*x-19.*y+l*13.+beat*4.);
    o+=vec3(.31,.13,.096)*beat*red*pleat;
    o-=.12*beat*red*(1.-pleat);
// @85
    float dots=sin(489.*x)*sin(494.*y);
    o+=dots*.047*red*v;
    o-=.29*rect(p,.5,.812,.44,.16)*edge(p)*pow(wave(.98*t),4.);
// @86
    float chrome=wave(x*12.+y*5.+l*7.-1.46*t);
    o+=spectral(.8*l+.23*t+y)*pow(chrome,3.)*sat(l*3.)*.62;
// @87
    float thread=wave(260.*(x+y)+l*3.);
    float stitch=run(.7*x+.3*y,.154,.147);
    o+=amber*stitch*red*(.19+.61*thread);
    o+=.057*stitch*thread*(1.-red);
// @88
    vec2 offset=.006*vec2(cos(.93*t),sin(.93*t));
    float bevel=lum(art(p+offset)-art(p-offset));
    o+=amber*max(bevel,0.)*.96-vec3(.44)*max(-bevel,0.);
// @90
    vec2 ball=p-vec2(.50,.487);
    float field=smoothstep(.079,.124,length(ball))*(1.-smoothstep(.23,.56,length(ball)));
    float ripple=.007*sin(42.*length(ball)-t*2.2+sin(ball.y*27.));
    float curl=.043*wave(t*1.13)*field;
    vec2 flow=vec2(-ball.y,ball.x)*curl+vec2(0.,ripple*field);
    o=art(p+flow);
    o+=ice*.23*bell((ball-vec2(.038*sin(t-.7),-.037))/.044)*l;
// @91
    float sand=smoothstep(.49,.88,y)*(1.-red);
    vec2 ridge=vec2(x+.004*sin(y*45.-t),y+.004*wave(22.*x+t));
    o=mix(o,art(ridge),sand);
    o+=amber*.25*motes(p,53.,-1.26)*sand;
    o+=.058*sand*wave(127.*y+6.*noise(p*12.)-1.52*t);
// @92
    float shell=band(l-.21,.28)*oval(p,.51,.48,.445,.43);
    float sheen=band(x+.29*y+.17*l-.636-.38*sin(t*.82+step(.5,x)*.38),.147);
    o+=mix(vec3(.035,.42,.29),vec3(.055,.23,.58),v)*shell*sheen;
// @93
    vec2 shift=vec2(cos(t*.8),sin(t*.8))*.004;
    float engrave=lum(art(p-shift)-art(p+shift));
    o+=vec3(.39)*engrave*pow(wave(atan(d.y,d.x)-.84*t),2.);
// @94
    float fold=abs(d.x)+abs(d.y);
    o-=vec3(.21,.188,.147)*l*band(fold-abs(sin(.781*t))*.83,.195);
    o+=vec3(.178)*l*oval(p,.5,.5,.12,.12)*pow(v,5.);
// @95
    vec2 globe=p-vec2(.51,.49);
    float spin=wave(t*.66);
    float ball=sat(l*4.)*bell(globe/.354);
    o*=1.-.57*ball*smoothstep(-.125,.07,globe.x+.32*globe.y+.38*spin-.18);
    o+=amber*.38*ball*band(globe.x+.32*globe.y+.38*spin-.18,.049);
// @96
    float row=floor(22.*y);
    float level=mix(treble,bass,smoothstep(.33,.71,y));
    float chord=pow(wave(floor(x*23.)+row*.31-t*2.),4.);
    o+=sat(5.*k)*c*(chord*.51+level*.94)*rect(p,.524,.51,.115,.352);
// @97
    float varnish=run(x+.3*y,.115,.26);
    float paint=1.-smoothstep(.65,.94,l)*(1.-k);
    o+=vec3(1.,.89,.72)*paint*varnish*(.11+edge(p)*.32)*(.62+.59*grain);
// @98
    float nap=sin(y*11.+noise(p*8.)*.58-t*.93+sin(x*6.));
    float velvet=wave(430.*x+grain*7.);
    o.r+=.154*nap*sat(c.r*4.)*(.53+.58*velvet);
    o.gb+=vec2(.044,.036)*band(nap-.4,.46)*grain;
// @99
    float clouds=noise(p*6.5+vec2(.15*t,-.19*t));
    float protect=smoothstep(.061,.122,abs(y-.5));
    vec2 drift=vec2(.011*sin(y*17.+t*.58),.026*(clouds-.5));
    o=mix(c,art(p+drift)*(.87+.29*clouds),protect);
// @100
    float arc=band(length(p-vec2(.26,.39))-.572,.046);
    o+=spectral(32.*r+.12*t)*arc*pow(wave(atan(d.y,d.x)-.95*t),3.)*smoothstep(.31,.52,r)*(1.-l)*.59;
