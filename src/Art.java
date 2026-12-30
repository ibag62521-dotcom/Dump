package app.isol.dump;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.animation.ValueAnimator;
import android.view.animation.LinearInterpolator;
import java.util.HashMap;

final class Art {
    static final HashMap<String,String> paths=new HashMap<>();
    static {
        paths.put("홈","M3 10 L12 2.6 L21 10 V20 Q21 21 20 21 H15 V14 H9 V21 H4 Q3 21 3 20 Z");
        paths.put("인박스","M2 14 L5 5 Q5.4 4 7 4 H17 Q18.6 4 19 5 L22 14 V19 Q22 20 20 20 H4 Q2 20 2 19 Z M2 14 H8 Q9 17 12 17 Q15 17 16 14 H22");
        paths.put("보관함","M2 6 Q2 4 4 4 H9 L11.5 7 H20 Q22 7 22 9 V18 Q22 20 20 20 H4 Q2 20 2 18 Z");
        paths.put("캘린더","M4 5 H20 Q21 5 21 7 V19 Q21 21 19 21 H5 Q3 21 3 19 V7 Q3 5 4 5 Z M3 10 H21 M7 3 V7 M17 3 V7");
        paths.put("화면 설정","M12 2.5 C6.4 2.5 2 7 2 12.5 C2 17.5 6 21.5 11 21.5 Q14 21.5 13 18 Q12 14 16 14 H18 Q22 14 22 10.5 C22 6.5 17.5 2.5 12 2.5 Z M6.5 12 H6.7 M9 7.9 H9.2 M13.6 6.9 H13.8 M17.4 9.3 H17.6");
        paths.put("소리","M3 9 H7 L13 4 V20 L7 15 H3 Z M16 8 Q20 12 16 16 M19 5 Q25 12 19 19");
        paths.put("진동","M8 4 H16 Q17 4 17 5 V19 Q17 20 16 20 H8 Q7 20 7 19 V5 Q7 4 8 4 Z M4 8 V16 M20 8 V16 M1 10 V14 M23 10 V14");
        paths.put("잠금","M5 10 H19 V21 H5 Z M8 10 V7 Q8 3 12 3 Q16 3 16 7 V10 M12 14 V17");
        paths.put("편집","M3 21 L4.5 15.5 L16.5 3.5 Q18 2 19.5 3.5 L20.5 4.5 Q22 6 20.5 7.5 L8.5 19.5 Z M14 6 L18 10");
        paths.put("할 일","M5 3 H19 Q21 3 21 5 V19 Q21 21 19 21 H5 Q3 21 3 19 V5 Q3 3 5 3 Z M7 12 L10 15 L17 8");
        paths.put("삭제","M3 6 H21 M9 6 V3 H15 V6 M5 6 L6 20 Q6 21 8 21 H16 Q18 21 18 20 L19 6 M10 10 V17 M14 10 V17");
        paths.put("시간","M12 2 C25.33 2 25.33 22 12 22 C-1.33 22 -1.33 2 12 2 Z M12 6 V12 L16 14");
        paths.put("알림 설정","M4 17 Q6 15 6 11 V10 Q6 4 12 4 Q18 4 18 10 V11 Q18 15 20 17 Q20 18 19 18 H5 Q4 18 4 17 Z M12 2 V4 M10 21 Q12 23 14 21");
        paths.put("조용히","M3 3 L21 21 M6.6 7 Q6 8 6 11 Q6 15 4 17 Q4 18 5 18 H17 M9.4 4.7 Q10.5 4 12 4 Q18 4 18 11 Q18 12 18.4 13.4 M12 2 V4 M10 21 Q12 23 14 21");
        paths.put("팝업","M4 4 H20 Q22 4 22 6 V18 Q22 20 20 20 H4 Q2 20 2 18 V6 Q2 4 4 4 Z M6 14 H18");
        paths.put("전체 화면","M3 9 V4 Q3 3 4 3 H9 M15 3 H20 Q21 3 21 4 V9 M21 15 V20 Q21 21 20 21 H15 M9 21 H4 Q3 21 3 20 V15");
        paths.put("허용","M12 2 C25.33 2 25.33 22 12 22 C-1.33 22 -1.33 2 12 2 Z M7.5 12 L10.5 15 L16.5 9");
        paths.put("검색","M17.5 10 C17.5 20 2.5 20 2.5 10 C2.5 0 17.5 0 17.5 10 Z M16 16 L22 22");
        paths.put("마이크","M9 5 C9 1 15 1 15 5 V12 C15 16 9 16 9 12 Z M5 10 V12 C5 21 19 21 19 12 V10 M12 19 V22 M9 22 H15");
        paths.put("지출","M3 9 H17 V15 Q17 21 10 21 Q3 21 3 15 Z M17 10 H19 C23 10 23 16 17 16 M7 6 Q6 5 7 3 M11 6 Q10 5 11 3 M15 6 Q14 5 15 3");
        for(ExpenseIcons icon:ExpenseIcons.ALL.values())paths.put(icon.key,icon.path);
        paths.put("분류","M3 3 H10 V10 H3 Z M14 3 H21 V10 H14 Z M3 14 H10 V21 H3 Z M14 14 H21 V21 H14 Z");
        paths.put("펼침","M5 9 L12 16 L19 9");
        paths.put("다시","M4 10 C5 1 20 1 21 12 C21 23 6 24 3 15 M3 4 V10 H9 M12 7 V12 L15 14");
        paths.put("자동 정리","M12 2 Q13.8 10.2 22 12 Q13.8 13.8 12 22 Q10.2 13.8 2 12 Q10.2 10.2 12 2 Z");
        paths.put("메모","M5 3 H19 V16 L14 21 H5 Z M9 9 H15 M9 13 H13");
        paths.put("완료","M5 12 L10 17 L19 7");
        paths.put("다음","M9 5 L16 12 L9 19");
        paths.put("이전","M15 5 L8 12 L15 19");
        paths.put("닫기","M6 6 L18 18 M18 6 L6 18");
        paths.put("추가","M5 12 H19 M12 5 V19");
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
        Symbol(Context c,String name,int color){this(c,name,color,false);}
        Symbol(Context c,String name,int color,boolean filled){
            super(c);
            String data=paths.get(name);
            // Filled tab variants keep the inner cutouts visible.
            if(filled)switch(name){
                case "홈":data="M2 10 Q2 9 3 8.5 L10.5 2.6 Q12 1.5 13.5 2.6 L21 8.5 Q22 9 22 10 V20 Q22 22 20 22 H15 V15 Q15 14 14 14 H10 Q9 14 9 15 V22 H4 Q2 22 2 20 Z";break;
                case "인박스":data="M1 14 L4.5 5 Q5 3 7 3 H17 Q19 3 19.5 5 L23 14 V19 Q23 22 20 22 H4 Q1 22 1 19 Z M3.5 13 H8 Q9 13 9.5 14 Q12 18 14.5 14 Q15 13 16 13 H20.5 L17.5 5 H6.5 Z";break;
                case "보관함":data="M1 6 Q1 3 4 3 H8.5 Q10 3 11 4 L13 6 H20 Q23 6 23 9 V18 Q23 21 20 21 H4 Q1 21 1 18 Z M3 8 H21 V9.5 H3 Z";break;
                case "캘린더":data="M3 4 H6 V2 H8 V4 H16 V2 H18 V4 H20 Q22 4 22 6 V20 Q22 22 20 22 H4 Q2 22 2 20 V6 Q2 4 3 4 Z M4 10 H20 V20 H4 Z M6 12 H9 V14 H6 Z M11 12 H14 V14 H11 Z M6 16 H9 V18 H6 Z M11 16 H14 V18 H11 Z M16 12 H18 V14 H16 Z";break;
            }
            path=filled?new Path(parse(data)):parse(data);
            if(filled)path.setFillType(Path.FillType.EVEN_ODD);
            p.setColor(color);p.setStrokeWidth(1.85f);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
            p.setStyle(filled?Paint.Style.FILL:name.equals("홈")&&c instanceof MainActivity&&color==((MainActivity)c).ACCENT?Paint.Style.FILL_AND_STROKE:Paint.Style.STROKE);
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
        final Palette colors;
        Atmosphere(boolean dark,Palette palette){night=dark;colors=palette;}
        protected void onBoundsChange(Rect b){
            float w=b.width(),h=b.height(); if(w<=0||h<=0)return;
            sky=new LinearGradient(0,0,w,h,night?colors.tint(0xff130d11):colors.tint(0xfffffdfc),night?colors.tint(0xff100f13):colors.tint(0xfffff7f6),Shader.TileMode.CLAMP);
            glow=new RadialGradient(w*.05f,h*.91f,w*.65f,night?colors.tint(0x5a84162c):colors.tint(0x54ffafb7),0,Shader.TileMode.CLAMP);
            ice=new RadialGradient(w*.93f,h*.8f,w*.7f,night?colors.tint(0x529c3f37):colors.tint(0x52ffd0bc),0,Shader.TileMode.CLAMP);
            halo=new RadialGradient(w*.81f,h*.1f,w*.79f,night?colors.tint(0x329f182f):colors.tint(0x30ffa6ae),0,Shader.TileMode.CLAMP);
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
        boolean night;
        final boolean miniature;
        final Palette colors;
        final int rim;
        Waves(Context c,boolean dark,Palette palette,boolean small){
            super(c);night=dark;colors=palette;miniature=small;
            rim=colors.tint(0xbaffefdf);
        }
        void previewMode(boolean dark){
            if(night==dark)return;
            night=dark;
            prepareGradients(getWidth(),getHeight());
            invalidate();
        }
        protected void onSizeChanged(int w,int h,int oldW,int oldH){
            prepareGradients(w,h);
        }
        private void prepareGradients(int w,int h){
            if(w<1||h<1)return;
            float r=getResources().getDisplayMetrics().density*(miniature?16:26);
            clip.reset();clip.addRoundRect(0,0,w,h,r,r,Path.Direction.CW);
            int[] shades=colors.wave(night);
            if(!miniature)for(int i=0;i<shades.length;i++)
                shades[i]=Palette.alpha(shades[i],Math.round(Color.alpha(shades[i])*.78f));
            sky=new LinearGradient(0,h,w,0,shades,null,Shader.TileMode.CLAMP);
            for(int i=0;i<4;i++)
                glass[i]=new LinearGradient(w*.35f,h,w,h*.3f,new int[]{0x22ffffff,colors.tint(0x94ffe4ce),colors.tint(0x22ffb593),colors.tint(0x9bffddd7),0x38ffffff},null,Shader.TileMode.CLAMP);
        }
        private boolean covered;
        void setCovered(boolean covered){
            this.covered=covered;
            if(loop==null){
                if(!covered&&isShown()&&getWindowVisibility()==VISIBLE)motion(true);
                return;
            }
            if(covered)loop.pause();
            else if(loop.isPaused())loop.resume();
        }
        void motion(boolean on){
            if(loop!=null){loop.cancel();loop=null;}
            if(miniature||!on||!isAttachedToWindow()||!ValueAnimator.areAnimatorsEnabled())return;
            loop=ValueAnimator.ofFloat(0,(float)(Math.PI*2));loop.setDuration(11200);
            loop.setRepeatCount(ValueAnimator.INFINITE);loop.setInterpolator(new LinearInterpolator());
            loop.addUpdateListener(a->{phase=(float)a.getAnimatedValue();invalidate();});loop.start();if(covered)loop.pause();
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
                brush.setShader(null);brush.setStyle(Paint.Style.STROKE);brush.setColor(rim);brush.setStrokeWidth(w*.0022f);c.drawPath(edge,brush);
            }
        }
    }
}
