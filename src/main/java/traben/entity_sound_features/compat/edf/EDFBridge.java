package traben.entity_sound_features.compat.edf;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import traben.entity_data_features.api.EDFApi;
import traben.entity_data_features.api.EDFFeature;
import traben.entity_sound_features.ESF;
import traben.entity_sound_features.ESFSoundContext;

import java.util.EnumSet;
import java.util.Set;

/**
 * The only ESF class that references Entity Data Features, only ever loaded through {@link ESFDataSync} after EDF
 * was found.
 */
final class EDFBridge {

    private EDFBridge() {
    }

    /**
     * Requests sound sources for the sound events ESF varies, or for every sound while the announce mode logs them
     * all. Requests nothing if ESF varies no sound.
     *
     * @return false if EDF isn't ready yet, try again later
     */
    static boolean updateRequests() {
        // EDF may initialize after ESF, until it is ready requests would be dropped
        if (!EDFApi.isReady()) return false;
        Set<String> sounds = ESF.config().getConfig().announceCompatibleSounds.all()
                ? Set.of("*")
                : ESFSoundContext.knownESFSoundIds();
        var edf = EDFApi.get();
        edf.setSoundSourceSubscriptions(ESF.MOD_ID, sounds);
        edf.requestFeatures(ESF.MOD_ID, sounds.isEmpty() ? Set.of() : EnumSet.of(EDFFeature.SOUND_SOURCES));
        return true;
    }

    @Nullable
    static Entity getSoundSource(Level level, long seed) {
        Integer id = EDFApi.get().getSoundSourceEntityId(seed);
        return id == null ? null : level.getEntity(id);
    }
}
