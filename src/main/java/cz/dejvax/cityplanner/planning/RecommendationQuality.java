package cz.dejvax.cityplanner.planning;

import cz.dejvax.cityplanner.scan.*;
import java.util.BitSet;

/** Conservative screening and ranking, followed by full path/corridor validation in the optimizer. */
public final class RecommendationQuality {
    private RecommendationQuality() {}
    public static double corridor(Survey s,BitSet protectedCells,int from,int to,int radius) {
        int w=s.bounds.width(),d=s.bounds.depth();
        if(from<0||to<0||from>=s.bounds.size()||to>=s.bounds.size())return Double.NEGATIVE_INFINITY;
        double length=Math.hypot(from%w-to%w,from/w-to/w);
        if(length<2)return Double.NEGATIVE_INFINITY;
        int steps=(int)Math.ceil(length*2);double earth=0;
        if(Math.abs(s.heights[from]-s.heights[to])>length*.25)return Double.NEGATIVE_INFINITY;
        BitSet visited=new BitSet(s.bounds.size());
        for(int k=0;k<=steps;k++) {
            RoadNetwork.cancelled();double f=(double)k/steps;
            int x=(int)Math.round(from%w+(to%w-from%w)*f),z=(int)Math.round(from/w+(to/w-from/w)*f);
            double y=s.heights[from]+(s.heights[to]-s.heights[from])*f;
            for(int dz=-radius;dz<=radius;dz++)for(int dx=-radius;dx<=radius;dx++) {
                int nx=x+dx,nz=z+dz;if(nx<0||nz<0||nx>=w||nz>=d)return Double.NEGATIVE_INFINITY;
                int i=nz*w+nx;if(visited.get(i))continue;visited.set(i);
                Category c=s.category(i);
                if(!SiteConstraints.known(s,i)||protectedCells.get(i)||c==Category.BUILDING||c==Category.FOREST
                        ||c==Category.WATER||c==Category.FARMLAND||c==Category.FENCE||c==Category.HILL||c==Category.VALLEY)return Double.NEGATIVE_INFINITY;
                double delta=Math.abs(s.heights[i]-y);if(delta>2)return Double.NEGATIVE_INFINITY;earth+=delta;
            }
        }
        return 30-length*.35-earth*.2;
    }
    public static boolean overlaps(Survey s,int a,int b,int c,int d) {
        int w=s.bounds.width();
        double ax=a%w,az=a/w,bx=b%w,bz=b/w,cx=c%w,cz=c/w,dx=d%w,dz=d/w;
        // Nearby ends, reversed links, and collinear overlapping corridors are one recommendation.
        if(Math.hypot(ax-cx,az-cz)<8&&Math.hypot(bx-dx,bz-dz)<8
                ||Math.hypot(ax-dx,az-dz)<8&&Math.hypot(bx-cx,bz-cz)<8)return true;
        double ux=bx-ax,uz=bz-az,vx=dx-cx,vz=dz-cz;
        double len=Math.hypot(ux,uz),other=Math.hypot(vx,vz);
        if(len==0||other==0)return Math.hypot(ax-cx,az-cz)<8;
        if(Math.abs(ux*vz-uz*vx)/(len*other)>.35)return false;
        if(Math.abs((cx-ax)*uz-(cz-az)*ux)/len>5)return false;
        double p=((cx-ax)*ux+(cz-az)*uz)/len,q=((dx-ax)*ux+(dz-az)*uz)/len;
        return Math.min(len,Math.max(p,q))-Math.max(0,Math.min(p,q))>Math.min(len,other)*.35;
    }
}
