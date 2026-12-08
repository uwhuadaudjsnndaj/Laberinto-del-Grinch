package com.ikorex.laberinto;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;

import java.util.ArrayList;
import java.util.List;

/** Un solo mensaje servidor -> cliente: tutorial, acertijo o datos del HUD. */
public class Red {
    public static final int TUTORIAL = 0, ACERTIJO = 1, HUD = 2;

    private static final SimpleChannel CANAL = ChannelBuilder
            .named(ResourceLocation.fromNamespaceAndPath(LaberintoMod.ID, "main"))
            .networkProtocolVersion(1)
            .simpleChannel();

    public record Mensaje(int tipo, List<String> textos, List<Integer> numeros) {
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

        void recibir(CustomPayloadEvent.Context contexto) {
            if (FMLEnvironment.dist == Dist.CLIENT) Interfaz.recibir(this);
        }
    }

    static void registrar() {
        CANAL.messageBuilder(Mensaje.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Mensaje::escribir)
                .decoder(Mensaje::leer)
                .consumerMainThread(Mensaje::recibir)
                .add();
    }

    static void enviar(ServerPlayer p, int tipo, List<String> textos, List<Integer> numeros) {
        CANAL.send(new Mensaje(tipo, textos, numeros), PacketDistributor.PLAYER.with(p));
    }
}
