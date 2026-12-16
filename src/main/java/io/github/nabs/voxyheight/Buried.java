package io.github.nabs.voxyheight;

import me.cortex.voxy.common.world.WorldSection;
import me.cortex.voxy.common.world.other.Mapper;

public final class Buried {
    public interface Neighbors {
        WorldSection get(int x,int y,int z);
        default void release(WorldSection section) { section.release(); }
    }
    public static boolean enclosed(WorldSection s,int stone,Neighbors neighbors) {
        long[] data=s._unsafeGetRawDataArray();
        long value=data[0];
        if (Mapper.isAir(value) || !java.util.Arrays.equals(data,0,data.length-1,data,1,data.length)
                || Mapper.getBlockId(value)!=stone) return false;
        for (int axis=0;axis<3;axis++) for(int d=-1;d<=1;d+=2) {
            WorldSection other=neighbors.get(s.x+(axis==0?d:0),s.y+(axis==1?d:0),s.z+(axis==2?d:0));
            if (other==null) return false;
            try {
                int edge=d>0?0:31;
                long[] face=other._unsafeGetRawDataArray();
                for(int a=0;a<32;a++) for(int b=0;b<32;b++) {
                    int index=WorldSection.getIndex(axis==0?edge:a,axis==1?edge:axis==0?a:b,axis==2?edge:b);
                    if (face[index]!=value) return false;
                }
            } finally { neighbors.release(other); }
        }
        return true;
    }
}
