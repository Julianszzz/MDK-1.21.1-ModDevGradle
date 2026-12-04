package com.example.tribunal;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

public class MuerteListener {

    // {} se reemplaza por "un individuo" o por el nombre, según quién lea
    private static final List<String> HALLAZGOS = List.of(
            "Se ha encontrado el cuerpo de {}.",
            "Se ha hallado sin vida a {}.",
            "Se ha encontrado a {} sin signos vitales.",
            "Se ha registrado el fallecimiento de {}.",
            "Se ha localizado el cuerpo de {}.",
            "Se ha confirmado el fallecimiento de {}.",
            "Se ha notificado el hallazgo de {} sin vida.",
            "La Morgue ha recibido el cuerpo de {}."
    );

    private static final List<String> POSIBLE_ASESINATO = List.of(
            "Los indicios apuntan a la intervención de otro individuo.",
            "Las circunstancias sugieren que no fue accidental.",
            "Se sospecha de la participación de un tercero.",
            "La escena presenta indicios de agresión.",
            "Algunos elementos sugieren un ataque.",
            "No se descarta la intervención de otra persona.",
            "Las circunstancias del caso permanecen bajo sospecha.",
            "Los indicios no permiten descartar un acto deliberado.",
            "La escena apunta a un posible enfrentamiento.",
            "No se descarta un homicidio."
    );

    private static final List<String> MISTERIO = List.of(
            "Causa de la muerte: indeterminada.",
            "Las heridas no permiten establecer la causa.",
            "La escena no ofrece pistas concluyentes.",
            "Nadie sabe con certeza lo que ocurrió.",
            "Las evidencias son inconclusas.",
            "El caso permanece sin resolver.",
            "No se ha podido determinar el origen.",
            "Las circunstancias siguen siendo desconocidas.",
            "El informe forense no es concluyente.",
            "La causa exacta sigue siendo un misterio."
    );

    private static final List<String> CAIDA = List.of(
            "Caída desde gran altura.",
            "Traumatismos compatibles con una caída.",
            "Lesiones compatibles con una caída.",
            "Se presume una caída de gran altura.",
            "Lesiones de un fuerte impacto.",
            "Impacto contra una superficie inferior."
    );

    private static final List<String> FUEGO = List.of(
            "Quemaduras graves.",
            "Exposición prolongada al fuego.",
            "Daños compatibles con exposición al fuego.",
            "Fallecimiento asociado a un incendio.",
            "Exposición directa a las llamas."
    );

    private static final List<String> LAVA = List.of(
            "Exposición directa a lava.",
            "Incineración por contacto con lava.",
            "Muerte en una zona de actividad volcánica.",
            "Exposición a material fundido."
    );

    private static final List<String> AHOGAMIENTO = List.of(
            "Ahogamiento.",
            "Asfixia por inmersión.",
            "Circunstancias compatibles con ahogamiento.",
            "Pérdida de vida bajo el agua."
    );

    private static final List<String> EXPLOSION = List.of(
            "Lesiones compatibles con una explosión.",
            "Daños provocados por una detonación.",
            "La escena contiene restos de una explosión.",
            "Circunstancias asociadas a una detonación."
    );

    private static final List<String> VENENO = List.of(
            "Se sospecha de una sustancia tóxica.",
            "Posible intoxicación.",
            "Origen de la sustancia no determinado."
    );

    private static String alAzar(List<String> lista) {
        return lista.get(ThreadLocalRandom.current().nextInt(lista.size()));
    }

    private static Component dato(String texto) {
        return Component.literal("Causa: ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(texto).withStyle(ChatFormatting.GOLD));
    }

    private static Component sugerencia(String texto) {
        return Component.literal(texto).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC);
    }

    // Una sola noticia: "⚖ El Tribunal - <hallazgo> <causa>"
    private static Component noticia(String plantilla, String nombre, Component causa) {
        String[] partes = plantilla.split("\\{\\}", -1);
        MutableComponent sujeto = nombre != null
                ? Component.literal(nombre).withStyle(ChatFormatting.GOLD)
                : Component.literal("un individuo").withStyle(ChatFormatting.GRAY);

        return Component.literal("")
                .append(Tribunal.encabezado())
                .append(Component.literal(partes[0]).withStyle(ChatFormatting.GRAY))
                .append(sujeto)
                .append(Component.literal(partes[1] + " ").withStyle(ChatFormatting.GRAY))
                .append(causa);
    }

    @SubscribeEvent
    public void onDeath(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer jugador)) return;

        MinecraftServer server = jugador.getServer();
        if (server == null) return;

        String plantilla = alAzar(HALLAZGOS);
        Component causa = causa(e.getSource(), jugador);
        String nombre = jugador.getGameProfile().getName();

        // Cada jugador ve el nombre solo si conoce a la víctima
        Tribunal.anunciarPorJugador(server, v -> {
            boolean conoce = v == jugador
                    || Conocidos.conoce(v.getUUID(), jugador.getUUID());
            return new Component[] { noticia(plantilla, conoce ? nombre : null, causa) };
        });
    }

    private Component causa(DamageSource source, ServerPlayer victima) {
        Entity atacante = source.getEntity();

        // Posible intervención de otro jugador (no cuenta si fue el propio jugador)
        if ((atacante instanceof Player && atacante != victima)
                || (atacante instanceof TamableAnimal animal
                && animal.getOwner() instanceof Player)) {
            return sugerencia(alAzar(POSIBLE_ASESINATO));
        }

        // Muerte provocada por una criatura
        if (atacante != null && !(atacante instanceof Player)) {
            return pista(atacante);
        }

        // Causas ambientales
        return switch (source.getMsgId()) {
            case "fall" -> dato(alAzar(CAIDA));
            case "lava" -> dato(alAzar(LAVA));
            case "drown" -> dato(alAzar(AHOGAMIENTO));
            case "inFire", "onFire" -> dato(alAzar(FUEGO));
            case "explosion", "explosion.player" -> dato(alAzar(EXPLOSION));
            case "magic", "indirectMagic" -> dato(alAzar(VENENO));
            default -> sugerencia(alAzar(MISTERIO));
        };
    }

    private Component pista(Entity mob) {
        String id = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString();

        String texto = switch (id) {
            case "minecraft:skeleton", "minecraft:stray" -> alAzar(List.of(
                    "Las flechas sugieren un ataque de esqueleto.",
                    "Heridas compatibles con proyectiles óseos.",
                    "Se sospecha de un arquero no identificado."));
            case "minecraft:zombie", "minecraft:husk" -> alAzar(List.of(
                    "Las marcas sugieren un ataque de zombi.",
                    "Lesiones compatibles con una criatura hostil.",
                    "Se sospecha de un no muerto."));
            case "minecraft:creeper" -> alAzar(List.of(
                    "Los restos sugieren una explosión de creeper.",
                    "Daños compatibles con una detonación.",
                    "Explosión de origen desconocido."));
            case "minecraft:spider", "minecraft:cave_spider" -> alAzar(List.of(
                    "Las mordeduras sugieren una araña.",
                    "Lesiones compatibles con un ataque arácnido.",
                    "Se sospecha de una criatura arácnida."));
            case "minecraft:enderman" -> alAzar(List.of(
                    "Se sospecha de un encuentro con un Enderman.",
                    "Posible intervención de una criatura del End.",
                    "Posible entidad desconocida."));
            case "minecraft:witch" -> alAzar(List.of(
                    "Se sospecha de una entidad alquímica.",
                    "Posible ataque mediante pociones.",
                    "Indicios de una agresión alquímica."));
            case "minecraft:warden" -> alAzar(List.of(
                    "Lesiones de una criatura subterránea.",
                    "Posible encuentro con una entidad peligrosa.",
                    "Incidente en una zona de profunda oscuridad."));
            case "minecraft:phantom" -> alAzar(List.of(
                    "Heridas de un ataque procedente del aire.",
                    "Se sospecha de una criatura voladora.",
                    "Posible entidad nocturna."));
            default -> null;
        };

        if (texto != null) return sugerencia(texto);

        return Component.literal("Las heridas sugieren la intervención de ")
                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC)
                .append(mob.getType().getDescription().copy().withStyle(ChatFormatting.GOLD))
                .append(Component.literal(".").withStyle(ChatFormatting.GRAY));
    }
}