package traben.entity_sound_features.compat.edf;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import traben.entity_sound_features.ESF;
import traben.entity_texture_features.ETF;

/**
 * ESF's side of the optional Entity Data Features (EDF) connection: with EDF on the server, the server tells the
 * client which entity played each sound ESF varies, instead of ESF guessing it from the sound's position.
 * <p>
 * This class never references EDF, it is safe to call whether or not EDF is installed. Every EDF reference lives in
 * {@link EDFBridge}, which is only class-loaded once EDF is confirmed present.
 */
public final class ESFDataSync {

    public static final String EDF_MOD_ID = "entity_data_features";

    private static Boolean present = null;
    /** true while the sound events ESF varies (or the announce mode) changed since EDF was last told */
    private static volatile boolean dirty = true;

    private ESFDataSync() {
    }

    private static boolean isEDFPresent() {
        if (present == null) {
            boolean found;
            try {
                found = ETF.isThisModLoaded(EDF_MOD_ID)
                        && Class.forName("traben.entity_data_features.api.EDFApi", false, ESFDataSync.class.getClassLoader()) != null;
            } catch (Throwable e) {
                found = false;
            }
            present = found;
        }
        return present;
    }

    /**
     * The sound events ESF varies, or the announce mode, changed: EDF is told on the next sound.
     */
    public static void markDirty() {
        dirty = true;
    }

    /**
     * Returns the entity the server says played the sound being handled right now, see
     * {@code EDFAccess.getSoundSourceEntityId}. Also tells EDF what ESF needs, if that changed.
     *
     * @param seed the sound's seed, as given by the sound packet
     * @return the entity, or null if unknown: then guess from the position as without EDF
     */
    @Nullable
    public static Entity getSoundSource(Level level, long seed) {
        if (!isEDFPresent()) return null;
        try {
            if (dirty && EDFBridge.updateRequests()) dirty = false;
            return EDFBridge.getSoundSource(level, seed);
        } catch (Throwable e) {
            present = false;
            ESF.logError("disabling the Entity Data Features connection after an error: " + e);
            return null;
        }
    }
}
