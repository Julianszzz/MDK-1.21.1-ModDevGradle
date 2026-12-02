package com.example.tribunal;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

public class MuerteListener {
    private static Component dato(String t) {
        return Component.literal("Causa de la muerte: " + t);
    }

    private static final Component INDETERMINADA = dato("Indeterminada");

    @SubscribeEvent
    public void onDeath(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        MinecraftServer server = p.getServer();
        Component causa = causa(e.getSource());

        Tribunal.anunciar(server,
                Component.literal("Se ha encontrado el cuerpo de un individuo."),
                Component.literal("Tras una breve investigación, se ha identificado a: ")
                        .append(Component.literal("Desconocido").withStyle(ChatFormatting.GOLD))
                        .append("."),
                Tribunal.SEP,
                causa.copy().withStyle(ChatFormatting.ITALIC));
    }

    private Component causa(DamageSource s) {
        Entity atacante = s.getEntity();
        if (atacante instanceof Player
                || (atacante instanceof TamableAnimal t && t.getOwner() instanceof Player))
            return INDETERMINADA;
        if (atacante != null) return pista(atacante);
        return switch (s.getMsgId()) {
            case "fall" -> dato("Caída desde gran altura");
            case "lava" -> dato("Incinerado en lava");
            case "drown" -> dato("Ahogamiento");
            case "inFire", "onFire" -> dato("Quemaduras");
            default -> INDETERMINADA;
        };
    }

    private Component pista(Entity mob) {
        String id = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString();
        String texto = switch (id) {
            case "minecraft:skeleton", "minecraft:stray" ->
                    "Las flechas en el cuerpo suponen que lo hizo un esqueleto";
            case "minecraft:zombie" ->
                    "Las marcas de golpes sugieren que fue obra de un zombi";
            case "minecraft:creeper" ->
                    "Los restos de una explosión sugieren que fue un creeper";
            case "minecraft:spider", "minecraft:cave_spider" ->
                    "Las mordeduras sugieren que fue una araña";
            default -> null;
        };
        if (texto != null) return Component.literal(texto);
        return Component.literal("Las heridas sugieren que fue obra de ")
                .append(mob.getType().getDescription());
    }
}