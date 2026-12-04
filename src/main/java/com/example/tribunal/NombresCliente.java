package com.example.tribunal;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.common.util.TriState;

@EventBusSubscriber(modid = TribunalMod.MODID, value = Dist.CLIENT)
public class NombresCliente {
    private static int ticks = 0;

    @SubscribeEvent
    public static void nombre(RenderNameTagEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;

        if (ConocidosCliente.conoce(p.getUUID())) {
            e.setContent(Component.literal(p.getGameProfile().getName()));
            e.setCanRender(TriState.TRUE);
        } else {
            e.setCanRender(TriState.FALSE);
        }
    }

    @SubscribeEvent
    public static void tab(ClientTickEvent.Post e) {
        if (++ticks % 10 != 0) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.getConnection() == null || mc.player == null) return;

        for (PlayerInfo info : mc.getConnection().getOnlinePlayers()) {
            var perfil = info.getProfile();
            if (perfil.getId().equals(mc.player.getUUID())
                    || ConocidosCliente.conoce(perfil.getId())) {
                info.setTabListDisplayName(Component.literal(perfil.getName()));
            }
        }
    }

    @SubscribeEvent
    public static void salir(ClientPlayerNetworkEvent.LoggingOut e) {
        ConocidosCliente.limpiar();
    }
}