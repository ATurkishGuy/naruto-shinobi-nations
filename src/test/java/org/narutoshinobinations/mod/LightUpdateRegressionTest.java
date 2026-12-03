package org.narutoshinobinations.mod;

import java.util.ArrayDeque;
import java.util.concurrent.atomic.AtomicInteger;

public final class LightUpdateRegressionTest {
    public static void main(String[] args) {
        var queue=new ArrayDeque<Integer>();
        var applied=new AtomicInteger();
        var peak=new AtomicInteger();
        BoundedLightUpdates.<Integer,Integer>apply(consumer->{
            for(int i=0;i<10003;i++) consumer.accept(i,0);
        },(position,state)->{
            if(position!=applied.getAndIncrement()) throw new AssertionError("Block order changed");
            queue.add(position);
            peak.accumulateAndGet(queue.size(),Math::max);
        },queue::clear);
        if(peak.get()>512) throw new AssertionError("Lighting work accumulated for "+peak.get()+" blocks before draining");
        if(applied.get()!=10003 || !queue.isEmpty()) throw new AssertionError("Changes or final light work were lost");
        System.out.println("Bounded lighting regression passed; peak pending blocks="+peak.get());
    }
}
