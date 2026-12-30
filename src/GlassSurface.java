package app.isol.dump;

import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Shared translucent skin. Text and controls always draw above the optics. */
final class GlassSurface extends Drawable {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect=new RectF();
    private final boolean active,night;
    private final float density,corner;
    private final int tint;
    private int opacity=255;
    private Shader body,rim,inner;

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
        int base=night?0xff201f26:Color.WHITE;
        int mix=Palette.blend(base,tint,active?(night?.19f:.22f):.035f);
        int[] colors=active?new int[]{Palette.alpha(mix,night?205:203),Palette.alpha(mix,night?149:151),Palette.alpha(mix,night?165:141)}
            :new int[]{Palette.alpha(mix,night?183:161),Palette.alpha(mix,night?144:112),Palette.alpha(mix,night?179:154)};
        body=new LinearGradient(0,b.top,0,b.bottom,colors,null,Shader.TileMode.CLAMP);
        int bright=night?(active?0xbcffffff:0x62ffffff):0xfcffffff;
        int dim=night?0x2affffff:0x59695760;
        rim=new LinearGradient(b.left,b.top,b.right,b.bottom,new int[]{
            bright,night?0x32ffffff:0x94ffffff,dim,bright},new float[]{0,.33f,.71f,1},Shader.TileMode.CLAMP);
        inner=new LinearGradient(0,b.top,0,b.bottom,new int[]{bright,0x00ffffff,0x00ffffff,
            Palette.alpha(tint,active?168:73)},new float[]{0,.22f,.75f,1},Shader.TileMode.CLAMP);
    }
    @Override public void draw(Canvas c){
        Rect b=getBounds();
        if(b.isEmpty()||opacity==0)return;
        float radius=Math.min(corner,Math.min(b.width(),b.height())*.5f);
        float edge=Math.max(1,density*(active?.88f:.66f));
        rect.set(b);rect.inset(edge*.5f,edge*.5f);
        paint.setStyle(Paint.Style.FILL);paint.setShader(body);paint.setAlpha(opacity);
        c.drawRoundRect(rect,radius,radius,paint);
        paint.setStyle(Paint.Style.STROKE);paint.setShader(rim);paint.setStrokeWidth(edge);
        c.drawRoundRect(rect,radius,radius,paint);
        rect.inset(edge,edge);
        paint.setStrokeWidth(edge*1.28f);paint.setShader(inner);
        paint.setAlpha(opacity*(active?83:48)/100);
        c.drawRoundRect(rect,Math.max(0,radius-edge),Math.max(0,radius-edge),paint);
    }
    @Override public void getOutline(Outline outline){outline.setRoundRect(getBounds(),corner);outline.setAlpha(.65f);}
    @Override public void setAlpha(int alpha){if(opacity!=alpha){opacity=alpha;invalidateSelf();}}
    @Override public int getAlpha(){return opacity;}
    @Override public void setColorFilter(ColorFilter filter){paint.setColorFilter(filter);invalidateSelf();}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
