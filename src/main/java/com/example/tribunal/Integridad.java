package com.example.tribunal;


import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

public class Integridad {
    private static final int UMBRAL_GANANCIA = 2500;   // ítems ganados en 10 s
    private static final int STRIKES_PARA_ALERTA = 3;

    private static class Estado {
        int anterior = -1, ganancia = 0, strikes = 0;
    }

    private final Map<UUID, Estado> estados = new HashMap<>();
    private int ticks = 0;

    @SubscribeEvent
    public void tick(ServerTickEvent.Post e) {
        if (++ticks % 20 != 0) return;            // cada segundo
        boolean ventana = ticks % 200 == 0;        // cada 10 s
        MinecraftServer server = e.getServer();

        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.isCreative() || p.isSpectator() || p.hasPermissions(2)) {
                estados.remove(p.getUUID());
                continue;
            }
            Estado st = estados.computeIfAbsent(p.getUUID(), k -> new Estado());
            int total = contar(p);
            if (st.anterior >= 0 && total > st.anterior) st.ganancia += total - st.anterior;
            st.anterior = total;

            if (ventana) evaluar(server, p, st);
        }
    }

    private void evaluar(MinecraftServer server, ServerPlayer p, Estado st) {
        int ganancia = st.ganancia;
        st.ganancia = 0;
        if (ganancia > UMBRAL_GANANCIA) st.strikes++;
        else st.strikes = Math.max(0, st.strikes - 1);

        if (st.strikes >= STRIKES_PARA_ALERTA) {
            st.strikes = 0;
            alertar(server, p, ganancia);
        }
    }

    private void alertar(MinecraftServer server, ServerPlayer p, int ganancia) {
        registrar(p, ganancia);

        String nombre = p.getGameProfile().getName();
        String dim = p.level().dimension().location().toString();
        int x = p.getBlockX(), y = p.getBlockY(), z = p.getBlockZ();

        Component ir = Component.literal("[Ir]").withStyle(st -> st
                .withColor(ChatFormatting.AQUA)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND,
                        "/execute in " + dim + " run tp @s " + x + " " + y + " " + z))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                        Component.literal("Teletransportarte al sospechoso"))));

        Tribunal.avisarAdmins(server,
                Component.literal("")
                        .append(Component.literal("⚖ Aviso admin")
                                .withStyle(ChatFormatting.RED, ChatFormatting.BOLD))
                        .append(Component.literal(" - Sospechoso: ").withStyle(ChatFormatting.GRAY))
                        .append(Component.literal(nombre).withStyle(ChatFormatting.GOLD))
                        .append(Component.literal(" (+" + ganancia + " ítems en 10 s)")
                                .withStyle(ChatFormatting.GRAY)),
                Component.literal("Posición: " + x + ", " + y + ", " + z + " (" + dim + ") ")
                        .withStyle(ChatFormatting.GRAY)
                        .append(ir));

        Tribunal.anunciarBug(server);
    }

    private void registrar(ServerPlayer p, int ganancia) {
        try {
            Path f = FMLPaths.GAMEDIR.get().resolve("tribunal-expediente.log");
            String linea = LocalDateTime.now() + " | integridad | " + p.getUUID() + " | "
                    + p.getGameProfile().getName() + " | +" + ganancia + " items/10s"
                    + System.lineSeparator();
            Files.writeString(f, linea, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException ex) {
            TribunalMod.LOGGER.error("No se pudo escribir el expediente", ex);
        }
    }

    private int contar(ServerPlayer p) {
        int total = 0;
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) total += inv.getItem(i).getCount();
        return total;
    }
}