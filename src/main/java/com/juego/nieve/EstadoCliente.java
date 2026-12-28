package com.juego.nieve;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Copia en la pantalla del jugador de lo que decide el servidor. */
public class EstadoCliente {
    private static final Map<UUID, Red.Estado> ESTADOS = new HashMap<>();

    public static void recibir(Red.Estado e) {
        if (e.activo()) {
            ESTADOS.put(e.id(), e);
        } else {
            ESTADOS.remove(e.id());
        }
    }

    public static Red.Estado de(UUID id) {
        return ESTADOS.get(id);
    }

    public static boolean congelado(UUID id) {
        Red.Estado e = ESTADOS.get(id);
        return e != null && e.congelado();
    }

    public static void limpiar() {
        ESTADOS.clear();
    }
}
