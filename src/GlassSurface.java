package app.isol.dump;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;

/** One hairline around the container. Selection is a translucent tint within
 * that surface, with no second rim or cast shadow. All ink is drawn above it. */
final class GlassSurface extends Drawable {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect=new RectF();
    private final Matrix light=new Matrix();
    private final boolean active,night;
    private final float corner,edge;
    private final int top,middle,bottom;
    private int opacity=255;
    private Shader body,rim;
    private float shift,arc;

    GlassSurface(MainActivity a,float radius,boolean selected){
        this(a,radius,selected,a.colors);
    }
    GlassSurface(MainActivity a,float radius,boolean selected,Palette palette){
        this(a,radius,a.dark,selected,
            selected?(a.dark?0x20ffffff:0x1915121a):(a.dark?0x66201f26:0x60ffffff),
            selected?Palette.alpha(Palette.blend(a.dark?Color.WHITE:0xff17151d,palette.accent(a.dark),.08f),a.dark?30:25):(a.dark?0x38201f26:0x32ffffff),
            selected?(a.dark?0x22ffffff:0x1c16151a):(a.dark?0x57211f26:0x4bffffff));
    }
    private GlassSurface(Context host,float radius,boolean dark,boolean selected,int start,int mid,int end){
        float density=host.getResources().getDisplayMetrics().density;
        corner=radius*density;edge=Math.max(1,density*.72f);
        active=selected;night=dark;top=start;middle=mid;bottom=end;
    }
    // Preserve the original opacity and contrast of actions and editable fields.
    static GlassSurface tinted(Context host,float radius,boolean dark,int color){
        int alpha=Color.alpha(color);
        int start=Palette.alpha(Palette.blend(color,Color.WHITE,dark?.055f:.035f),alpha);
        int end=Palette.alpha(Palette.blend(color,Color.BLACK,.022f),alpha);
        return new GlassSurface(host,radius,dark,false,start,color,end);
    }
    @Override protected void onBoundsChange(Rect b){
        if(b.isEmpty())return;
        arc=Math.min(corner,Math.min(b.width(),b.height())*.5f);
        body=new LinearGradient(0,b.top,0,b.bottom,new int[]{top,middle,bottom},null,Shader.TileMode.CLAMP);
        if(!active){
            int white=night?0x68ffffff:0xf2ffffff;
            rim=new LinearGradient(b.left,b.top,b.right,b.bottom,new int[]{
                white,night?0x2affffff:0x94ffffff,night?0x1affffff:0x262c2230,white},
                new float[]{0,.28f,.68f,1},Shader.TileMode.CLAMP);
        }
        positionLight();
    }
    void tilt(float value){
        value=Math.max(-1,Math.min(1,value));
        if(shift==value)return;
        shift=value;
        if(body!=null)positionLight();
        invalidateSelf();
    }
    private void positionLight(){
        light.setTranslate(0,arc*.34f*shift);
        body.setLocalMatrix(light);
        if(rim!=null){
            light.setTranslate(getBounds().width()*.12f*shift,0);
            rim.setLocalMatrix(light);
        }
    }
    @Override public void draw(Canvas c){
        if(getBounds().isEmpty()||opacity==0)return;
        rect.set(getBounds());
        paint.setAlpha(opacity);paint.setStyle(Paint.Style.FILL);paint.setShader(body);
        c.drawRoundRect(rect,arc,arc,paint);
        if(active)return;
        rect.inset(edge*.5f,edge*.5f);
        float r=Math.max(0,arc-edge*.5f);
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(edge);paint.setShader(rim);
        c.drawRoundRect(rect,r,r,paint);
    }
    @Override public void getOutline(Outline outline){
        outline.setRoundRect(getBounds(),arc);outline.setAlpha(active?0:.44f);
    }
    @Override public void setAlpha(int alpha){if(opacity!=alpha){opacity=alpha;invalidateSelf();}}
    @Override public int getAlpha(){return opacity;}
    @Override public void setColorFilter(ColorFilter filter){paint.setColorFilter(filter);invalidateSelf();}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
