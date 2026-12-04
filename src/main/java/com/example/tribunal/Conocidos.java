package com.example.tribunal;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.neoforged.fml.loading.FMLPaths;

public class Conocidos {
    private static final Map<UUID, Set<UUID>> mapa = new HashMap<>();

    private static Path archivo() {
        return FMLPaths.GAMEDIR.get().resolve("tribunal-conocidos.txt");
    }

    public static boolean conoce(UUID a, UUID b) {
        Set<UUID> s = mapa.get(a);
        return s != null && s.contains(b);
    }

    public static List<UUID> de(UUID a) {
        return new ArrayList<>(mapa.getOrDefault(a, Set.of()));
    }

    public static void unir(UUID a, UUID b) {
        mapa.computeIfAbsent(a, k -> new HashSet<>()).add(b);
        mapa.computeIfAbsent(b, k -> new HashSet<>()).add(a);
        guardar();
    }

    public static void cargar() {
        mapa.clear();
        Path f = archivo();
        if (!Files.exists(f)) return;
        try {
            for (String linea : Files.readAllLines(f, StandardCharsets.UTF_8)) {
                String[] p = linea.trim().split(" ");
                if (p.length != 2) continue;
                UUID a = UUID.fromString(p[0]);
                UUID b = UUID.fromString(p[1]);
                mapa.computeIfAbsent(a, k -> new HashSet<>()).add(b);
                mapa.computeIfAbsent(b, k -> new HashSet<>()).add(a);
            }
        } catch (IOException | IllegalArgumentException ex) {
            TribunalMod.LOGGER.error("No se pudo leer tribunal-conocidos.txt", ex);
        }
    }

    private static void guardar() {
        List<String> lineas = new ArrayList<>();
        for (var en : mapa.entrySet()) {
            for (UUID otro : en.getValue()) {
                if (en.getKey().compareTo(otro) < 0) lineas.add(en.getKey() + " " + otro);
            }
        }
        try {
            Files.write(archivo(), lineas, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            TribunalMod.LOGGER.error("No se pudo guardar tribunal-conocidos.txt", ex);
        }
    }
}