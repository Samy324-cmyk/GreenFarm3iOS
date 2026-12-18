"""Compile only the optional Manic adapter, without shipping emulator classes."""
from pathlib import Path
from tempfile import TemporaryDirectory
import subprocess

from .timing.classfile import convert_helper


GRAPHICS = '''package javax.microedition.lcdui;
public class Graphics {
    public native void drawImage2(Object canvas,int x,int y,int sx,int sy,int w,int h,boolean a,boolean b);
}'''

GLES2 = '''package pl.zb3.freej2me.bridge.gles2;
import javax.microedition.lcdui.Graphics;
public class GLES2 {
    public static native void ensure();
    public static native void setSurface(int w,int h);
    public static native void bind();
    public static native void release();
    public static native Object createProgram(String vertex,String fragment);
    public static native int getAttribLocation(Object program,String name);
    public static native Object getUniformLocation(Object program,String name);
    public static native Object createBuffer();
    public static native Object createTexture();
    public static native void bindBuffer(int target,Object buffer);
    public static native void bufferData(int target,int size,int usage);
    public static native void bufferSubData(int target,int offset,int size,float[] data);
    public static native void activeTexture(int unit);
    public static native void bindTexture(int target,Object texture);
    public static native void texParameteri(int target,int name,int value);
    public static native void viewport(int x,int y,int w,int h);
    public static native void disable(int cap);
    public static native void enable(int cap);
    public static native void blendFunc(int src,int dst);
    public static native void useProgram(Object program);
    public static native void enableVertexAttribArray(int index);
    public static native void vertexAttribPointer(int index,int size,int type,boolean normalized,int stride,int offset);
    public static native void pixelStorei(int key,int value);
    public static native void texImageFromGraphics(Graphics src,int x,int y,int w,int h);
    public static native void uniform4f(Object location,float x,float y,float w,float h);
    public static native void drawArrays(int mode,int first,int count);
    public static native Object getCanvasRef();
}'''


def compile_gles():
    src = Path(__file__).resolve().parents[1] / 'src/catalog'
    with TemporaryDirectory() as scratch:
        path = Path(scratch)
        (path / 'Image.java').write_text('package javax.microedition.lcdui; public class Image{}',encoding='ascii')
        (path / 'DirectUtils.java').write_text('package com.nokia.mid.ui; public class DirectUtils {public static native javax.microedition.lcdui.Image createImage(int w,int h,int argb);}',encoding='ascii')
        (path / 'Graphics.java').write_text(GRAPHICS, encoding='ascii')
        (path / 'GLES2.java').write_text(GLES2, encoding='ascii')
        subprocess.run(['javac', '--release', '8', '-Xlint:-options', '-g:none',
                        '-classpath', str(path), '-d', str(path),
                        str(path / 'Graphics.java'), str(path / 'GLES2.java'),str(path/'Image.java'),str(path/'DirectUtils.java'),
                        str(src / 'GF3Surface.java'), str(src / 'GF3Gles.java')], check=True)
        return convert_helper((path / 'GF3Gles.class').read_bytes())
