package com.example.tribunal;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

public class Tribunal {
    // Para probar en solitario: ponlo en true y vuelve a false después
    public static final boolean MODO_PRUEBA = false;

    private static class Tarea {
        int restante;
        final Runnable accion;
        Tarea(int r, Runnable a) { restante = r; accion = a; }
    }

    private static final List<Tarea> tareas = new ArrayList<>();

    public static final Component SEP =
            Component.literal("─".repeat(28)).withStyle(ChatFormatting.DARK_GRAY);

    private static MutableComponent construir(String titulo, ChatFormatting color, Component... lineas) {
        MutableComponent msg = Component.literal("▌ " + titulo + "\n")
                .withStyle(color, ChatFormatting.BOLD);
        for (int i = 0; i < lineas.length; i++) {
            msg.append(Component.literal("▌ ").withStyle(color));
            msg.append(lineas[i].copy().withStyle(ChatFormatting.WHITE));
            if (i < lineas.length - 1) msg.append("\n");
        }
        return msg;
    }

    public static void anunciar(MinecraftServer s, Component... lineas) {
        s.getPlayerList().broadcastSystemMessage(
                construir("⚖ El Tribunal", ChatFormatting.LIGHT_PURPLE, lineas), false);
    }

    private static boolean esAdmin(ServerPlayer p) {
        return MODO_PRUEBA || p.hasPermissions(2);
    }

    public static void avisarAdmins(MinecraftServer s, Component... lineas) {
        MutableComponent msg = construir("⚖ Tribunal · Aviso para administradores",
                ChatFormatting.RED, lineas);
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            if (esAdmin(p)) p.sendSystemMessage(msg);
        }
    }

    public static void anunciarAJugadores(MinecraftServer s, Component... lineas) {
        MutableComponent msg = construir("⚖ El Tribunal", ChatFormatting.LIGHT_PURPLE, lineas);
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            if (!esAdmin(p)) p.sendSystemMessage(msg);
        }
    }

    public static void despues(int ticks, Runnable r) {
        tareas.add(new Tarea(ticks, r));
    }

    public static void anunciarBug(MinecraftServer s) {
        anunciarAJugadores(s,
                Component.literal("Se ha detectado un uso indebido de un bug en el servidor."),
                Component.literal("Se encontraron evidencias de ")
                        .append(Component.literal("duplicación masiva de objetos")
                                .withStyle(ChatFormatting.GOLD))
                        .append(", un acto que atenta contra la ")
                        .append(Component.literal("integridad del servidor")
                                .withStyle(ChatFormatting.GOLD))
                        .append("."),
                SEP,
                Component.literal("El caso será revisado por la administración. "
                                + "La investigación continúa…")
                        .withStyle(ChatFormatting.ITALIC));
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post e) {
        var it = tareas.iterator();
        while (it.hasNext()) {
            Tarea t = it.next();
            if (--t.restante <= 0) {
                it.remove();
                t.accion.run();
            }
        }
    }
}