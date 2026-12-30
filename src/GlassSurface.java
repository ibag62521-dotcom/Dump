package app.isol.dump;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.animation.LinearInterpolator;

/** A single classic optical skin for controls, cards and sheets.
 * Material opacity follows the surface role; ink always stays above the glass. */
final class GlassSurface extends Drawable {
    private enum Kind { CONTROL, SELECTION, DATE, PREVIEW, SHEET, CARD, TINT, HERO }
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.DITHER_FLAG);
    private final RectF rect=new RectF();
    private final Matrix light=new Matrix();
    private final Kind kind;
    private final boolean night;
    private final float corner,edge;
    private final int top,middle,bottom;
    private int opacity=255,classicTint;
    private Shader body,rim,reflection,glint;
    private float shift,arc,pressure,focus;
    private boolean pressed;
    private ValueAnimator anim;
    private Runnable onLift;

    GlassSurface(MainActivity a,float radius,boolean selected){
        this(a,radius,selected,a.colors);
    }
    GlassSurface(MainActivity a,float radius,boolean selected,Palette palette){
        this(a,radius,a.dark,selected?Kind.SELECTION:Kind.CONTROL,
            classicColor(a.dark,selected,palette,0),
            classicColor(a.dark,selected,palette,1),
            classicColor(a.dark,selected,palette,2));
        classicTint=a.dark?palette.dark:palette.bright;
    }
    private static int classicColor(boolean night,boolean selected,Palette palette,int stop){
        int base=night?0xff201f26:Color.WHITE,tint=night?palette.dark:palette.bright;
        int mix=Palette.blend(base,tint,selected?(night?.19f:.22f):.035f);
        return Palette.alpha(mix,GlassOptics.classicAlpha(night,selected,stop));
    }
    private GlassSurface(Context host,float radius,boolean dark,Kind role,int start,int mid,int end){
        float density=host.getResources().getDisplayMetrics().density;
        corner=radius*density;
        edge=Math.max(1,density*(role==Kind.SELECTION||role==Kind.DATE?.88f:.66f));
        kind=role;night=dark;top=start;middle=mid;bottom=end;
    }
    static GlassSurface preview(MainActivity a){
        return new GlassSurface(a,30,a.dark,Kind.PREVIEW,0,0,0);
    }
    static GlassSurface date(MainActivity a){
        int tint=a.ACCENT;
        GlassSurface glass=new GlassSurface(a,24,a.dark,Kind.DATE,
            Palette.alpha(tint,a.dark?60:36),Palette.alpha(tint,a.dark?43:24),
            Palette.alpha(tint,a.dark?52:31));
        glass.classicTint=tint;return glass;
    }
    static GlassSurface sheet(MainActivity a,float radius){
        GlassSurface glass=new GlassSurface(a,radius,a.dark,Kind.SHEET,
            a.colors.tint(a.dark?0xe739343d:0xecfffdfd),
            a.colors.tint(a.dark?0xcf27242b:0xc9fffafa),
            a.colors.tint(a.dark?0xda211f25:0xdbfffdfd));
        glass.classicTint=a.dark?a.colors.dark:a.colors.bright;return glass;
    }
    static GlassSurface card(MainActivity a,float radius){
        GlassSurface glass=new GlassSurface(a,radius,a.dark,Kind.CARD,
            classicColor(a.dark,false,a.colors,0),
            classicColor(a.dark,false,a.colors,1),
            classicColor(a.dark,false,a.colors,2));
        glass.classicTint=a.dark?a.colors.dark:a.colors.bright;return glass;
    }
    static GlassSurface hero(MainActivity a,float radius){
        int neutral=a.dark?0xff201f26:Color.WHITE;
        GlassSurface glass=new GlassSurface(a,radius,a.dark,Kind.HERO,
            Palette.alpha(neutral,36),Palette.alpha(neutral,20),Palette.alpha(neutral,31));
        glass.classicTint=a.dark?a.colors.dark:a.colors.bright;return glass;
    }
    static GlassSurface tinted(Context host,float radius,boolean dark,int color){
        int alpha=Color.alpha(color);
        int start=Palette.alpha(Palette.blend(color,Color.WHITE,alpha==255?.055f:.025f),alpha);
        int end=Palette.alpha(Palette.blend(color,Color.BLACK,.016f),alpha);
        GlassSurface glass=new GlassSurface(host,radius,dark,Kind.TINT,start,color,end);
        glass.classicTint=color;return glass;
    }
    private boolean lens(){return kind==Kind.SELECTION||kind==Kind.DATE||kind==Kind.PREVIEW;}
    private boolean classic(){return kind!=Kind.PREVIEW;}
    private boolean selected(){return kind==Kind.SELECTION||kind==Kind.DATE;}
    @Override protected void onBoundsChange(Rect b){
        if(b.isEmpty())return;
        arc=Math.min(corner,Math.min(b.width(),b.height())*.5f);
        body=new LinearGradient(0,b.top,0,b.bottom,new int[]{top,middle,bottom},null,Shader.TileMode.CLAMP);
        if(classic()){
            boolean active=selected();
            int bright=night?(active?0xbcffffff:0x62ffffff):0xfcffffff;
            int dim=night?0x2affffff:0x59695760;
            rim=new LinearGradient(b.left,b.top,b.right,b.bottom,
                new int[]{bright,night?0x32ffffff:0x94ffffff,dim,bright},
                new float[]{0,.33f,.71f,1},Shader.TileMode.CLAMP);
            int tint=classicTint;
            reflection=new LinearGradient(0,b.top,0,b.bottom,
                new int[]{bright,0x00ffffff,0x00ffffff,Palette.alpha(tint,active?168:73)},
                new float[]{0,.22f,.75f,1},Shader.TileMode.CLAMP);
            positionLight();return;
        }
        int bright=night?0xaeffffff:0xffffffff;
        int shade=night?0x14ffffff:0x29191122;
        int soft=night?0x42ffffff:0x98ffffff;
        rim=new LinearGradient(b.left,b.top,b.right,b.bottom,
            new int[]{bright,soft,shade,soft,bright},new float[]{0,.24f,.60f,.86f,1},Shader.TileMode.CLAMP);
        int shine=night?0x44ffffff:0xafffffff;
        float band=Math.min(.32f,Math.max(.012f,arc*.44f/b.height()));
        reflection=new LinearGradient(0,b.top,0,b.bottom,
            new int[]{shine,0x00ffffff,0x00ffffff,Palette.alpha(shine,Color.alpha(shine)*2/3)},
            new float[]{0,band,1-band*.7f,1},Shader.TileMode.CLAMP);
        glint=null;
        positionLight();
    }
    void onLift(Runnable callback){onLift=callback;}
    float lift(){return Math.max(pressure,lens()?Math.abs(shift):0);}
    void contact(boolean down){
        if(pressed==down||kind==Kind.CARD||kind==Kind.HERO)return;
        pressed=down;
        if(anim!=null)anim.cancel();
        if(!ValueAnimator.areAnimatorsEnabled()){setPressure(down?1:0);return;}
        float start=pressure;
        anim=ValueAnimator.ofFloat(0,1);
        anim.setDuration(down?120:245);
        anim.setInterpolator(new LinearInterpolator());
        anim.addUpdateListener(v->setPressure(Impact.contact(start,down,v.getAnimatedFraction())));
        anim.start();
    }
    private void setPressure(float amount){
        amount=Math.max(0,Math.min(1,amount));
        if(pressure==amount)return;
        pressure=amount;
        if(onLift!=null)onLift.run();
        invalidateSelf();
    }
    @Override public void jumpToCurrentState(){
        if(anim!=null)anim.cancel();
        setPressure(pressed?1:0);
    }
    @Override public boolean isStateful(){return kind!=Kind.CARD&&kind!=Kind.HERO;}
    @Override protected boolean onStateChange(int[] states){
        boolean down=false;
        for(int state:states)if(state==android.R.attr.state_pressed){down=true;break;}
        if(down==pressed)return false;
        contact(down);return true;
    }
    @Override public void setHotspot(float x,float y){
        Rect b=getBounds();
        if(!b.isEmpty())focus((x-b.exactCenterX())*2/b.width());
    }
    void focus(float x){
        x=Math.max(-1,Math.min(1,x));
        if(x==focus)return;
        focus=x;if(pressure>0)invalidateSelf();
    }
    void tilt(float value){
        value=Math.max(-1,Math.min(1,value));
        if(shift==value)return;
        shift=value;
        if(body!=null)positionLight();
        invalidateSelf();
    }
    private void positionLight(){
        light.setTranslate(0,arc*.18f*shift);
        body.setLocalMatrix(light);
        Rect b=getBounds();
        light.setTranslate(b.width()*.15f*shift,0);
        rim.setLocalMatrix(light);
        light.setSkew(0,arc*.35f*shift/b.width(),b.exactCenterX(),b.exactCenterY());
        reflection.setLocalMatrix(light);
    }
    private void fill(Canvas c,Shader shader,float alpha){
        if(alpha<=0)return;
        paint.setStyle(Paint.Style.FILL);paint.setShader(shader);
        paint.setAlpha(Math.round(opacity*alpha));
        c.drawRoundRect(rect,arc,arc,paint);
    }
    @Override public void draw(Canvas c){
        if(getBounds().isEmpty()||opacity==0)return;
        rect.set(getBounds());
        float depth=lift();
        if(classic()){
            // Reuse the old glass skin rather than the high-swelling 1.10.0 lens.
            boolean active=selected();
            rect.inset(edge*.5f,edge*.5f);
            fill(c,body,1-depth*.08f);
            paint.setStyle(Paint.Style.STROKE);paint.setShader(rim);paint.setStrokeWidth(edge);
            paint.setAlpha(opacity);c.drawRoundRect(rect,arc,arc,paint);
            rect.inset(edge,edge);
            paint.setStrokeWidth(edge*1.28f);paint.setShader(reflection);
            paint.setAlpha(opacity*(active?83:48)/100);
            c.drawRoundRect(rect,Math.max(0,arc-edge),Math.max(0,arc-edge),paint);
            return;
        }
        if(kind==Kind.PREVIEW&&depth==0)return;
        float thinning=lens()?.86f:kind==Kind.CONTROL?.42f:kind==Kind.SHEET?.10f:.18f;
        fill(c,body,1-depth*thinning);
        if(depth>0){
            if(glint==null)glint=new RadialGradient(0,0,Math.max(1,arc*1.75f),
                night?0x70ffffff:0xc0ffffff,0x00ffffff,Shader.TileMode.CLAMP);
            light.setTranslate(rect.centerX()+rect.width()*.41f*(pressure>0?focus:shift),rect.top);
            glint.setLocalMatrix(light);
            fill(c,glint,depth*(lens()?.95f:.55f));
        }
        float sheen=lens()?depth:kind==Kind.TINT?.12f+.44f*depth:.62f+.38f*depth;
        fill(c,reflection,sheen);
        float strength=lens()?depth:kind==Kind.TINT?.26f+.56f*depth:1;
        if(strength==0)return;
        float width=edge*(1+depth*.50f);
        rect.inset(width*.5f,width*.5f);
        float r=Math.max(0,arc-width*.5f);
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(width);paint.setShader(rim);
        paint.setAlpha(Math.round(opacity*strength));
        c.drawRoundRect(rect,r,r,paint);
    }
    @Override public void getOutline(Outline outline){
        outline.setRoundRect(getBounds(),arc);outline.setAlpha(lens()?.45f:.55f);
    }
    @Override public void setAlpha(int alpha){if(opacity!=alpha){opacity=alpha;invalidateSelf();}}
    @Override public int getAlpha(){return opacity;}
    @Override public void setColorFilter(ColorFilter filter){paint.setColorFilter(filter);invalidateSelf();}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
