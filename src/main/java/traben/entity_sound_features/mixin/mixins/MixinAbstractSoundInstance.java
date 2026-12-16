package traben.entity_sound_features.mixin.mixins;

import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.EntityBoundSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import traben.entity_sound_features.ESF;
import traben.entity_sound_features.ESFSoundContext;
import traben.entity_texture_features.features.state.ETFEntityRenderState;

/**
 * Carries the sound's source to the moment its variant is chosen ({@code resolve}), which is not always inside
 * {@code ClientLevel.playSound}:
 * <ul>
 *     <li>entity bound sounds (e.g. {@code ClientboundSoundEntityPacket}) never go through
 *     {@code ClientLevel.playSound}, but know their entity</li>
 *     <li>sounds delayed by distance are resolved later, after {@code ClientLevel.playSound} cleared the source</li>
 * </ul>
 */
@Mixin(AbstractSoundInstance.class)
public abstract class MixinAbstractSoundInstance {

    //#if MC >= 26.1
    //$$ @Shadow @Final protected net.minecraft.resources.Identifier identifier;
    //#else
    @Shadow @Final protected net.minecraft.resources.ResourceLocation location;
    //#endif

    /** the source found by ClientLevel.playSound when this instance was made, if any */
    @Unique private ETFEntityRenderState esf$source = null;
    @Unique private ETFEntityRenderState esf$previousSource = null;
    @Unique private boolean esf$restoreSource = false;

    @Inject(method = "<init>*", at = @At(value = "TAIL"))
    private void esf$captureSource(final CallbackInfo ci) {
        esf$source = ESFSoundContext.entitySource;
    }

    //#if MC >= 26.4
    //$$ @Inject(method = "resolveAndSelectSound", at = @At(value = "HEAD"))
    //#else
    @Inject(method = "resolve", at = @At(value = "HEAD"))
    //#endif
    private void esf$applySource(final SoundManager soundManager, final CallbackInfoReturnable<?> cir) {
        esf$restoreSource = false;
        ETFEntityRenderState source = esf$source;
        if (source == null && (Object) this instanceof EntityBoundSoundInstance bound) {
            source = ESFSoundContext.sourceForKnownEntity(((EntityBoundSoundInstanceAccessor) bound).esf$getEntity(),
                    //#if MC >= 26.1
                    //$$ identifier
                    //#else
                    location
                    //#endif
            );
            if (source != null && ESF.config().getConfig().announceCompatibleSounds.all()) {
                ESF.log("entity bound sound played by: " + source.entityType());
            }
        }
        if (source != null && source != ESFSoundContext.entitySource) {
            esf$previousSource = ESFSoundContext.entitySource;
            ESFSoundContext.entitySource = source;
            esf$restoreSource = true;
        }
    }

    //#if MC >= 26.4
    //$$ @Inject(method = "resolveAndSelectSound", at = @At(value = "RETURN"))
    //#else
    @Inject(method = "resolve", at = @At(value = "RETURN"))
    //#endif
    private void esf$restoreSource(final SoundManager soundManager, final CallbackInfoReturnable<?> cir) {
        if (esf$restoreSource) {
            ESFSoundContext.entitySource = esf$previousSource;
            esf$previousSource = null;
            esf$restoreSource = false;
        }
        esf$source = null; // resolved once, no need to keep the entity alive
    }
}
