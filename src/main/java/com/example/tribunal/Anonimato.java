package com.example.tribunal;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.Team;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

public class Anonimato {
    private static final Component OCULTO = Component.literal(" ");

    @SubscribeEvent
    public void nombre(PlayerEvent.NameFormat e) {
        e.setDisplayname(OCULTO);
    }

    @SubscribeEvent
    public void tab(PlayerEvent.TabListNameFormat e) {
        e.setDisplayName(OCULTO);
    }

    @SubscribeEvent
    public void alEntrar(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        p.refreshDisplayName();
        p.refreshTabListName();
        Red.enviar(p);

        Scoreboard sb = p.getServer().getScoreboard();
        PlayerTeam team = sb.getPlayerTeam("anon");
        if (team == null) {
            team = sb.addPlayerTeam("anon");
            team.setNameTagVisibility(Team.Visibility.NEVER);
        }
        sb.addPlayerToTeam(p.getScoreboardName(), team);
    }

    @SubscribeEvent
    public void alIniciar(ServerStartedEvent e) {
        var s = e.getServer();
        s.getGameRules().getRule(GameRules.RULE_SHOWDEATHMESSAGES).set(false, s);
    }
}