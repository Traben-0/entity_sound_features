package traben.entity_sound_features;

import net.minecraft.client.Minecraft;
//#if MC >= 12102
import net.minecraft.client.renderer.entity.state.EntityRenderState;
//#endif
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import traben.entity_sound_features.compat.edf.ESFDataSync;
import traben.entity_texture_features.ETF;
import traben.entity_texture_features.features.state.ETFEntityRenderState;
import traben.entity_texture_features.utils.ETFEntity;
import traben.entity_texture_features.utils.ETFLruCache;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class ESFSoundContext {

    //TODO if i ever make an ESF state override, for the ETF states, move this there
    public static boolean wasServerSourcedEntity = false;

    //#if MC >= 26.1
    //$$ private static final Set<net.minecraft.resources.Identifier> announcedSounds = new HashSet<>();
    //$$ private static final Set<net.minecraft.resources.Identifier> knownESFSounds = ConcurrentHashMap.newKeySet();
    //$$ public static void addKnownESFSound(net.minecraft.resources.Identifier sound){
    //$$     if (knownESFSounds.add(sound)) ESFDataSync.markDirty();
    //$$ }
    //$$ public static boolean shouldCaptureEntity(net.minecraft.resources.Identifier sound){
    //$$     if(ESF.config().getConfig().announceCompatibleSounds.all()) return true;
    //$$     return knownESFSounds.contains(sound);
    //$$ }
    //#else
    private static final Set<net.minecraft.resources.ResourceLocation> announcedSounds = new HashSet<>();
    // filled while sounds load, off the main thread
    private static final Set<net.minecraft.resources.ResourceLocation> knownESFSounds = ConcurrentHashMap.newKeySet();
    public static void addKnownESFSound(net.minecraft.resources.ResourceLocation sound){
        if (knownESFSounds.add(sound)) ESFDataSync.markDirty();
    }
    public static boolean shouldCaptureEntity(net.minecraft.resources.ResourceLocation sound){
        if(ESF.config().getConfig().announceCompatibleSounds.all()) return true;
        return knownESFSounds.contains(sound);
    }
    //#endif

    /**
     * @return the ids of the sound events ESF has properties for, e.g. "minecraft:entity.cow.ambient"
     */
    public static Set<String> knownESFSoundIds() {
        Set<String> ids = new HashSet<>();
        for (var sound : knownESFSounds) ids.add(sound.toString());
        return ids;
    }

    public static @Nullable ETFEntityRenderState entitySource = null;

    public static void setSource(ETFEntity entity) {
        entitySource = makeSource(entity);
    }

    private static ETFEntityRenderState makeSource(ETFEntity entity) {
        var source = ETFEntityRenderState.forEntity(entity);
        //#if MC >= 12102
        source.setVanillaState(new EntityRenderState()); // just to be safe //todo actually build a real state from the renderer
        //#endif
        return source;
    }

    /**
     * The sound source for a sound whose entity is already known, e.g. an entity bound sound, or null if ESF should
     * not vary it.
     */
    public static @Nullable ETFEntityRenderState sourceForKnownEntity(@Nullable Entity entity,
            //#if MC >= 26.1
            //$$ net.minecraft.resources.Identifier sound
            //#else
            net.minecraft.resources.ResourceLocation sound
            //#endif
    ) {
        if (sound == null || !shouldCaptureEntity(sound)) return null;
        if (ESF.config().getConfig().entitySearchMode == ESFConfig.EntitySearchMode.CLIENT) {
            entity = Minecraft.getInstance().player;
        }
        if (entity == null) return null;
        ETFEntity etfEntity = (ETFEntity) entity;
        if (!ESF.config().getConfig().isEntityAllowedToModifySounds(etfEntity)) return null;
        return makeSource(etfEntity);
    }

    public static void announceSound(
            //#if MC >= 26.1
            //$$ net.minecraft.resources.Identifier sound,
            //#else
            net.minecraft.resources.ResourceLocation sound,
            //#endif
                                     boolean wasESF) {
        if (entitySource == null || sound == null) return;

        switch (ESF.config().getConfig().announceCompatibleSounds) {
            case ESF -> {
                if (wasESF) announceWithEntity(sound, true);
            }
            case ALL -> announceWithEntity(sound, wasESF);
            case ALL_ONCE -> {
                if (!announcedSounds.contains(sound)) {
                    announceWithEntity(sound, wasESF);
                    announcedSounds.add(sound);
                }
            }
        }
    }

    private static void announceWithEntity(
                                            //#if MC >= 26.1
                                            //$$ net.minecraft.resources.Identifier sound,
                                            //#else
                                            net.minecraft.resources.ResourceLocation sound,
                                            //#endif
                                            boolean wasESF) {
        if (entitySource != null) ESF.log(
                (wasESF ? "Modifiable sound event with ESF properties: ": "Modifiable sound event: ") + sound +
                ", Played by: " + entitySource.entityType() +
                ", Found by: " + (wasServerSourcedEntity ? "Server (EDF)" : "Client (ESF)"));

        if (!wasESF) ESF.log("This sound event can be modified by ESF with a properties file at: assets/" + sound.getNamespace() + "/esf/" + sound.getPath().replaceAll("\\.", "/") + ".properties");
        wasServerSourcedEntity = false;
    }

    public static void resetContext() {
        ESF.log("Resetting sound context");
        announcedSounds.clear();
        lastRuleMet.clear();
        lastSuffix.clear();
        wasServerSourcedEntity = false;
    }

    public static final ETFLruCache.UUIDInteger lastRuleMet = new ETFLruCache.UUIDInteger();
    public static final ETFLruCache.UUIDInteger lastSuffix = new ETFLruCache.UUIDInteger();


    public static void searchForEntity(Iterable<Entity> entities, double x, double y, double z) {

        switch (ESF.config().getConfig().entitySearchMode) {
            case EXACT -> {
                for (Entity entity : entities) {
                    if (entity.getBoundingBox().contains(x, y, z)) {
                        ETFEntity etfEntity = (ETFEntity) entity;
                        if (ESF.config().getConfig().isEntityAllowedToModifySounds(etfEntity)) {
                            setSource(etfEntity);
                            break;
                        }
                    }
                }
            }
            case BLOCK -> {
                var start = new Vec3(x-0.5, y-0.5, z-0.5);
                var end = new Vec3(x+0.5, y+0.5, z+0.5);
                for (Entity entity : entities) {
                    if (entity.getBoundingBox().intersects(start,end)) {
                        ETFEntity etfEntity = (ETFEntity) entity;
                        if (ESF.config().getConfig().isEntityAllowedToModifySounds(etfEntity)) {
                            setSource(etfEntity);
                            break;
                        }
                    }
                }
            }
            case NEAREST -> {
                double distance = Double.MAX_VALUE;
                ETFEntity nearest = null;
                for (Entity entity : entities) {
                    ETFEntity etfEntity = (ETFEntity) entity;
                    if (ESF.config().getConfig().isEntityAllowedToModifySounds(etfEntity)) {
                        double d = entity.distanceToSqr(x, y, z);
                        if (d < distance) {
                            distance = d;
                            nearest = etfEntity;
                        }
                    }
                }
                setSource(nearest);
            }
            case CLIENT -> setSource((ETFEntity) Minecraft.getInstance().player);
        }
    }

    public static void searchForBlockEntity(Level level, double x, double y, double z) {
        if (level == null || ESF.config().getConfig().entitySearchMode == ESFConfig.EntitySearchMode.CLIENT) return;

        // containing() floors, a cast would truncate toward zero and pick the wrong block at negative coordinates
        var pos = BlockPos.containing(x, y, z);
        var state = level.getBlockState(pos);
        if (state.hasBlockEntity()) {
            var blockEntity = level.getBlockEntity(pos);
            if (blockEntity instanceof ETFEntity etfEntity) {
                if (ESF.config().getConfig().isEntityAllowedToModifySounds(etfEntity)) {
                    setSource(etfEntity);
                }
            }
        }
    }

}
