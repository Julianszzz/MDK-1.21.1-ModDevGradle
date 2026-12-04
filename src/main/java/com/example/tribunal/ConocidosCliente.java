package com.example.tribunal;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import net.neoforged.neoforge.network.handling.IPayloadContext;

public class ConocidosCliente {
    private static Set<UUID> conocidos = new HashSet<>();

    public static void recibir(ConocidosPayload p, IPayloadContext ctx) {
        conocidos = new HashSet<>(p.uuids());
    }

    public static boolean conoce(UUID u) {
        return conocidos.contains(u);
    }

    public static void limpiar() {
        conocidos = new HashSet<>();
    }
}