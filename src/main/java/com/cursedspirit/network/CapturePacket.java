package com.cursedspirit.network;

import com.cursedspirit.registry.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;

import java.util.List;
import java.util.function.Supplier;

public class CapturePacket {
    public CapturePacket() {}

    public static void encode(CapturePacket msg, FriendlyByteBuf buf) {}
    public static CapturePacket decode(FriendlyByteBuf buf) { return new CapturePacket(); }

    public static void handle(CapturePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;

            // 1. 获取玩家视线前方的实体（10格距离）
            Vec3 eyePos = player.getEyePosition();
            Vec3 viewVec = player.getViewVector(1.0F);
            Vec3 targetPos = eyePos.add(viewVec.x * 10, viewVec.y * 10, viewVec.z * 10);
            AABB area = new AABB(eyePos, targetPos).inflate(1.0D);
            List<Entity> entities = player.level().getEntities(player, area);
            
            Entity target = null;
            double closestDist = 10.0D;
            for (Entity e : entities) {
                if (e instanceof LivingEntity && !(e instanceof Player) && e.isPickable()) {
                    double dist = e.distanceToSqr(eyePos);
                    if (dist < closestDist) {
                        closestDist = dist;
                        target = e;
                    }
                }
            }

            // 2. 判断是否是生物并计算概率
            if (target instanceof LivingEntity living) {
                double hpRatio = living.getHealth() / living.getMaxHealth();
                
                // 如果血量大于 50%，无法捕捉
                if (hpRatio > 0.5D) {
                    player.displayClientMessage(Component.literal("§c目标生命值过高，请先将其打残！"), true);
                    return;
                }

                // 计算概率：基础概率 = (1 - 血量百分比) * 100
                double baseChance = (1.0D - hpRatio) * 100.0D;
                // 体型惩罚：最大生命值越高，惩罚越大（每 1 点最大生命值降低 0.5% 概率）
                double maxHpPenalty = living.getMaxHealth() * 0.5D;
                
                // 最终概率，限制在 1% - 99% 之间
                double finalChance = baseChance - maxHpPenalty;
                if (finalChance < 1.0D) finalChance = 1.0D;
                if (finalChance > 99.0D) finalChance = 99.0D;

                // 掷骰子（0-100的随机数）
                double roll = player.level().random.nextDouble() * 100.0D;
                boolean success = roll <= finalChance;

                if (success) {
                    // 成功：生成能量球
                    ItemStack ball = new ItemStack(ModItems.ENERGY_BALL.get());
                    CompoundTag tag = ball.getOrCreateTag();
                    
                    // 把生物保存进NBT
                    CompoundTag entityData = new CompoundTag();
                    living.saveWithoutId(entityData);
                    entityData.putString("id", net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(living.getType()).toString());
                    tag.put("EntityData", entityData);
                    
                    tag.putString("DisplayName", living.getDisplayName().getString());
                    tag.putFloat("Health", living.getHealth());
                    tag.putFloat("MaxHealth", living.getMaxHealth());

                    // 丢给玩家
                    player.addItem(ball);
                    living.discard(); // 移除原生物
                    
                    // 提示与音效
                    player.displayClientMessage(Component.literal("§a捕捉成功！"), true);
                    player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 1.0F);
                } else {
                    // 失败：提示概率并播放村民摇头音效
                    player.displayClientMessage(Component.literal("§c捕捉失败！本次捕捉概率为 " + String.format("%.1f", finalChance) + "%"), true);
                    player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 1.0F, 1.0F);
                }
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
