package app.isol.dump;

import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Shared finish above the refracted dock or a stationary control track. */
final class GlassSurface extends Drawable {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect=new RectF();
    private final Matrix light=new Matrix();
    private final boolean active,night;
    private final float density,corner;
    private final int tint;
    private int opacity=255;
    private Shader body,rim,inner,leading,trailing;
    private float shift,arc;

    GlassSurface(MainActivity a,float radius,boolean selected){
        this(a,radius,selected,a.colors);
    }
    GlassSurface(MainActivity a,float radius,boolean selected,Palette palette){
        density=a.getResources().getDisplayMetrics().density;
        corner=radius*density;active=selected;night=a.dark;
        tint=night?palette.dark:palette.bright;
    }
    @Override protected void onBoundsChange(Rect b){
        if(b.isEmpty())return;
        arc=Math.min(corner,Math.min(b.width(),b.height())*.5f);
        int base=night?0xff211f28:Color.WHITE;
        int mix=Palette.blend(base,tint,active?(night?.25f:.16f):.025f);
        int top=active?144:83,mid=active?76:28,foot=active?106:53;
        body=new LinearGradient(0,b.top,0,b.bottom,new int[]{
            Palette.alpha(mix,top),Palette.alpha(mix,mid),Palette.alpha(mix,mid),
            Palette.alpha(mix,foot)},new float[]{0,.24f,.68f,1},Shader.TileMode.CLAMP);
        int white=night?(active?0xbaffffff:0x73ffffff):0xfaffffff;
        int shadow=night?0x70100d18:0x49332536;
        rim=new LinearGradient(b.left,b.top,b.right,b.bottom,new int[]{
            white,night?0x48ffffff:0xadffffff,shadow,white},
            new float[]{0,.22f,.67f,1},Shader.TileMode.CLAMP);
        inner=new LinearGradient(0,b.top,0,b.bottom,new int[]{
            white,Palette.alpha(tint,36),0x00ffffff,shadow,Palette.alpha(tint,active?118:69)},
            new float[]{0,.14f,.48f,.92f,1},Shader.TileMode.CLAMP);
        // Small, opposing caustics follow the curvature instead of tracing
        // a uniform white outline around the entire control.
        leading=glint(b.left+.32f*arc,b.top+.32f*arc);
        trailing=glint(b.right-.32f*arc,b.bottom-.32f*arc);
        positionLight();
    }
    private Shader glint(float x,float y){
        return new RadialGradient(x,y,Math.max(1,arc*.86f),
            new int[]{0xffffffff,0x99ffffff,0x29ffffff,0x00ffffff},
            new float[]{0,.20f,.54f,1},Shader.TileMode.CLAMP);
    }
    void tilt(float value){
        value=Math.max(-1,Math.min(1,value));
        if(shift==value)return;
        shift=value;
        if(leading!=null)positionLight();
        invalidateSelf();
    }
    private void positionLight(){
        light.setTranslate(arc*.26f*shift,-arc*.23f*shift);
        leading.setLocalMatrix(light);trailing.setLocalMatrix(light);
    }
    private void layer(Canvas c,Shader shader,float width,int percent){
        float inset=width*.5f;
        rect.set(getBounds());rect.inset(inset,inset);
        float r=Math.max(0,arc-inset);
        paint.setStyle(width==0?Paint.Style.FILL:Paint.Style.STROKE);
        paint.setStrokeWidth(width);paint.setShader(shader);paint.setAlpha(opacity*percent/100);
        c.drawRoundRect(rect,r,r,paint);
    }
    @Override public void draw(Canvas c){
        if(getBounds().isEmpty()||opacity==0)return;
        float edge=Math.max(1,density*(active?.88f:.66f));
        layer(c,body,0,100);
        layer(c,inner,Math.min(arc*.42f,density*(active?3.7f:2.8f)),active?45:32);
        layer(c,rim,edge,100);
        int strength=(active?88:63)*(night?60:100)/100;
        layer(c,leading,0,strength);
        layer(c,trailing,0,strength);
    }
    @Override public void getOutline(Outline outline){outline.setRoundRect(getBounds(),arc);outline.setAlpha(.54f);}
    @Override public void setAlpha(int alpha){if(opacity!=alpha){opacity=alpha;invalidateSelf();}}
    @Override public int getAlpha(){return opacity;}
    @Override public void setColorFilter(ColorFilter filter){paint.setColorFilter(filter);invalidateSelf();}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
