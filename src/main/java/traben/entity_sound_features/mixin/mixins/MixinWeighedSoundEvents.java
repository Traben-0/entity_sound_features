package traben.entity_sound_features.mixin.mixins;

import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.util.RandomSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import traben.entity_sound_features.ESF;
import traben.entity_sound_features.ESFConfig;
import traben.entity_sound_features.ESFSoundContext;
import traben.entity_sound_features.ESFVariantSupplier;

@Mixin(WeighedSoundEvents.class)
public abstract class MixinWeighedSoundEvents
        //#if MC >= 26.4
        //$$ implements traben.entity_sound_features.ESFWeighedSoundEventsHolder
        //#endif
{


    @Unique
    private ESFVariantSupplier esf$variator = null;

    //#if MC >= 26.1
    //$$ @Unique private net.minecraft.resources.Identifier esf$resourceLocation = null;
    //#else
    @Unique private net.minecraft.resources.ResourceLocation esf$resourceLocation = null;
    //#endif



    //#if MC >= 26.4
    //$$ // 26.4 removed the location from the constructor, it is now set from SoundManager.Preparations#handleRegistration
    //$$ @Override
    //$$ public void esf$initLocation(final net.minecraft.resources.Identifier resourceLocation) {
    //$$     if (esf$resourceLocation != null) return; // handleRegistration can run multiple times per event
    //$$     esf$resourceLocation = resourceLocation;
    //$$     esf$variator = ESFVariantSupplier.getOrNull(resourceLocation);
    //$$ }
    //#else
    @Inject(method = "<init>", at = @At(value = "TAIL"))
    private void esf$init(
            //#if MC >= 26.1
            //$$ net.minecraft.resources.Identifier resourceLocation,
            //#else
            net.minecraft.resources.ResourceLocation resourceLocation,
            //#endif
                          final String string, final CallbackInfo ci) {
        esf$resourceLocation = resourceLocation;
        esf$variator = ESFVariantSupplier.getOrNull(resourceLocation);
//        if (esf$variator != null) ESFSoundContext.registerVariantSupplier(esf$variator);
    }
    //#endif


    @Inject(method = "getSound(Lnet/minecraft/util/RandomSource;)Lnet/minecraft/client/resources/sounds/Sound;", at = @At(value = "RETURN"), cancellable = true)
    private void esf$soundModify(final RandomSource randomSource, final CallbackInfoReturnable<Sound> cir) {
        if (esf$variator != null) {

            boolean announce = ESF.config().getConfig().announceCompatibleSounds != ESFConfig.AnnounceMode.NONE;
            if (announce) ESFSoundContext.announceSound(esf$resourceLocation, true);

            Sound sound = esf$variator.getSoundVariantOrNull();
            if (sound != null) {
                if (announce) ESF.log("Sound modified to: " + sound.getLocation());
                cir.setReturnValue(sound);
            }else{
                if (announce) ESF.log("Sound not modified: " + (cir.getReturnValue() == null ? "null" : cir.getReturnValue().getLocation()));
            }
        } else if (ESF.config().getConfig().announceCompatibleSounds != ESFConfig.AnnounceMode.NONE) {
            ESFSoundContext.announceSound(esf$resourceLocation, false);
        }
    }


}
