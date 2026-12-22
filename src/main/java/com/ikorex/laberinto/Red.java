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
    public static final int TUTORIAL = 0, ACERTIJO = 1, HUD = 2;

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
    }

    static void enviar(ServerPlayer p, int tipo, List<String> textos, List<Integer> numeros) {
        ServerPlayNetworking.send(p, new Mensaje(tipo, textos, numeros));
    }
}
