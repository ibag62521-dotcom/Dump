package app.isol.dump;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.animation.ValueAnimator;
import android.view.animation.LinearInterpolator;
import java.util.HashMap;

final class Art {
    static final int BLUE=0xff1255ee, INK=0xff10172a, MUTED=0xff56637b, PALE=0xffe8f0ff;
    static final HashMap<String,String> paths=new HashMap<>();
    static {
        paths.put("홈","M3 10 L12 2.6 L21 10 V20 Q21 21 20 21 H15 V14 H9 V21 H4 Q3 21 3 20 Z");
        paths.put("인박스","M2 14 L5 5 Q5.4 4 7 4 H17 Q18.6 4 19 5 L22 14 V19 Q22 20 20 20 H4 Q2 20 2 19 Z M2 14 H8 Q9 17 12 17 Q15 17 16 14 H22");
        paths.put("보관함","M2 6 Q2 4 4 4 H9 L11.5 7 H20 Q22 7 22 9 V18 Q22 20 20 20 H4 Q2 20 2 18 Z");
        paths.put("캘린더","M4 5 H20 Q21 5 21 7 V19 Q21 21 19 21 H5 Q3 21 3 19 V7 Q3 5 4 5 Z M3 10 H21 M7 3 V7 M17 3 V7");
        paths.put("화면 모드","M12 2.5 C24.6 2.5 24.6 21.5 12 21.5 C-0.6 21.5 -0.6 2.5 12 2.5 Z M12 3 L12 21 M15 4 V20 M18 6 V18");
        paths.put("삭제","M3 6 H21 M9 6 V3 H15 V6 M5 6 L6 20 Q6 21 8 21 H16 Q18 21 18 20 L19 6 M10 10 V17 M14 10 V17");
        paths.put("시간","M12 2 C25.33 2 25.33 22 12 22 C-1.33 22 -1.33 2 12 2 Z M12 6 V12 L16 14");
        paths.put("알림 설정","M4 17 Q6 15 6 11 V10 Q6 4 12 4 Q18 4 18 10 V11 Q18 15 20 17 Q20 18 19 18 H5 Q4 18 4 17 Z M12 2 V4 M10 21 Q12 23 14 21");
        paths.put("검색","M17.5 10 C17.5 20 2.5 20 2.5 10 C2.5 0 17.5 0 17.5 10 Z M16 16 L22 22");
        paths.put("마이크","M9 5 C9 1 15 1 15 5 V12 C15 16 9 16 9 12 Z M5 10 V12 C5 21 19 21 19 12 V10 M12 19 V22 M9 22 H15");
        paths.put("지출","M3 9 H17 V15 Q17 21 10 21 Q3 21 3 15 Z M17 10 H19 C23 10 23 16 17 16 M7 6 Q6 5 7 3 M11 6 Q10 5 11 3 M15 6 Q14 5 15 3");
        paths.put("메모","M5 3 H19 V16 L14 21 H5 Z M9 9 H15 M9 13 H13");
        paths.put("완료","M5 12 L10 17 L19 7");
        paths.put("다음","M9 5 L16 12 L9 19");
        paths.put("이전","M15 5 L8 12 L15 19");
        paths.put("닫기","M6 6 L18 18 M18 6 L6 18");
        paths.put("별","M12 0 Q13 11 24 12 Q13 13 12 24 Q11 13 0 12 Q11 11 12 0");
    }
    static final HashMap<String,Path> icons=new HashMap<>();
    static Path parse(String data){
        if(icons.containsKey(data))return icons.get(data);
        Path p=new Path();
        java.util.Scanner s=new java.util.Scanner(data.replaceAll("([A-Z])"," $1 ")).useLocale(java.util.Locale.US);
        float x=0,y=0;
        while(s.hasNext()){
            switch(s.next()){
                case "M":p.moveTo(x=s.nextFloat(),y=s.nextFloat());break;
                case "L":p.lineTo(x=s.nextFloat(),y=s.nextFloat());break;
                case "H":p.lineTo(x=s.nextFloat(),y);break;
                case "V":p.lineTo(x,y=s.nextFloat());break;
                case "Q":p.quadTo(s.nextFloat(),s.nextFloat(),x=s.nextFloat(),y=s.nextFloat());break;
                case "C":p.cubicTo(s.nextFloat(),s.nextFloat(),s.nextFloat(),s.nextFloat(),x=s.nextFloat(),y=s.nextFloat());break;
                case "Z":p.close();break;
            }
        }
        s.close();icons.put(data,p);
        return p;
    }
    static class Symbol extends View {
        final Paint p=new Paint(3);
        final Path path;
        Symbol(Context c,String name,int color){
            super(c);
            path=parse(paths.get(name));
            p.setColor(color);p.setStrokeWidth(1.85f);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
            p.setStyle(name.equals("별")||name.equals("홈")&&(color==BLUE||color==0xff92caff||color==0xff104ecd)?Paint.Style.FILL_AND_STROKE:Paint.Style.STROKE);
        }
        protected void onDraw(Canvas c){
            float size=Math.min(getWidth(),getHeight())*.92f;
            c.translate((getWidth()-size)/2,(getHeight()-size)/2);
            c.scale(size/24,size/24);c.drawPath(path,p);
        }
    }
    static final class Atmosphere extends Drawable {
        final boolean night;
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        Shader sky,glow,ice,halo;
        Atmosphere(boolean dark){night=dark;}
        protected void onBoundsChange(Rect b){
            float w=b.width(),h=b.height(); if(w<=0||h<=0)return;
            sky=new LinearGradient(0,0,w,h,night?0xff080f20:0xfffbfdff,night?0xff090d19:0xfff2f6ff,Shader.TileMode.CLAMP);
            glow=new RadialGradient(w*.05f,h*.91f,w*.65f,night?0x883257ac:0x7a93c1ff,0,Shader.TileMode.CLAMP);
            ice=new RadialGradient(w*.93f,h*.8f,w*.7f,night?0x52266394:0x778fe7f3,0,Shader.TileMode.CLAMP);
            halo=new RadialGradient(w*.81f,h*.1f,w*.79f,night?0x443250ac:0x49adc9ff,0,Shader.TileMode.CLAMP);
        }
        public void draw(Canvas c){for(Shader s:new Shader[]{sky,glow,ice,halo}){p.setShader(s);c.drawRect(getBounds(),p);}}
        public int getOpacity(){return PixelFormat.OPAQUE;}
        public void setAlpha(int a){p.setAlpha(a);}
        public void setColorFilter(ColorFilter f){p.setColorFilter(f);}
    }
    static final class Waves extends View {
        final Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path edge=new Path(),clip=new Path();
        final Shader[] glass=new Shader[4];
        Shader sky;
        float phase;
        ValueAnimator loop;
        final boolean night;
        Waves(Context c,boolean dark){super(c);night=dark;}
        protected void onSizeChanged(int w,int h,int oldW,int oldH){
            if(w<1||h<1)return;
            float r=getResources().getDisplayMetrics().density*26;
            clip.reset();clip.addRoundRect(0,0,w,h,r,r,Path.Direction.CW);
            sky=new LinearGradient(0,h,w,0,night?new int[]{0xcb102570,0xce12479c,0xc9409ed9}:new int[]{0xf0092ba3,0xf0104ce4,0xe54795ff},null,Shader.TileMode.CLAMP);
            for(int i=0;i<4;i++)
                glass[i]=new LinearGradient(w*.35f,h,w,h*.3f,new int[]{0x22ffffff,0x94c2faff,0x229af8ff,0x9bd0efff,0x38ffffff},null,Shader.TileMode.CLAMP);
        }
        void motion(boolean on){
            if(loop!=null){loop.cancel();loop=null;}
            if(!on||!isAttachedToWindow()||!ValueAnimator.areAnimatorsEnabled())return;
            loop=ValueAnimator.ofFloat(0,(float)(Math.PI*2));loop.setDuration(11200);
            loop.setRepeatCount(ValueAnimator.INFINITE);loop.setInterpolator(new LinearInterpolator());
            loop.addUpdateListener(a->{phase=(float)a.getAnimatedValue();invalidate();});loop.start();
        }
        public void onVisibilityAggregated(boolean visible){super.onVisibilityAggregated(visible);motion(visible);}
        protected void onDetachedFromWindow(){motion(false);super.onDetachedFromWindow();}
        protected void onDraw(Canvas c){
            float w=getWidth(),h=getHeight();
            c.clipPath(clip);brush.setStyle(Paint.Style.FILL);brush.setAlpha(255);brush.setShader(sky);c.drawPaint(brush);
            for(int i=0;i<4;i++){
                float z=(float)Math.sin(phase+i*.56f),x=.64f+.025f*z, y=.64f+i*.084f+.04f*z;
                edge.reset();edge.moveTo(w*(.28f+i*.052f),h*1.14f);
                edge.cubicTo(w*.47f,h*(y-.08f),w*.5f,h*(y+.1f),w*x,h*y);
                edge.cubicTo(w*(.81f+z*.04f),h*(y-.12f),w*.78f,h*(.09f+i*.15f),w*1.05f,h*(.16f+i*.12f-z*.065f));
                edge.lineTo(w*1.05f,h*1.14f);edge.close();
                brush.setShader(glass[i]);brush.setStyle(Paint.Style.FILL);brush.setAlpha(200);c.drawPath(edge,brush);
                brush.setShader(null);brush.setStyle(Paint.Style.STROKE);brush.setColor(0xbae1fbff);brush.setStrokeWidth(w*.0022f);c.drawPath(edge,brush);
            }
        }
    }
}
