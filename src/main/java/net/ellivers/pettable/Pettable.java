package net.ellivers.pettable;

import net.ellivers.pettable.api.PettableAPI;
import net.ellivers.pettable.api.SoundEventArgs;
import eu.midnightdust.lib.config.MidnightConfig;
import net.ellivers.pettable.config.ModConfig;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.entity.mob.*;
import net.minecraft.entity.passive.PassiveEntity;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.SlimeEntity;
import net.minecraft.entity.passive.PufferfishEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.PlayerEntity;

import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Random;
import java.util.UUID;

public class Pettable implements ModInitializer {

	public static final String MOD_ID = "pettable";
	public static final Logger LOGGGER = LoggerFactory.getLogger("Pettable");

	// pettable even if the entity type otherwise wouldn't be allowed
	public static final TagKey<EntityType<?>> PETTABLE_ANYWAY = TagKey.of(RegistryKeys.ENTITY_TYPE, Identifier.of(MOD_ID, "pettable_anyway"));
	// not pettable
	public static final TagKey<EntityType<?>> NOT_PETTABLE = TagKey.of(RegistryKeys.ENTITY_TYPE, Identifier.of(MOD_ID, "not_pettable"));
	// only pettable as babies
	public static final TagKey<EntityType<?>> NOT_PETTABLE_ADULT = TagKey.of(RegistryKeys.ENTITY_TYPE, Identifier.of(MOD_ID, "not_pettable_adult"));


	private static final HashMap<EntityType<?>, SoundEventArgs> SoundExceptions = new HashMap<>();

	public static HashMap<EntityType<?>, SoundEventArgs> getSoundExceptions() {
		return SoundExceptions;
	}

	static {
		SoundExceptions.put(EntityType.SNIFFER, new SoundEventArgs(SoundEvents.ENTITY_SNIFFER_HAPPY, 1.0F, 1.0F));
	}

	

	private final Random petRandom = new Random();
	@Override
	public void onInitialize() {
		FabricLoader.getInstance().getEntrypointContainers("pettable", PettableAPI.class).forEach(entrypoint -> {
			ModMetadata metadata = entrypoint.getProvider().getMetadata();
			String modId = metadata.getId();
			try {
				PettableAPI entry = entrypoint.getEntrypoint();
				SoundExceptions.putAll(entry.getSoundExceptions());
			}
			catch (Throwable e) {
				LOGGGER.error("Mod \"" + modId + "\" has errors in its API usage!", e);
			}
		});

		MidnightConfig.init(MOD_ID, ModConfig.class);

		PayloadTypeRegistry.playC2S().register(PetPayload.ID, PetPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(PetPayload.ID, PetPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(PetPayload.ID, (request, context) -> {
            var player = context.player();
            var target = player.getWorld().getEntityById(request.target());
            if (target != null) pet(player, target);
        });
    }

    private final java.util.Map<PlayerEntity,Long> nextPet = new java.util.WeakHashMap<>();

    public static boolean eligible(PlayerEntity player, Entity target) {
        var type = target.getType();
        if (target == player || !target.isAlive() || !player.isAlive() || player.isSpectator()
                || !player.getMainHandStack().isEmpty() || !player.getStackInHand(player.getActiveHand()).isEmpty()
                || type.isIn(NOT_PETTABLE) || (target instanceof PlayerEntity && !ModConfig.pet_players)
                || (target instanceof Angerable angry && angry.hasAngerTime())) return false;
        if (type.isIn(PETTABLE_ANYWAY)) return true;
        if (type.isIn(NOT_PETTABLE_ADULT) && target instanceof MobEntity mob && !mob.isBaby()) return false;
        return target instanceof PassiveEntity || target instanceof AmbientEntity || target instanceof PlayerEntity
            || target instanceof WaterCreatureEntity || (target instanceof SlimeEntity slime
            && !(slime instanceof MagmaCubeEntity) && slime.isSmall());
    }

    public boolean pet(ServerPlayerEntity player, Entity entity) {
        var world = player.getServerWorld();
        long now = world.getTime();
        if (entity.getWorld() != world || !eligible(player, entity) || !player.canInteractWithEntity(entity, 0.5)
                || !player.canSee(entity) || nextPet.getOrDefault(player, 0L) > now) return false;
        nextPet.put(player, now + Math.max(1,ModConfig.petting_cooldown));
        boolean healed = false;
        if (entity instanceof SlimeEntity) {
					int i = ((SlimeEntity) entity).getSize();
					if (!entity.isSilent()) entity.playSound(SoundEvents.ENTITY_SLIME_SQUISH_SMALL, 0.4F * (float)i, ((petRandom.nextFloat() - petRandom.nextFloat()) * 0.2F + 1.0F) / 0.8F);
				}

				if (entity instanceof MobEntity && !entity.isSilent()) {
					((MobEntity) entity).ambientSoundChance = -((MobEntity) entity).getMinAmbientSoundDelay();
					SoundEventArgs exception = getSoundExceptions().get(entity.getType());
					if (exception == null) {
						((MobEntity) entity).playAmbientSound();
					}
					else entity.playSound(exception.soundEvent, exception.volume, exception.pitch);
				}

				if (ModConfig.heal_owner && entity instanceof TameableEntity && ((TameableEntity) entity).isOwner(player)) {
					((TameableEntity) entity).heal(2);
					player.heal(2);

					healed = true;
                }
        if (entity instanceof PufferfishEntity fish && fish.getPuffState() > 0) fish.onPlayerCollision(player);
        var reply = new PetPayload(player.getId(), entity.getId(), healed);
        var recipients = new java.util.HashSet<>(PlayerLookup.tracking(entity));
        recipients.add(player);
        if (entity instanceof ServerPlayerEntity target) recipients.add(target);
        for (var viewer : recipients)
            if (ServerPlayNetworking.canSend(viewer, PetPayload.ID)) ServerPlayNetworking.send(viewer, reply);
        return true;
    }
}
