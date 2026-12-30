package net.ellivers.pettable.client;

import net.ellivers.pettable.config.ModConfig;
import net.ellivers.pettable.mixin.InGameHudAccessor;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.ellivers.pettable.PetPayload;
import net.ellivers.pettable.Pettable;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.*;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.passive.PufferfishEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import org.lwjgl.glfw.GLFW;

import java.util.Random;

import static net.ellivers.pettable.Pettable.*;


public class PettableClient implements ClientModInitializer {
    private static KeyBinding keyBinding;
    private int petCooldown;

    @Override
    public void onInitializeClient() {
        keyBinding = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key." + MOD_ID + ".pet",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_Y,
                "key.categories." + MOD_ID
        ));

        ClientPlayNetworking.registerGlobalReceiver(PetPayload.ID, (reply,context) -> {
            var client = context.client();
            if (client.world == null) return;
            var target = client.world.getEntityById(reply.target());
            var actor = client.world.getEntityById(reply.actor());
            if (actor instanceof PlayerEntity petter) {
                petter.swingHand(petter.getActiveHand());
                if (reply.healed()) {
                    pettingEffects(client.world, petter);
                    if (petter == client.player)
                        ((InGameHudAccessor)client.inGameHud).setHeartJumpEndTick(client.inGameHud.getTicks()+10);
                }
            }
            if (target != null && shouldShowEffects(target)) pettingEffects(client.world, target);
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (petCooldown > 0) petCooldown--;
            else if (keyBinding.isPressed() && client.player != null) {
                client.execute(this::attemptPet);
            }
        });
    }

    private boolean shouldShowEffects(Entity entity) {
        return !(entity instanceof PufferfishEntity && ((PufferfishEntity) entity).getPuffState() > 0);
    }

    private void attemptPet() {
        MinecraftClient client = MinecraftClient.getInstance();
        HitResult hit = client.crosshairTarget;

        if (hit != null && hit.getType().equals(HitResult.Type.ENTITY)) {
            Entity entity = ((EntityHitResult) hit).getEntity();
            PlayerEntity playerEntity = client.player;
            assert playerEntity != null;
            if (client.currentScreen == null && client.isWindowFocused() && Pettable.eligible(playerEntity, entity)
                    && ClientPlayNetworking.canSend(PetPayload.ID)) {
                petCooldown = Math.max(1,ModConfig.petting_cooldown);
                ClientPlayNetworking.send(new PetPayload(playerEntity.getId(),entity.getId(),false));
            }
        }
    }

    private final Random petRandom = new Random();
    private void pettingEffects(World world, Entity entity) {
        if (entity instanceof SlimeEntity) {
            int i = ((SlimeEntity) entity).getSize();

            if (!entity.isInvisible()) for(int j = 0; j < i * 8; ++j) {
                float f = petRandom.nextFloat() * 6.2831855F;
                float g = petRandom.nextFloat() * 0.5F + 0.5F;
                float h = MathHelper.sin(f) * (float)i * 0.5F * g;
                float k = MathHelper.cos(f) * (float)i * 0.5F * g;
                world.addParticle(ParticleTypes.ITEM_SLIME, entity.getX() + (double)h, entity.getY(), entity.getZ() + (double)k, 0.0D, 0.0D, 0.0D);
            }

            ((SlimeEntity) entity).targetStretch = -0.5F;
        }
        double d = petRandom.nextGaussian() * 0.02D;
        double e = petRandom.nextGaussian() * 0.02D;
        double f = petRandom.nextGaussian() * 0.02D;
        for (int k = 0; k < 3; ++k)
            world.addParticle(ParticleTypes.HEART, entity.getParticleX(1.0D), entity instanceof PlayerEntity ? entity.getY() + 0.5D : entity.getEyeY(), entity.getParticleZ(1.0D), d, e, f);
    }
}
