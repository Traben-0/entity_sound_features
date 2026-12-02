package traben.entity_sound_features.mixin.mixins;

import net.minecraft.client.sounds.SoundManager;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

@Mixin(SoundManager.Preparations.class)
public abstract class MixinSoundManager$Preparations {
    //#if MC >= 26.1
    //$$ @Shadow public Map<net.minecraft.resources.Identifier, Resource> soundCache;
    //#else
    @Shadow public Map<net.minecraft.resources.ResourceLocation, Resource> soundCache;
    //#endif

    @Inject(method = "listResources", at = @At(value = "TAIL"))
    private void esf$addESFDirectorySounds(final ResourceManager resourceManager, final CallbackInfo ci) {
        this.soundCache.putAll(new FileToIdConverter("esf", ".ogg").listMatchingResources(resourceManager));
    }

    //#if MC >= 26.4
    //$$ @Shadow @org.spongepowered.asm.mixin.Final private Map<net.minecraft.resources.Identifier, net.minecraft.client.sounds.WeighedSoundEvents> registry;
    //$$
    //$$ // WeighedSoundEvents no longer knows its own location in 26.4, pass it in after registration
    //$$ @Inject(method = "handleRegistration", at = @At(value = "TAIL"))
    //$$ private void esf$setSoundEventLocation(final net.minecraft.resources.Identifier location,
    //$$                                         final net.minecraft.client.resources.sounds.SoundEventRegistration registration,
    //$$                                         final CallbackInfo ci) {
    //$$     if (this.registry.get(location) instanceof traben.entity_sound_features.ESFWeighedSoundEventsHolder holder) {
    //$$         holder.esf$initLocation(location);
    //$$     }
    //$$ }
    //#endif


}
