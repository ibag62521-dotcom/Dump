package app.isol.dump;

// All sheet transitions stay on one side of their destination.
final class Impact {
    static float smooth(float t){
        t=Math.max(0,Math.min(1,t));
        return t*t*(3-2*t);
    }
    static float remaining(float t,boolean opening){
        float u=1-Math.max(0,Math.min(1,t));
        return u*u*u*(opening?3-2*u:1);
    }
}
