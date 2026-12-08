package com.ikorex.laberinto;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.particles.DustParticleOptions;
import org.joml.Vector3f;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.world.BossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.*;

public class Juego {
    // la primera opcion es la correcta; se mezclan al mostrarlas
    private static final String[][] ACERTIJOS = {
            {"Tengo agujas pero no coso. ¿Qué soy?", "Un pino", "Un sastre", "Un erizo de mar"},
            {"Caigo del cielo blanca y me voy con el sol.", "La nieve", "La lluvia", "La luna"},
            {"Me cuelgan vacío junto al fuego y amanezco lleno.", "El calcetín", "El plato", "El balde"},
            {"Cuanto más me quitas, más grande soy.", "Un hoyo", "Un regalo", "Una vela"},
            {"Lloro mientras alumbro y me hago pequeña.", "La vela", "La estrella", "La campana"},
            {"Tengo lengua de metal y canto sin boca.", "La campana", "El tambor", "El búho"},
            {"Zanahoria por nariz y miedo al calor.", "El muñeco de nieve", "El conejo", "El espantapájaros"},
            {"¿Cuántas puntas suman 3 estrellas de 5 puntas?", "15", "8", "12"},
            {"En un trineo hay 8 renos. ¿Cuántas patas son?", "32", "24", "16"},
            {"Si hoy es 20 de diciembre, ¿cuántos días faltan para el 25?", "5", "4", "6"},
            {"¿Qué sube y nunca baja?", "La edad", "El humo de nieve", "El trineo"},
            {"Tiene cuello pero no cabeza.", "La botella", "El reno", "El gorro"},
            {"¿Qué se rompe con solo decir su nombre?", "El silencio", "El cristal", "El hielo"},
            {"Vuelo sin alas y silbo sin boca.", "El viento", "El cuervo", "El cohete"},
            {"Sigue la serie: 2, 4, 8, 16...", "32", "24", "20"}};
    private static final Map<UUID, Integer> pregunta = new HashMap<>();
    private static final Map<UUID, Integer> correcta = new HashMap<>();
    private static final Map<UUID, Integer> bloqueo = new HashMap<>();
    private static int fiesta;

    private static Laberinto lab;
    private static boolean activo;
    private static int cupos = 30;
    private static int ticks;
    private static final Set<UUID> jugadores = new HashSet<>();
    private static final Set<UUID> libres = new HashSet<>();
    private static final List<String> clasificados = new ArrayList<>();
    private static final Map<UUID, Integer> pendiente = new HashMap<>();
    private static final Map<UUID, Integer> espera = new HashMap<>();
    private static final List<Item> orden = new ArrayList<>();
    private static final List<Entity> entidades = new ArrayList<>();
    private static final Map<BlockPos, BlockState> abiertos = new HashMap<>();
    private static int cerrarEn;
    private static int cuenta;
    private static Prisionero prisionero;
    private static final ServerBossEvent barra = new ServerBossEvent(Component.literal("Laberinto del Gruñón"),
            BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);

    private static void titulo(ServerPlayer p, String grande, String chico) {
        p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(chico)));
        p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(grande)));
    }

    private static void actualizarBarra() {
        barra.setName(Component.literal("§c❄ Escaparon " + clasificados.size() + "/" + cupos + " §a❄"));
        barra.setProgress(Math.min(1F, (float) clasificados.size() / cupos));
    }

    private static void punto(ParticleOptions tipo, double x, double y, double z) {
        lab.level.sendParticles(tipo, x, y, z, 1, 0, 0, 0, 0);
    }

    private static void espiral(ParticleOptions tipo, BlockPos p, double radio, double fase) {
        for (int i = 0; i < 2; i++) {
            double a = ticks * 0.2 + fase + i * Math.PI;
            double y = p.getY() + 0.3 + ((ticks + i * 20) % 40) / 20.0;
            punto(tipo, p.getX() + 0.5 + Math.cos(a) * radio, y, p.getZ() + 0.5 + Math.sin(a) * radio);
        }
    }

    private static void soltarDuendes() {
        for (int d = 0; d < 2; d++) {
            Duende du = new Duende(LaberintoMod.DUENDE.get(), lab.level);
            BlockPos p = lab.inicios.get(lab.inicios.size() - 1 - d);
            du.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0, 0);
            du.setCustomName(Component.literal("§2Duende Gruñón"));
            agregar(du);
            particulas(ParticleTypes.LARGE_SMOKE, p, 60);
        }
        for (int d = 2; d < 4; d++) {
            Muneco mu = new Muneco(LaberintoMod.MUNECO.get(), lab.level);
            BlockPos p = lab.inicios.get(lab.inicios.size() - 1 - d);
            mu.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0, 0);
            mu.setCustomName(Component.literal("§bMuñeco Gruñón"));
            agregar(mu);
        }
    }

    private static List<Item> llaves() {
        return List.of(LaberintoMod.LLAVE_ROJA.get(), LaberintoMod.LLAVE_VERDE.get(), LaberintoMod.LLAVE_DORADA.get());
    }

    private static void msg(ServerPlayer p, String texto) {
        p.sendSystemMessage(Component.literal(texto));
    }

    private static void anunciar(String texto) {
        lab.level.getServer().getPlayerList().broadcastSystemMessage(Component.literal(texto), false);
    }

    private static void sonido(BlockPos p, SoundEvent s) {
        lab.level.playSound(null, p, s, SoundSource.PLAYERS, 1F, 1F);
    }

    private static void particulas(ParticleOptions tipo, BlockPos p, int cantidad) {
        lab.level.sendParticles(tipo, p.getX() + 0.5, p.getY() + 1, p.getZ() + 0.5, cantidad, 0.4, 0.6, 0.4, 0.02);
    }

    // ---------- comandos ----------
    @SubscribeEvent
    public void comandos(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("laberinto")
                .then(Commands.literal("generar").requires(s -> s.hasPermission(2)).executes(c -> generar(c.getSource())))
                .then(Commands.literal("iniciar").requires(s -> s.hasPermission(2))
                        .executes(c -> iniciar(c.getSource(), 30))
                        .then(Commands.argument("cupos", IntegerArgumentType.integer(1, 200))
                                .executes(c -> iniciar(c.getSource(), IntegerArgumentType.getInteger(c, "cupos")))))
                .then(Commands.literal("detener").requires(s -> s.hasPermission(2)).executes(c -> {
                    terminar();
                    c.getSource().sendSuccess(() -> Component.literal("Evento detenido."), true);
                    return 1;
                }))
                .then(Commands.literal("responder").then(Commands.argument("opcion", IntegerArgumentType.integer(1, 3))
                        .executes(c -> responder(c.getSource().getPlayerOrException(),
                                IntegerArgumentType.getInteger(c, "opcion"))))));
    }

    private static int generar(CommandSourceStack s) {
        terminar();
        ServerLevel level = s.getLevel();
        BlockPos origen = BlockPos.containing(s.getPosition()).offset(5, 0, 5);
        lab = new Laberinto(level, origen);
        lab.construir();
        s.sendSuccess(() -> Component.literal("Laberinto generado. Usa /laberinto iniciar"), true);
        return 1;
    }

    private static int iniciar(CommandSourceStack s, int n) {
        if (lab == null) {
            s.sendFailure(Component.literal("Primero usa /laberinto generar"));
            return 0;
        }
        terminar();
        activo = true;
        cupos = n;
        orden.addAll(llaves());
        Collections.shuffle(orden);

        // llave grande flotando sobre cada trono
        for (int i = 0; i < 3; i++) {
            BlockPos p = lab.pedestales.get(i);
            LlaveFlotante f = new LlaveFlotante(LaberintoMod.LLAVE_FLOTANTE.get(), lab.level);
            f.moveTo(p.getX() + 0.5, p.getY() + 1.1, p.getZ() + 0.5, 0, 0);
            f.setColor(llaves().indexOf(orden.get(i)));
            agregar(f);
        }

        Prisionero pr = new Prisionero(LaberintoMod.PRISIONERO.get(), lab.level);
        pr.moveTo(lab.prision.getX() + 0.5, lab.prision.getY(), lab.prision.getZ() + 0.5, 0, 0);
        pr.setCustomName(Component.literal("Prisionero Navideño"));
        pr.setCustomNameVisible(true);
        agregar(pr);
        prisionero = pr;

        List<ServerPlayer> lista = lab.level.getServer().getPlayerList().getPlayers().stream()
                .filter(p -> !p.isCreative() && !p.isSpectator()).toList();
        int i = 0;
        for (ServerPlayer p : lista) {
            jugadores.add(p.getUUID());
            quitarLlaves(p);
            p.setGameMode(GameType.ADVENTURE);
            aparecer(p, lab.inicios.get(i++ % lab.inicios.size()));
            msg(p, "§a¡Busca las 3 llaves, libera al prisionero y escapa por la chimenea!");
        }

        cuenta = 400; // 20 segundos: tutorial y cuenta regresiva
        actualizarBarra();
        lista.forEach(p -> {
            barra.addPlayer(p);
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 400, 7));
            Red.enviar(p, Red.TUTORIAL, List.of(), List.of());
        });
        s.sendSuccess(() -> Component.literal("Evento iniciado con " + lista.size() + " jugadores, " + n + " cupos."), true);
        return 1;
    }

    private static void agregar(Entity en) {
        lab.level.addFreshEntity(en);
        entidades.add(en);
    }

    private static void terminar() {
        activo = false;
        fiesta = 0;
        pregunta.clear();
        correcta.clear();
        bloqueo.clear();
        cuenta = 0;
        barra.removeAllPlayers();
        entidades.forEach(Entity::discard);
        entidades.clear();
        cerrarSecretos();
        jugadores.clear();
        libres.clear();
        clasificados.clear();
        pendiente.clear();
        espera.clear();
        orden.clear();
    }

    private static void aparecer(ServerPlayer p, BlockPos pos) {
        p.teleportTo(lab.level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, p.getYRot(), 0);
    }

    private static void quitarLlaves(ServerPlayer p) {
        p.getInventory().clearOrCountMatchingItems(st -> llaves().contains(st.getItem()), -1,
                p.inventoryMenu.getCraftSlots());
    }

    static void congelado(ServerPlayer p) {
        if (!activo || !jugadores.contains(p.getUUID())) return;
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 4));
        sonido(p.blockPosition(), SoundEvents.GLASS_BREAK);
        particulas(ParticleTypes.SNOWFLAKE, p.blockPosition(), 50);
        titulo(p, "§b❄ ¡Congelado! ❄", "§fEl muñeco de nieve te tocó");
    }

    static void atrapado(ServerPlayer p) {
        if (!activo || !jugadores.contains(p.getUUID())) return;
        sonido(p.blockPosition(), SoundEvents.WITCH_CELEBRATE);
        aparecer(p, lab.inicios.get(p.getRandom().nextInt(lab.inicios.size())));
        p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0));
        msg(p, "§c¡El duende te atrapó! Conservas tus llaves.");
    }

    private static void preguntar(ServerPlayer p, int pedestal) {
        UUID id = p.getUUID();
        if (ticks < bloqueo.getOrDefault(id, 0)) {
            msg(p, "§cEspera " + ((bloqueo.get(id) - ticks) / 20 + 1) + " s para volver a intentar.");
            return;
        }
        // si ya tiene una pregunta abierta en este pedestal, no la cambia
        if (!Integer.valueOf(pedestal).equals(pendiente.get(id))) {
            pendiente.put(id, pedestal);
            pregunta.put(id, p.getRandom().nextInt(ACERTIJOS.length));
        }
        String[] q = ACERTIJOS[pregunta.get(id)];
        List<Integer> mezcla = new ArrayList<>(List.of(1, 2, 3));
        Collections.shuffle(mezcla);
        List<String> textos = new ArrayList<>();
        textos.add(q[0]);
        for (int n = 1; n <= 3; n++) {
            int op = mezcla.get(n - 1);
            if (op == 1) correcta.put(id, n);
            textos.add(q[op]);
        }
        Red.enviar(p, Red.ACERTIJO, textos, List.of());
        sonido(p.blockPosition(), SoundEvents.BELL_BLOCK);
    }

    private static int responder(ServerPlayer p, int opcion) {
        UUID id = p.getUUID();
        Integer i = pendiente.get(id);
        if (!activo || i == null) {
            msg(p, "No tienes ningún acertijo pendiente.");
            return 0;
        }
        if (!p.blockPosition().closerThan(lab.pedestales.get(i), 7)) {
            msg(p, "§cVuelve junto al pedestal para responder.");
            return 0;
        }
        pendiente.remove(id);
        if (opcion != correcta.getOrDefault(id, 0)) {
            bloqueo.put(id, ticks + 160);
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
            sonido(p.blockPosition(), SoundEvents.WITCH_CELEBRATE);
            titulo(p, "§c✘", "§fEn 8 segundos tendrás otro acertijo");
            return 0;
        }
        Item llave = orden.get(i);
        if (p.getInventory().countItem(llave) == 0 && !p.getInventory().add(new ItemStack(llave))) {
            msg(p, "§cHaz espacio en tu inventario y vuelve a intentarlo.");
            return 0;
        }
        long total = llaves().stream().filter(k -> p.getInventory().countItem(k) > 0).count();
        titulo(p, "§6✦ ¡Llave! ✦", "§f" + total + "/3");
        sonido(p.blockPosition(), SoundEvents.PLAYER_LEVELUP);
        animarLlave(p, llaves().indexOf(llave));
        particulas(ParticleTypes.TOTEM_OF_UNDYING, p.blockPosition(), 40);
        return 1;
    }

    private static void animarLlave(ServerPlayer p, int color) {
        LlaveFlotante premio = new LlaveFlotante(LaberintoMod.LLAVE_FLOTANTE.get(), lab.level);
        premio.setColor(color);
        premio.premiar(p);
        agregar(premio);
        // anillo de chispas alrededor del jugador
        for (int i = 0; i < 24; i++) {
            double a = i * Math.PI / 12;
            punto(ParticleTypes.END_ROD, p.getX() + Math.cos(a), p.getY() + 0.2 + i * 0.08, p.getZ() + Math.sin(a));
        }
        sonido(p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME);
    }

    // ---------- gran final ----------
    private static void cohete() {
        int[] colores = {0xFF2030, 0x20D050, 0xFFD020, 0xFFFFFF};
        Random r = new Random();
        FireworkExplosion explosion = new FireworkExplosion(
                r.nextBoolean() ? FireworkExplosion.Shape.STAR : FireworkExplosion.Shape.LARGE_BALL,
                IntList.of(colores[r.nextInt(4)], colores[r.nextInt(4)]), IntList.of(0xFFFFFF), true, true);
        ItemStack pila = new ItemStack(Items.FIREWORK_ROCKET);
        pila.set(DataComponents.FIREWORKS, new Fireworks(1, List.of(explosion)));
        BlockPos c = lab.chimenea;
        lab.level.addFreshEntity(new FireworkRocketEntity(lab.level,
                c.getX() + r.nextInt(9) - 4, c.getY() + Laberinto.ALTO + 2, c.getZ() + r.nextInt(9) - 4, pila));
    }

    private static void granFinal() {
        String[] medallas = {"§6🥇 ", "§7🥈 ", "§c🥉 "};
        anunciar("§c§m     §r §f❄ FIN DEL LABERINTO ❄ §a§m     ");
        for (int i = 0; i < Math.min(3, clasificados.size()); i++) anunciar(medallas[i] + clasificados.get(i));
        anunciar("§aClasificados: §f" + String.join(", ", clasificados));
        for (ServerPlayer p : lab.level.getServer().getPlayerList().getPlayers()) {
            boolean gano = clasificados.contains(p.getGameProfile().getName());
            if (jugadores.contains(p.getUUID())) p.setGameMode(GameType.SPECTATOR);
            titulo(p, gano ? "§6¡CLASIFICASTE!" : "§c¡Fin del juego!",
                    clasificados.isEmpty() ? "" : "§fGanador: " + clasificados.get(0));
        }
        sonido(lab.chimenea, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE);
        terminar();
        fiesta = 200;
    }

    // ---------- interacciones ----------
    @SubscribeEvent
    public void bloque(PlayerInteractEvent.RightClickBlock e) {
        if (!activo || !(e.getEntity() instanceof ServerPlayer p) || !jugadores.contains(p.getUUID())) return;
        BlockPos pos = e.getPos();
        int pedestal = lab.pedestales.indexOf(pos);
        boolean falsa = lab.puertasFalsas.contains(pos);
        boolean secreto = lab.secretos.contains(pos);
        if (pos.equals(lab.candado)) {
            e.setCanceled(true);
            e.setCancellationResult(InteractionResult.SUCCESS);
            if (e.getHand() == InteractionHand.MAIN_HAND) liberar(p);
            return;
        }
        if (pedestal < 0 && !falsa && !secreto) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        if (e.getHand() != InteractionHand.MAIN_HAND) return;

        if (pedestal >= 0) {
            if (p.getInventory().countItem(orden.get(pedestal)) > 0) {
                msg(p, "Ya tienes esta llave.");
                return;
            }
            preguntar(p, pedestal);
        } else if (falsa) {
            sonido(pos, SoundEvents.CHEST_LOCKED);
            particulas(ParticleTypes.SMOKE, pos, 20);
            p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0));
            msg(p, "§c¡Puerta falsa!");
        } else {
            // abre solo la seccion tocada (3 de ancho) durante 5 segundos
            for (BlockPos s : lab.secretos) {
                if (s.getX() == pos.getX() && Math.abs(s.getZ() - pos.getZ()) <= 2) {
                    abiertos.put(s, LaberintoMod.MURO_SECRETO.get().defaultBlockState());
                    lab.level.setBlock(s, Blocks.AIR.defaultBlockState(), 3);
                    particulas(ParticleTypes.CLOUD, s, 8);
                }
            }
            cerrarEn = ticks + 100;
            sonido(pos, SoundEvents.PISTON_CONTRACT);
        }
    }

    @SubscribeEvent
    public void npc(PlayerInteractEvent.EntityInteract e) {
        if (!(e.getTarget() instanceof Prisionero) || !(e.getEntity() instanceof ServerPlayer p)) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        if (e.getHand() != InteractionHand.MAIN_HAND || !activo || !jugadores.contains(p.getUUID())) return;
        liberar(p);
    }

    private static void liberar(ServerPlayer p) {
        if (libres.contains(p.getUUID())) {
            msg(p, "§e¡Corre a la chimenea!");
            return;
        }
        long tiene = llaves().stream().filter(l -> p.getInventory().countItem(l) > 0).count();
        if (tiene < 3) {
            msg(p, "§ePrisionero: necesito las 3 llaves. Tienes " + tiene + "/3.");
            return;
        }
        quitarLlaves(p);
        libres.add(p.getUUID());
        prisionero.swing(InteractionHand.MAIN_HAND);
        // un prisionero guia salta desde la jaula hasta la chimenea
        Prisionero guia = new Prisionero(LaberintoMod.PRISIONERO.get(), lab.level);
        guia.saltar(Vec3.atBottomCenterOf(lab.candado.south().below()), Vec3.atBottomCenterOf(lab.chimenea));
        guia.setCustomName(Component.literal("§a¡Sígueme!"));
        guia.setCustomNameVisible(true);
        agregar(guia);
        sonido(lab.chimenea, SoundEvents.FIREWORK_ROCKET_LAUNCH);
        particulas(ParticleTypes.HEART, lab.prision, 12);
        titulo(p, "§a¡Chimenea abierta!", "§f¡Corre a escapar!");
        msg(p, "§aPrisionero: ¡Gracias! He abierto la chimenea para ti.");
        sonido(lab.chimenea, SoundEvents.IRON_DOOR_OPEN);
        particulas(ParticleTypes.FIREWORK, lab.chimenea, 60);
    }

    // ---------- trampas, chimenea y efectos ----------
    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent.Post e) {
        ticks++;
        if (fiesta > 0 && lab != null && --fiesta % 8 == 0) cohete();
        if (!abiertos.isEmpty() && ticks >= cerrarEn) cerrarSecretos();
        if (!activo) return;

        if (cuenta > 0) {
            if (cuenta <= 100 && cuenta % 20 == 0) {
                for (ServerPlayer p : lab.level.players()) {
                    if (!jugadores.contains(p.getUUID())) continue;
                    titulo(p, "§e" + cuenta / 20, "§fPrepárate...");
                    sonido(p.blockPosition(), SoundEvents.BELL_BLOCK);
                }
            }
            if (--cuenta == 0) {
                soltarDuendes();
                for (ServerPlayer p : lab.level.players())
                    if (jugadores.contains(p.getUUID())) titulo(p, "§a¡CORRE!", "§cLos duendes están sueltos");
            }
        }

        // espirales en pedestales y chimenea, nieve cayendo y rastro de los duendes
        if (ticks % 2 == 0) {
            for (int i = 0; i < 3; i++) espiral(ParticleTypes.END_ROD, lab.pedestales.get(i), 0.9, i);
            espiral(ParticleTypes.FLAME, lab.chimenea, 0.6, 0);
            for (Entity en : entidades)
                if (en instanceof Duende) punto(ParticleTypes.WITCH, en.getX(), en.getY() + 0.1, en.getZ());
        }
        // columna de luz del color de cada llave
        if (ticks % 4 == 0) {
            int[] colores = {0xFF2838, 0x28DC60, 0xFFC828};
            for (int i = 0; i < 3; i++) {
                BlockPos p = lab.pedestales.get(i);
                int c = colores[llaves().indexOf(orden.get(i))];
                DustParticleOptions polvo = new DustParticleOptions(
                        new Vector3f((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F), 1.4F);
                lab.level.sendParticles(polvo, p.getX() + 0.5, p.getY() + 2.6, p.getZ() + 0.5, 6, 0.08, 0.9, 0.08, 0);
            }
        }
        if (ticks % 10 == 0) {
            particulas(ParticleTypes.CAMPFIRE_COSY_SMOKE, lab.chimenea.above(), 2);
            for (ServerPlayer p : lab.level.players())
                if (jugadores.contains(p.getUUID()))
                    lab.level.sendParticles(ParticleTypes.SNOWFLAKE, p.getX(), p.getY() + 2.5, p.getZ(), 12, 3, 0.3, 3, 0);
        }
        // latido cuando un duende esta cerca
        if (ticks % 20 == 0) {
            for (ServerPlayer p : lab.level.players()) {
                if (!jugadores.contains(p.getUUID())) continue;
                if (entidades.stream().anyMatch(en -> en instanceof Duende && en.distanceToSqr(p) < 100)) {
                    p.playNotifySound(SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 1F, 1F);
                    p.displayClientMessage(Component.literal("§4⚠ Un duende está cerca ⚠"), true);
                }
            }
        }
        if (ticks % 10 == 0) enviarHud();
        // camino de chispas de la jaula a la chimenea
        if (!libres.isEmpty() && ticks % 5 == 0) {
            Vec3 de = Vec3.atCenterOf(lab.candado.south()), a = Vec3.atCenterOf(lab.chimenea);
            for (int i = 0; i <= 8; i++) {
                Vec3 v = de.lerp(a, i / 8.0);
                punto(ParticleTypes.HAPPY_VILLAGER, v.x, lab.chimenea.getY() + 0.2, v.z);
            }
        }
        if (ticks % 4 != 0) return;

        for (ServerPlayer p : List.copyOf(lab.level.players())) {
            UUID id = p.getUUID();
            if (!jugadores.contains(id)) continue;
            BlockPos pos = p.blockPosition();
            if (lab.trampas.contains(pos) && ticks >= espera.getOrDefault(id, 0)) {
                espera.put(id, ticks + 100);
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 3));
                sonido(pos, SoundEvents.GLASS_BREAK);
                particulas(ParticleTypes.SNOWFLAKE, pos, 40);
                msg(p, "§b¡Trampa de hielo!");
            }
            if (libres.contains(id) && pos.equals(lab.meta)) {
                escapar(p);
                if (!activo) return;
            }
        }
    }

    private static void enviarHud() {
        for (ServerPlayer p : lab.level.players()) {
            if (!jugadores.contains(p.getUUID())) continue;
            boolean libre = libres.contains(p.getUUID());
            int tengo = 0;
            for (int i = 0; i < 3; i++)
                if (libre || p.getInventory().countItem(llaves().get(i)) > 0) tengo |= 1 << i;
            List<Integer> datos = new ArrayList<>(List.of(tengo, libre ? 1 : 0));
            List<BlockPos> metas = new ArrayList<>();
            for (Item llave : llaves()) metas.add(lab.pedestales.get(orden.indexOf(llave)));
            metas.add(lab.candado);
            metas.add(lab.chimenea);
            for (BlockPos b : metas) datos.addAll(List.of(b.getX(), b.getY(), b.getZ()));
            Red.enviar(p, Red.HUD, List.of(), datos);
        }
    }

    private static void escapar(ServerPlayer p) {
        jugadores.remove(p.getUUID());
        libres.remove(p.getUUID());
        clasificados.add(p.getGameProfile().getName());
        particulas(ParticleTypes.FIREWORK, lab.chimenea, 80);
        sonido(lab.chimenea, SoundEvents.FIREWORK_ROCKET_LAUNCH);
        p.setGameMode(GameType.SPECTATOR);
        actualizarBarra();
        titulo(p, "§6¡ESCAPASTE!", "§fPuesto #" + clasificados.size());
        anunciar("§6" + p.getGameProfile().getName() + " escapó (" + clasificados.size() + "/" + cupos + ")");
        for (int i = 0; i < 3; i++) cohete();
        if (clasificados.size() >= cupos) granFinal();
    }

    private static void cerrarSecretos() {
        if (lab != null) abiertos.forEach((p, s) -> lab.level.setBlock(p, s, 3));
        abiertos.clear();
    }

    @SubscribeEvent
    public void apagar(ServerStoppingEvent e) {
        terminar();
        lab = null;
    }
}
