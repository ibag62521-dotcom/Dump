package app.isol.dump;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;

/** The outer shell catches light. The selected region shares that shell and
 * has only a moving tint. Text and icons always sit above the material. */
final class GlassSurface extends Drawable {
    private enum Kind { CONTROL, SELECTION, SHEET, CARD, TINT }
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.DITHER_FLAG);
    private final RectF rect=new RectF();
    private final Matrix light=new Matrix();
    private final Kind kind;
    private final boolean night;
    private final float corner,edge;
    private final int top,middle,bottom;
    private int opacity=255;
    private Shader body,rim,reflection;
    private float shift,arc;
    private boolean pressed;

    GlassSurface(MainActivity a,float radius,boolean selected){
        this(a,radius,selected,a.colors);
    }
    GlassSurface(MainActivity a,float radius,boolean selected,Palette palette){
        this(a,radius,a.dark,selected?Kind.SELECTION:Kind.CONTROL,
            selected?(a.dark?0x30ffffff:0x15161220):(a.dark?0x66282730:0x68ffffff),
            selected?Palette.alpha(Palette.blend(a.dark?Color.WHITE:0xff17151d,palette.accent(a.dark),.10f),a.dark?33:29):(a.dark?0x361c1a22:0x28ffffff),
            selected?(a.dark?0x26ffffff:0x2319131f):(a.dark?0x531d1b22:0x42ffffff));
    }
    private GlassSurface(Context host,float radius,boolean dark,Kind role,int start,int mid,int end){
        float density=host.getResources().getDisplayMetrics().density;
        corner=radius*density;
        edge=Math.max(1,density*(role==Kind.CARD?.58f:role==Kind.TINT?.72f:1.03f));
        kind=role;night=dark;top=start;middle=mid;bottom=end;
    }
    static GlassSurface sheet(MainActivity a,float radius){
        return new GlassSurface(a,radius,a.dark,Kind.SHEET,
            a.colors.tint(a.dark?0xe739343d:0xecfffdfd),
            a.colors.tint(a.dark?0xd427242b:0xcefffafb),
            a.colors.tint(a.dark?0xda211f25:0xdbfffdfd));
    }
    static GlassSurface card(MainActivity a,float radius){
        return new GlassSurface(a,radius,a.dark,Kind.CARD,
            a.dark?a.colors.tint(0x734f444b):0xcaffffff,
            a.dark?a.colors.tint(0x61483e46):0x96ffffff,
            a.dark?a.colors.tint(0x66443840):0xafffffff);
    }
    static GlassSurface tinted(Context host,float radius,boolean dark,int color){
        int alpha=Color.alpha(color);
        int start=Palette.alpha(Palette.blend(color,Color.WHITE,alpha==255?.085f:.055f),alpha);
        int end=Palette.alpha(Palette.blend(color,Color.BLACK,.026f),alpha);
        return new GlassSurface(host,radius,dark,Kind.TINT,start,color,end);
    }
    @Override protected void onBoundsChange(Rect b){
        if(b.isEmpty())return;
        arc=Math.min(corner,Math.min(b.width(),b.height())*.5f);
        body=new LinearGradient(0,b.top,0,b.bottom,new int[]{top,middle,bottom},null,Shader.TileMode.CLAMP);
        if(kind!=Kind.SELECTION){
            // A broad bright arc faces the light, with a shorter return on
            // the opposite corner. Leave the sides of long bars quieter.
            int bright=night?0x89ffffff:0xfcffffff;
            int shade=night?0x14ffffff:0x31191122;
            int soft=night?0x42ffffff:0xb4ffffff;
            rim=new LinearGradient(b.left,b.top,b.right,b.bottom,
                new int[]{bright,soft,shade,soft,bright},
                new float[]{0,.24f,.63f,.90f,1},Shader.TileMode.CLAMP);
        }
        if(kind!=Kind.CARD){
            int shine=night?0x39ffffff:0x88ffffff;
            if(kind==Kind.TINT)shine=0x30ffffff;
            if(kind==Kind.SELECTION)shine=night?0x19ffffff:0x28ffffff;
            float band=Math.min(.32f,Math.max(.012f,arc*.46f/b.height()));
            reflection=new LinearGradient(0,b.top,0,b.bottom,
                new int[]{shine,0x00ffffff,0x00ffffff,Palette.alpha(shine,Color.alpha(shine)/2)},
                new float[]{0,band,1-band*.62f,1},Shader.TileMode.CLAMP);
        }
        positionLight();
    }
    @Override public boolean isStateful(){return true;}
    @Override protected boolean onStateChange(int[] states){
        boolean down=false;
        for(int state:states)if(state==android.R.attr.state_pressed){down=true;break;}
        if(down==pressed)return false;
        pressed=down;invalidateSelf();return true;
    }
    void tilt(float value){
        value=Math.max(-1,Math.min(1,value));
        if(shift==value)return;
        shift=value;
        if(body!=null)positionLight();
        invalidateSelf();
    }
    private void positionLight(){
        light.setTranslate(0,arc*.30f*shift);
        body.setLocalMatrix(light);
        if(rim!=null){
            light.setTranslate(getBounds().width()*.15f*shift,0);
            rim.setLocalMatrix(light);
        }
        if(reflection!=null){
            Rect b=getBounds();
            light.setSkew(0,arc*.42f*shift/b.width(),b.exactCenterX(),b.exactCenterY());
            reflection.setLocalMatrix(light);
        }
    }
    @Override public void draw(Canvas c){
        if(getBounds().isEmpty()||opacity==0)return;
        rect.set(getBounds());
        paint.setAlpha(opacity);paint.setStyle(Paint.Style.FILL);paint.setShader(body);
        c.drawRoundRect(rect,arc,arc,paint);
        if(reflection!=null){
            paint.setShader(reflection);
            c.drawRoundRect(rect,arc,arc,paint);
        }
        if(pressed||kind==Kind.SELECTION&&shift!=0){
            paint.setShader(null);
            paint.setColor(Palette.alpha(Color.WHITE,Math.round(opacity*(pressed?.14f:.12f*Math.abs(shift)))));
            c.drawRoundRect(rect,arc,arc,paint);
        }
        if(rim==null)return;
        rect.inset(edge*.5f,edge*.5f);
        float r=Math.max(0,arc-edge*.5f);
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(edge);paint.setShader(rim);
        paint.setAlpha(Math.round(opacity*(kind==Kind.CARD?.39f:kind==Kind.TINT?.48f:1f)));
        c.drawRoundRect(rect,r,r,paint);
    }
    @Override public void getOutline(Outline outline){
        outline.setRoundRect(getBounds(),arc);outline.setAlpha(kind==Kind.SELECTION?0:.55f);
    }
    @Override public void setAlpha(int alpha){if(opacity!=alpha){opacity=alpha;invalidateSelf();}}
    @Override public int getAlpha(){return opacity;}
    @Override public void setColorFilter(ColorFilter filter){paint.setColorFilter(filter);invalidateSelf();}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
