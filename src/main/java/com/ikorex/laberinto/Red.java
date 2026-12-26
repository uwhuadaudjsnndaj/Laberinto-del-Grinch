package com.ikorex.laberinto;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/** Un solo mensaje servidor -> cliente: tutorial, acertijo o datos del HUD. */
public class Red {
    public static final int TUTORIAL = 0, JUEGO = 1, HUD = 2, AVISO = 3, PANEL = 4, INTRO = 5, FINAL = 6, CERRAR = 7, FORCEJEO = 8;
    /** Estilos de aviso. */
    public static final int GRANDE = 0, NOTA = 1, PELIGRO = 2, LATERAL = 3, PODIO = 4;
    /** Acciones que manda el cliente. */
    public static final int LISTO = 0, RESULTADO = 1, MARCAR = 2, BORRAR = 3, DETECTAR = 4, SOLTAR = 5;

    public record Respuesta(int accion, int valor) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Respuesta> CANAL = new CustomPacketPayload.Type<>(
                ResourceLocation.fromNamespaceAndPath(LaberintoMod.ID, "respuesta"));
        public static final StreamCodec<FriendlyByteBuf, Respuesta> CODEC =
                CustomPacketPayload.codec(Respuesta::escribir, Respuesta::leer);

        void escribir(FriendlyByteBuf b) {
            b.writeVarInt(accion);
            b.writeVarInt(valor);
        }

        static Respuesta leer(FriendlyByteBuf b) {
            return new Respuesta(b.readVarInt(), b.readVarInt());
        }

        @Override
        public CustomPacketPayload.Type<Respuesta> type() {
            return CANAL;
        }
    }

    public record Mensaje(int tipo, List<String> textos, List<Integer> numeros) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Mensaje> CANAL = new CustomPacketPayload.Type<>(
                ResourceLocation.fromNamespaceAndPath(LaberintoMod.ID, "main"));
        public static final StreamCodec<FriendlyByteBuf, Mensaje> CODEC =
                CustomPacketPayload.codec(Mensaje::escribir, Mensaje::leer);

        @Override
        public CustomPacketPayload.Type<Mensaje> type() {
            return CANAL;
        }

        void escribir(FriendlyByteBuf b) {
            b.writeVarInt(tipo);
            b.writeVarInt(textos.size());
            textos.forEach(b::writeUtf);
            b.writeVarInt(numeros.size());
            numeros.forEach(b::writeInt);
        }

        static Mensaje leer(FriendlyByteBuf b) {
            int tipo = b.readVarInt();
            List<String> textos = new ArrayList<>();
            for (int i = b.readVarInt(); i > 0; i--) textos.add(b.readUtf());
            List<Integer> numeros = new ArrayList<>();
            for (int i = b.readVarInt(); i > 0; i--) numeros.add(b.readInt());
            return new Mensaje(tipo, textos, numeros);
        }
    }

    static void registrar() {
        PayloadTypeRegistry.playS2C().register(Mensaje.CANAL, Mensaje.CODEC);
        PayloadTypeRegistry.playC2S().register(Respuesta.CANAL, Respuesta.CODEC);
    }

    static void enviar(ServerPlayer p, int tipo, List<String> textos, List<Integer> numeros) {
        ServerPlayNetworking.send(p, new Mensaje(tipo, textos, numeros));
    }

    static void aviso(ServerPlayer p, int estilo, int segundos, String... textos) {
        enviar(p, AVISO, List.of(textos), List.of(estilo, segundos));
    }
}
