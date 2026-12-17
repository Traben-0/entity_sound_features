package traben.entity_sound_features.mixin.mixins;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.entity.LevelEntityGetter;
import net.minecraft.world.level.storage.WritableLevelData;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import traben.entity_sound_features.ESF;
import traben.entity_sound_features.ESFSoundContext;
import traben.entity_sound_features.compat.edf.ESFDataSync;

import java.util.function.Supplier;

@Mixin(ClientLevel.class)
public abstract class MixinClientLevel extends Level {




    @Shadow protected abstract @NotNull LevelEntityGetter<Entity> getEntities();

    //#if MC < 12102
    //$$ protected MixinClientLevel(final WritableLevelData writableLevelData, final ResourceKey<Level> resourceKey, final RegistryAccess registryAccess, final Holder<DimensionType> holder, final Supplier<ProfilerFiller> supplier, final boolean bl, final boolean bl2, final long l, final int i) {
    //$$     super(writableLevelData, resourceKey, registryAccess, holder, supplier, bl, bl2, l, i);
    //$$ }
    //#elseif MC >= 26.4
    //$$ protected MixinClientLevel(final WritableLevelData writableLevelData, final ResourceKey<Level> resourceKey, final RegistryAccess registryAccess, final Holder<DimensionType> holder, final boolean bl, final int i) {
    //$$     super(writableLevelData, resourceKey, registryAccess, holder, bl, i);
    //$$ }
    //#else
    protected MixinClientLevel(final WritableLevelData writableLevelData, final ResourceKey<Level> resourceKey, final RegistryAccess registryAccess, final Holder<DimensionType> holder, final boolean bl, final boolean bl2, final long l, final int i) {
        super(writableLevelData, resourceKey, registryAccess, holder, bl, bl2, l, i);
    }
    //#endif


    @Inject(method = "playSound", at = @At(value = "HEAD"))
    private void esf$discoverEntity(final double x, final double y, final double z, final SoundEvent soundEvent,
                                    final SoundSource soundSource, final float g, final float h, final boolean bl,
                                    final long l, final CallbackInfo ci) {
        ESFSoundContext.entitySource = null;
        ESFSoundContext.wasServerSourcedEntity = false;
        //#if MC >= 1.21.2
        var sound = soundEvent.location();
        //#else
        //$$ var sound = soundEvent.getLocation();
        //#endif
        // with EDF on the server, the server says which entity played it, for the sounds ESF asked about
        Entity serverSource = ESFDataSync.getSoundSource(this, l);
        if (serverSource != null) {
            ESFSoundContext.entitySource = ESFSoundContext.sourceForKnownEntity(serverSource, sound);
            ESFSoundContext.wasServerSourcedEntity = true;
        } else if (ESFSoundContext.shouldCaptureEntity(sound)) {
            ESFSoundContext.searchForEntity(getEntities().getAll(), x, y, z);
            if (ESFSoundContext.entitySource == null) {
                ESFSoundContext.searchForBlockEntity(this, x, y, z);
            }
        }
        if (ESF.config().getConfig().announceCompatibleSounds.all() && ESFSoundContext.entitySource != null) {
            ESF.log((serverSource != null ? "server says entity at " : "found entity at ") + ESFSoundContext.entitySource.blockPos().toShortString() + ", for sound at " + x + ", " + y + ", " + z);
        }
    }

    @Inject(method = "playSound", at = @At(value = "TAIL"))
    private void esf$clearEntity(final CallbackInfo ci) {
        ESFSoundContext.entitySource = null;
    }
}
