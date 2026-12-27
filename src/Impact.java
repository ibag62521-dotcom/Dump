package app.isol.dump;

// The resting top edge is a hard limit. Only the lower edge compresses at impact.
final class Impact {
    static float smooth(float t){
        t=Math.max(0,Math.min(1,t));
        return t*t*(3-2*t);
    }
    static float y(float t,float travel,float bounce){
        if(t<.46f){
            float u=1-t/.46f;
            return travel*u*(.2f+.8f*u);
        }
        if(t<.56f)return 0;
        if(t<.72f)return bounce*smooth((t-.56f)/.16f);
        if(t<.9f)return bounce*(1-smooth((t-.72f)/.18f));
        return 0;
    }
    static float compression(float t){
        if(t<.56f)return smooth((t-.46f)/.10f);
        if(t<.77f)return 1-smooth((t-.56f)/.21f);
        if(t<.91f)return .15f*smooth((t-.82f)/.09f);
        return .15f*(1-smooth((t-.91f)/.09f));
    }
}
