import javax.microedition.lcdui.Graphics;
import pl.zb3.freej2me.bridge.gles2.GLES2;

/** Optional Manic renderer for an opaque farm canvas in raw screen coordinates. */
public final class GF3Gles implements GF3Surface {
    private static final int ARRAY_BUFFER=0x8892, TEXTURE_2D=0x0de1, TEXTURE0=0x84c0;
    private static final int LINEAR=0x2601, CLAMP_TO_EDGE=0x812f;
    private static final int UNPACK_PREMULTIPLY_ALPHA_WEBGL=0x9241;
    private Object program, crop, buffer, texture, panel;
    private int position, outWidth, outHeight, texWidth, texHeight;

    public boolean init(int width,int height){
        if(width<=0 || height<=0)return false;
        try{
            GLES2.ensure();
            GLES2.setSurface(width,height);
            GLES2.bind();
            try{
                if(program==null && !setup())return false;
                outWidth=width;
                outHeight=height;
                return true;
            }finally{GLES2.release();}
        }catch(Throwable unavailable){
            outWidth=0;
            return false;
        }
    }

    private boolean setup(){
        // The source is a canvas with its origin at the top left. Keep the UVs
        // fractional even while moving by less than a pixel per gesture event.
        String vertex="attribute vec2 p;uniform vec4 crop;varying highp vec2 uv;"+
            "void main(){gl_Position=vec4(p,0.,1.);uv=crop.xy+(p*vec2(.5,-.5)+.5)*crop.zw;}";
        String fragment="precision highp float;uniform sampler2D farm;varying highp vec2 uv;"+
            "void main(){gl_FragColor=texture2D(farm,uv);}";
        Object shader=GLES2.createProgram(vertex,fragment);
        if(shader==null)return false;
        position=GLES2.getAttribLocation(shader,"p");
        crop=GLES2.getUniformLocation(shader,"crop");
        buffer=GLES2.createBuffer();
        texture=GLES2.createTexture();
        if(position<0 || crop==null || buffer==null || texture==null)return false;
        GLES2.bindBuffer(ARRAY_BUFFER,buffer);
        GLES2.bufferData(ARRAY_BUFFER,32,0x88e4); // STATIC_DRAW
        GLES2.bufferSubData(ARRAY_BUFFER,0,32,new float[]{-1,-1,1,-1,-1,1,1,1});
        GLES2.activeTexture(TEXTURE0);
        GLES2.bindTexture(TEXTURE_2D,texture);
        GLES2.texParameteri(TEXTURE_2D,0x2801,LINEAR); // MIN_FILTER
        GLES2.texParameteri(TEXTURE_2D,0x2800,LINEAR); // MAG_FILTER
        GLES2.texParameteri(TEXTURE_2D,0x2802,CLAMP_TO_EDGE); // WRAP_S
        GLES2.texParameteri(TEXTURE_2D,0x2803,CLAMP_TO_EDGE); // WRAP_T
        program=shader;
        return true;
    }

    public boolean draw(Graphics screen,Graphics source,int width,int height,float x,float y,float w,float h){
        return render(screen,source,width,height,x,y,w,h,false,0,0,outWidth,outHeight);
    }

    public boolean fit(Graphics screen,Graphics source,int dx,int dy,int width,int height){
        // Keep the MIDP sampling rule floor(pixel * src / dst), including
        // the two-fifths pattern for the legacy 240x320 Manic LCD.
        float x=.125f-.5f*outWidth/width,y=.125f-.5f*outHeight/height;
        return render(screen,source,outWidth,outHeight,x,y,outWidth,outHeight,true,dx,dy,width,height);
    }

    private boolean render(Graphics screen,Graphics source,int width,int height,
                           float x,float y,float w,float h,boolean fit,int dx,int dy,int vw,int vh){
        if(outWidth<=0 || screen==null || w<=0 || h<=0)return false;
        if(source==null ? texWidth==0 : width<=0 || height<=0)return false;
        try{
            GLES2.setSurface(outWidth,outHeight);
            GLES2.bind();
            try{
                GLES2.viewport(0,outHeight-vh,vw,vh);
                GLES2.disable(0x0c11); // SCISSOR_TEST
                GLES2.disable(0x0b71); // DEPTH_TEST
                GLES2.disable(0x0be2); // BLEND
                GLES2.useProgram(program);
                GLES2.bindBuffer(ARRAY_BUFFER,buffer);
                GLES2.enableVertexAttribArray(position);
                GLES2.vertexAttribPointer(position,2,0x1406,false,0,0); // FLOAT
                GLES2.activeTexture(TEXTURE0);
                if(fit && panel==null){
                    panel=GLES2.createTexture();
                    if(panel==null)return false;
                    GLES2.bindTexture(TEXTURE_2D,panel);
                    GLES2.texParameteri(TEXTURE_2D,0x2801,0x2600); // NEAREST
                    GLES2.texParameteri(TEXTURE_2D,0x2800,0x2600);
                    GLES2.texParameteri(TEXTURE_2D,0x2802,CLAMP_TO_EDGE);
                    GLES2.texParameteri(TEXTURE_2D,0x2803,CLAMP_TO_EDGE);
                }else GLES2.bindTexture(TEXTURE_2D,fit?panel:texture);
                // Pinch frames can reuse the previous upload. Only the crop
                // uniform changes until the game supplies a fresh farm image.
                if(source!=null){
                    // A canvas already uses premultiplied RGB. Keep it that way
                    // to avoid a full texture conversion in WebKit on upload.
                    GLES2.pixelStorei(UNPACK_PREMULTIPLY_ALPHA_WEBGL,1);
                    try{GLES2.texImageFromGraphics(source,0,0,width,height);}
                    finally{GLES2.pixelStorei(UNPACK_PREMULTIPLY_ALPHA_WEBGL,0);}
                    if(!fit){texWidth=width;texHeight=height;}
                }
                if(fit)GLES2.uniform4f(crop,x/width,y/height,1,1);
                else GLES2.uniform4f(crop,x/texWidth,y/texHeight,w/texWidth,h/texHeight);
                GLES2.drawArrays(5,0,4); // TRIANGLE_STRIP
                screen.drawImage2(GLES2.getCanvasRef(),0,0,dx,dy,vw,vh,false,true);
                return true;
            }finally{GLES2.release();}
        }catch(Throwable unavailable){
            if(!fit)texWidth=0;
            return false;
        }
    }
}
