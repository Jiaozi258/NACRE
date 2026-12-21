attribute vec3 pos;
varying mediump vec2 uv;
void main(){uv=pos.xy; gl_Position=vec4((uv*2.-1.)*vec2(1.,-1.),0.,1.);}
