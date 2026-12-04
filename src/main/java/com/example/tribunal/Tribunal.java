package com.example.tribunal;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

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

    private static final int GUIONES = 18;

    private static class Tarea {
        int restante;
        final Runnable accion;
        Tarea(int r, Runnable a) { restante = r; accion = a; }
    }

    private static final List<Tarea> tareas = new ArrayList<>();

    // Marco sutil: guiones arriba y abajo, líneas de texto en medio
    private static MutableComponent construir(ChatFormatting colorMarco, Component... lineas) {
        Component marco = Component.literal("- ".repeat(GUIONES).trim()).withStyle(colorMarco);
        MutableComponent msg = Component.literal("");
        msg.append(marco).append("\n");
        for (Component linea : lineas) {
            msg.append(linea.copy().withStyle(st ->
                    st.getColor() == null ? st.withColor(ChatFormatting.GRAY) : st));
            msg.append("\n");
        }
        msg.append(marco);
        return msg;
    }

    // "⚖ El Tribunal - " para abrir una noticia pública
    public static MutableComponent encabezado() {
        return Component.literal("")
                .append(Component.literal("⚖ El Tribunal")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                .append(Component.literal(" - ").withStyle(ChatFormatting.DARK_GRAY));
    }

    public static void anunciar(MinecraftServer s, Component... lineas) {
        s.getPlayerList().broadcastSystemMessage(
                construir(ChatFormatting.DARK_GRAY, lineas), false);
    }

    // Cada jugador recibe su propia versión (por ejemplo, con o sin nombre)
    public static void anunciarPorJugador(MinecraftServer s,
                                          Function<ServerPlayer, Component[]> fabrica) {
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            p.sendSystemMessage(construir(ChatFormatting.DARK_GRAY, fabrica.apply(p)));
        }
    }

    private static boolean esAdmin(ServerPlayer p) {
        return MODO_PRUEBA || p.hasPermissions(2);
    }

    public static void avisarAdmins(MinecraftServer s, Component... lineas) {
        MutableComponent msg = construir(ChatFormatting.DARK_RED, lineas);
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            if (esAdmin(p)) p.sendSystemMessage(msg);
        }
    }

    public static void anunciarAJugadores(MinecraftServer s, Component... lineas) {
        MutableComponent msg = construir(ChatFormatting.DARK_GRAY, lineas);
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            if (!esAdmin(p)) p.sendSystemMessage(msg);
        }
    }

    // Aviso privado sin símbolo ni nombre del Tribunal (lo usa /conocer)
    public static void mensajePrivado(ServerPlayer p, Component... lineas) {
        p.sendSystemMessage(construir(ChatFormatting.DARK_GRAY, lineas));
    }

    public static void despues(int ticks, Runnable r) {
        tareas.add(new Tarea(ticks, r));
    }

    public static void anunciarBug(MinecraftServer s) {
        anunciarAJugadores(s,
                Component.literal("")
                        .append(encabezado())
                        .append(Component.literal("Se ha detectado el uso indebido de un bug: ")
                                .withStyle(ChatFormatting.GRAY))
                        .append(Component.literal("duplicación masiva de objetos")
                                .withStyle(ChatFormatting.GOLD))
                        .append(Component.literal(". Atenta contra la ")
                                .withStyle(ChatFormatting.GRAY))
                        .append(Component.literal("integridad del servidor")
                                .withStyle(ChatFormatting.GOLD))
                        .append(Component.literal(". El caso será revisado.")
                                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC)));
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