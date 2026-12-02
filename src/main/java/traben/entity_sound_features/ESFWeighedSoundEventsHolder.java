package traben.entity_sound_features;

/**
 * Implemented by {@link net.minecraft.client.sounds.WeighedSoundEvents} via mixin.
 * <p>
 * From 26.4 WeighedSoundEvents no longer receives its sound event location in the constructor,
 * so the location is handed over from SoundManager.Preparations#handleRegistration instead.
 */
public interface ESFWeighedSoundEventsHolder {
    //#if MC >= 26.4
    //$$ void esf$initLocation(net.minecraft.resources.Identifier location);
    //#endif
}
