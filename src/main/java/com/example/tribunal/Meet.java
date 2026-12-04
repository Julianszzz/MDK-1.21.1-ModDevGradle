package com.example.tribunal;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

public class Meet {
    private record Solicitud(UUID de, UUID para, long expira) {}

    private static final Map<String, Solicitud> pendientes = new HashMap<>();
    private static final long VIGENCIA_MS = 60_000;
    private static final double ALCANCE = 8.0;
    private static final Component OCULTO = Component.literal(" ");

    @SubscribeEvent
    public void iniciar(ServerStartedEvent e) {
        Conocidos.cargar();
    }

    @SubscribeEvent
    public void comandos(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("conocer")
                .executes(c -> solicitar(c.getSource()))
                .then(Commands.literal("aceptar")
                        .then(Commands.argument("codigo", StringArgumentType.word())
                                .executes(c -> responder(c.getSource(),
                                        StringArgumentType.getString(c, "codigo"), true))))
                .then(Commands.literal("rechazar")
                        .then(Commands.argument("codigo", StringArgumentType.word())
                                .executes(c -> responder(c.getSource(),
                                        StringArgumentType.getString(c, "codigo"), false)))));
    }

    private int solicitar(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer yo = src.getPlayerOrException();
        ServerPlayer otro = objetivo(yo);

        if (otro == null) {
            Tribunal.mensajePrivado(yo, Component.literal(
                    "No hay nadie frente a ti. Mira a la persona (máx. 8 bloques) y usa /conocer."));
            return 0;
        }
        if (Conocidos.conoce(yo.getUUID(), otro.getUUID())) {
            Tribunal.mensajePrivado(yo, Component.literal("Ya conoces a ")
                    .append(Component.literal(otro.getGameProfile().getName())
                            .withStyle(ChatFormatting.GOLD))
                    .append("."));
            return 0;
        }

        long ahora = System.currentTimeMillis();
        pendientes.values().removeIf(s -> s.expira() < ahora || s.de().equals(yo.getUUID()));

        String codigo = UUID.randomUUID().toString().substring(0, 6);
        pendientes.put(codigo, new Solicitud(yo.getUUID(), otro.getUUID(), ahora + VIGENCIA_MS));

        Component aceptar = Component.literal("[Aceptar]").withStyle(st -> st
                .withColor(ChatFormatting.GREEN)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND,
                        "/conocer aceptar " + codigo)));
        Component rechazar = Component.literal("[Rechazar]").withStyle(st -> st
                .withColor(ChatFormatting.RED)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND,
                        "/conocer rechazar " + codigo)));

        Tribunal.mensajePrivado(otro,
                Component.literal("Alguien frente a ti quiere presentarse. "
                        + "Si aceptas, ambos verán sus nombres."),
                Component.literal("").append(aceptar).append("   ").append(rechazar));

        Tribunal.mensajePrivado(yo,
                Component.literal("Solicitud enviada. Esperando respuesta…")
                        .withStyle(ChatFormatting.ITALIC));
        return 1;
    }

    private int responder(CommandSourceStack src, String codigo, boolean acepta)
            throws CommandSyntaxException {
        ServerPlayer yo = src.getPlayerOrException();
        Solicitud s = pendientes.get(codigo);

        if (s == null || s.expira() < System.currentTimeMillis() || !s.para().equals(yo.getUUID())) {
            yo.sendSystemMessage(Component.literal("Esa solicitud ya no es válida.")
                    .withStyle(ChatFormatting.GRAY));
            return 0;
        }
        pendientes.remove(codigo);

        ServerPlayer solicitante = src.getServer().getPlayerList().getPlayer(s.de());
        if (solicitante == null) {
            yo.sendSystemMessage(Component.literal(
                    "Quien envió la solicitud ya no está conectado.").withStyle(ChatFormatting.GRAY));
            return 0;
        }

        if (!acepta) {
            Tribunal.mensajePrivado(yo, Component.literal("Rechazaste la solicitud."));
            Tribunal.mensajePrivado(solicitante,
                    Component.literal("Tu solicitud no fue aceptada."));
            return 1;
        }

        Conocidos.unir(s.de(), s.para());
        Red.enviar(yo);
        Red.enviar(solicitante);
        Tribunal.mensajePrivado(yo, Component.literal("Ahora conoces a ")
                .append(Component.literal(solicitante.getGameProfile().getName())
                        .withStyle(ChatFormatting.GOLD))
                .append("."));
        Tribunal.mensajePrivado(solicitante, Component.literal("Ahora conoces a ")
                .append(Component.literal(yo.getGameProfile().getName())
                        .withStyle(ChatFormatting.GOLD))
                .append("."));
        return 1;
    }

    // Jugador al que miras: el más cercano dentro del alcance y casi de frente
    private ServerPlayer objetivo(ServerPlayer yo) {
        Vec3 ojos = yo.getEyePosition();
        Vec3 dir = yo.getLookAngle();
        ServerPlayer mejor = null;
        double mejorDist = Double.MAX_VALUE;

        for (ServerPlayer o : yo.serverLevel().players()) {
            if (o == yo) continue;
            Vec3 hacia = o.getEyePosition().subtract(ojos);
            double d = hacia.length();
            if (d < 0.1 || d > ALCANCE) continue;
            if (hacia.normalize().dot(dir) < 0.95) continue;
            if (d < mejorDist) {
                mejor = o;
                mejorDist = d;
            }
        }
        return mejor;
    }

    // Chat: cada jugador ve el nombre real solo de quienes conoce
    @SubscribeEvent
    public void chat(ServerChatEvent e) {
        e.setCanceled(true);
        ServerPlayer emisor = e.getPlayer();
        MinecraftServer server = emisor.getServer();
        Component texto = e.getMessage();
        String real = emisor.getGameProfile().getName();

        for (ServerPlayer v : server.getPlayerList().getPlayers()) {
            boolean ve = v == emisor || Conocidos.conoce(v.getUUID(), emisor.getUUID());
            Component nombre = ve
                    ? Component.literal(real).withStyle(ChatFormatting.GOLD)
                    : OCULTO;
            v.sendSystemMessage(Component.literal("<").append(nombre).append("> ").append(texto));
        }
        server.sendSystemMessage(Component.literal("<" + real + "> ").append(texto));
    }
}