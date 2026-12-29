"""Optional WebGL comparison. Pass a reference Video.java; camera sampling is replaced by UV output."""
from pathlib import Path
import sys,re,shutil
from playwright.sync_api import sync_playwright
def sources(path):
    v,f=re.findall(r'(?:VERTEX|FRAGMENT) = """(.*?)"""',Path(path).read_text(),re.S)
    f=f.replace('#extension GL_OES_EGL_image_external : require','').replace('uniform samplerExternalOES camera;','')
    return [v,f.replace('texture2D(camera, source.xy).rgb','vec3(source.xy,1.)')]
with sync_playwright() as p:
    b=p.chromium.launch(executable_path=shutil.which('chromium'),args=['--enable-unsafe-swiftshader','--use-angle=swiftshader'])
    page=b.new_page()
    result=page.evaluate("""sources=>{
      const c=document.createElement('canvas');c.width=320;c.height=180
      const g=c.getContext('webgl',{antialias:false})
      if(!g)throw Error('WebGL unavailable')
      g.disable(g.DITHER)
      const buf=g.createBuffer();g.bindBuffer(g.ARRAY_BUFFER,buf)
      g.bufferData(g.ARRAY_BUFFER,new Float32Array([-1,-1,1,-1,-1,1,1,1]),g.STATIC_DRAW)
      const programs=sources.map(pair=>{
        let q=g.createProgram()
        pair.forEach((src,i)=>{
          const s=g.createShader(i?g.FRAGMENT_SHADER:g.VERTEX_SHADER)
          g.shaderSource(s,src);g.compileShader(s)
          if(!g.getShaderParameter(s,g.COMPILE_STATUS))throw Error(g.getShaderInfoLog(s))
          g.attachShader(q,s)
        })
        g.linkProgram(q);if(!g.getProgramParameter(q,g.LINK_STATUS))throw Error(g.getProgramInfoLog(q))
        return q
      })
      function draw(q,i){
        g.useProgram(q)
        let a=g.getAttribLocation(q,'point');g.enableVertexAttribArray(a)
        g.vertexAttribPointer(a,2,g.FLOAT,false,0,0)
        const u=k=>g.getUniformLocation(q,k)
        g.uniformMatrix4fv(u('textureTransform'),false,[1,0,0,0,0,1,0,0,0,0,1,0,0,0,0,1])
        const plain=i%5===0
        g.uniform1i(u('fish'),plain?0:1);g.uniform1i(u('tile'),plain?-1:1+i%3)
        g.uniform1i(u('fillMap'),(i>>1)%2);g.uniform1f(u('mirror'),plain?-1:1)
        g.uniform2f(u('frameSize'),1280,720)
        g.uniform1f(u('panelAspect'),[1.78,2.3,1.1,.87][i%4]);g.uniform1f(u('aperture'),1.2)
        g.uniform3f(u('framing'),(i%5-2)*.03,-.05,.75+i%4*.1)
        g.uniform3f(u('angles'),i%2?.26:-.26,-.21,(i%3-1)*.1)
        g.uniform4f(u('crop'),.03*i%0.2,.04,.98,.94)
        g.drawArrays(g.TRIANGLE_STRIP,0,4)
        let d=new Uint8Array(c.width*c.height*4)
        g.readPixels(0,0,c.width,c.height,g.RGBA,g.UNSIGNED_BYTE,d)
        if(g.getError()||!d.includes(255))throw Error('draw error')
        return d
      }
      let max=0,total=0,changed=0
      for(let i=0;i<60;i++){
        let [a,b]=programs.map(q=>draw(q,i))
        for(let j=0;j<a.length;j+=4){
          let diff=Math.max(Math.abs(a[j]-b[j]),Math.abs(a[j+1]-b[j+1]),Math.abs(a[j+2]-b[j+2]))
          max=Math.max(max,diff);if(diff)changed++;total++
        }
      }
      return {total,changed,max}
    }""",[sources(sys.argv[1]),sources('src/Video.java')])
    print(result)
    assert result['max']<=1
    b.close()
