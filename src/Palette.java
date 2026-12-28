package app.isol.dump;

import android.graphics.Color;

// Stable preference keys let the display order and translated names change independently.
final class Palette {
    static final Palette[] ALL={
        new Palette("red","레드",0xffb51232,0xffff9694,0xffcc1535,0xff970922,0xffdc102c,0xffff624f),
        new Palette("orange","오렌지",0xff9c4004,0xffffb37b,0xffb34804,0xff893306,0xffbf5008,0xffffad49),
        new Palette("green","그린",0xff18643e,0xff84e1a7,0xff187546,0xff0b512f,0xff168451,0xff89cd7a),
        new Palette("teal","민트",0xff006761,0xff68dcd1,0xff00746e,0xff064d54,0xff00827b,0xff42d8ba),
        new Palette("blue","블루",0xff104ecd,0xff92caff,0xff154fe7,0xff092ba3,0xff104ce4,0xff4795ff),
        new Palette("violet","퍼플",0xff6231bd,0xffc6adff,0xff6c3bcb,0xff431990,0xff763edc,0xffbf8aff),
        new Palette("pink","핑크",0xffa61e64,0xffffa0cc,0xffbc226c,0xff871453,0xffce2877,0xffff81ba),
        new Palette("graphite","그래파이트",0xff3e4858,0xffd2dbe9,0xff465366,0xff26303f,0xff4d5b70,0xff9baabc)
    };
    final String key,name;
    final int light,dark,fill,deep,mid,bright;
    Palette(String id,String label,int ink,int glow,int solid,int start,int center,int end){
        key=id;name=label;light=ink;dark=glow;fill=solid;deep=start;mid=center;bright=end;
    }
    static Palette current(android.content.Context context){
        // Same file as MainActivity.getPreferences(0), also available to the receiver.
        return get(context.getSharedPreferences("MainActivity",0).getString("palette","red"));
    }
    static Palette get(String key){
        for(Palette p:ALL)if(p.key.equals(key))return p;
        return ALL[0];
    }
    int accent(boolean night){return night?dark:light;}
    int solid(boolean night){return this==ALL[0]&&night?0xffca1e38:fill;}
    static int blend(int from,int to,float t){
        return Color.rgb(Math.round(Color.red(from)*(1-t)+Color.red(to)*t),
            Math.round(Color.green(from)*(1-t)+Color.green(to)*t),
            Math.round(Color.blue(from)*(1-t)+Color.blue(to)*t));
    }
    static int alpha(int rgb,int a){return (rgb&0xffffff)|(a<<24);}
    int[] wave(boolean night){
        if(this==ALL[0]&&night)return new int[]{0xef77091f,0xeac3132d,0xeaff604b};
        return night?new int[]{alpha(deep,236),alpha(mid,223),alpha(bright,230)}
                    :new int[]{deep,mid,alpha(bright,250)};
    }
    // Keep neutral glass surfaces neutral, tint only their original colored component.
    int tint(int original){
        if(this==ALL[0])return original;
        int r=Color.red(original),g=Color.green(original),b=Color.blue(original);
        int lo=Math.min(r,Math.min(g,b)),hi=Math.max(r,Math.max(g,b));
        if(lo==hi)return original;
        int hue=hi>188?bright:mid;
        int min=Math.min(Color.red(hue),Math.min(Color.green(hue),Color.blue(hue)));
        int max=Math.max(Color.red(hue),Math.max(Color.green(hue),Color.blue(hue)));
        float scale=(hi-lo)/(float)Math.max(max-min,96);
        return Color.argb(Color.alpha(original),lo+Math.round((Color.red(hue)-min)*scale),
            lo+Math.round((Color.green(hue)-min)*scale),lo+Math.round((Color.blue(hue)-min)*scale));
    }
}
