package org.narutoshinobinations.mod;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** Bounds light work while consuming a section's block changes on the client thread. */
public final class BoundedLightUpdates {
    private BoundedLightUpdates() {}
    public static <P,S> void apply(Consumer<BiConsumer<P,S>> changes,BiConsumer<P,S> update,Runnable drain) {
        int[] pending={0};
        try {
            changes.accept((position,state)->{
                update.accept(position,state);
                if(++pending[0]>=512) {
                    drain.run();
                    pending[0]=0;
                }
            });
        } finally {
            if(pending[0]>0) drain.run();
        }
    }
}
