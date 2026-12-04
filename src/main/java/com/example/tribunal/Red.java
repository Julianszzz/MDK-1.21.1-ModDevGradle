package com.example.tribunal;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@EventBusSubscriber(modid = TribunalMod.MODID, bus = EventBusSubscriber.Bus.MOD)
public class Red {
    @SubscribeEvent
    public static void registrar(RegisterPayloadHandlersEvent e) {
        e.registrar("1").playToClient(
                ConocidosPayload.TYPE, ConocidosPayload.CODEC, ConocidosCliente::recibir);
    }

    public static void enviar(ServerPlayer p) {
        PacketDistributor.sendToPlayer(p, new ConocidosPayload(Conocidos.de(p.getUUID())));
    }
}