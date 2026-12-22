package com.ikorex.laberinto;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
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
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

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

    private static Mapa lab;
    private static int eliminados;
    private static final Map<UUID, Integer> gracia = new HashMap<>();
    private static final List<long[]> forzados = new ArrayList<>();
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
        barra.setName(Component.literal("§c❄ §fEscaparon §a" + clasificados.size() + "/" + cupos
                + " §7| §fEn juego §e" + jugadores.size() + " §7| §fAtrapados §c" + eliminados + " §c❄"));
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

    /** Punto de inicio lo mas lejos posible de los jugadores. */
    private static BlockPos puntoLejano(Set<BlockPos> usados) {
        BlockPos mejor = null;
        double nota = -1;
        for (BlockPos b : lab.inicios) {
            if (usados.contains(b)) continue;
            double d = Double.MAX_VALUE;
            for (ServerPlayer p : lab.level.players())
                if (jugadores.contains(p.getUUID())) d = Math.min(d, p.distanceToSqr(Vec3.atBottomCenterOf(b)));
            for (BlockPos u : usados) d = Math.min(d, u.distSqr(b));
            if (d > nota) {
                nota = d;
                mejor = b;
            }
        }
        return mejor != null ? mejor : lab.inicios.get(0);
    }

    static BlockPos puntoPatrulla(Duende d) {
        if (!activo || lab.inicios.isEmpty()) return null;
        BlockPos p = null;
        for (int i = 0; i < 8; i++) {
            p = lab.inicios.get(d.getRandom().nextInt(lab.inicios.size()));
            double dist = d.distanceToSqr(Vec3.atBottomCenterOf(p));
            if (dist > 64 && dist < 784) break;
        }
        return p;
    }

    private static void soltar(Duende d, BlockPos p, String nombre) {
        d.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0, 0);
        d.setCustomName(Component.literal(nombre));
        agregar(d);
        particulas(ParticleTypes.LARGE_SMOKE, p, 60);
    }

    private static void soltarDuendes() {
        Set<BlockPos> usados = new HashSet<>();
        for (int i = 0; i < lab.duendes; i++) {
            BlockPos p = i < lab.duendesEn.size() ? lab.duendesEn.get(i) : puntoLejano(usados);
            usados.add(p);
            soltar(new Duende(LaberintoMod.DUENDE, lab.level), p, "§2Duende Gruñón");
        }
        for (int i = 0; i < lab.munecos; i++) {
            BlockPos p = i < lab.munecosEn.size() ? lab.munecosEn.get(i) : puntoLejano(usados);
            usados.add(p);
            soltar(new Muneco(LaberintoMod.MUNECO, lab.level), p, "§bMuñeco Gruñón");
        }
    }

    private static List<Item> llaves() {
        return List.of(LaberintoMod.LLAVE_ROJA, LaberintoMod.LLAVE_VERDE, LaberintoMod.LLAVE_DORADA);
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

    void registrar() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registros, entorno) -> comandos(dispatcher));
        ServerTickEvents.END_SERVER_TICK.register(this::tick);
        ServerLivingEntityEvents.ALLOW_DEATH.register((entidad, fuente, cantidad) -> muerte(entidad));
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entidad, fuente, cantidad) -> golpe(entidad, fuente));
        ServerPlayConnectionEvents.DISCONNECT.register((conexion, server) -> salida(conexion.player));
        ServerPlayConnectionEvents.JOIN.register((conexion, envio, server) -> entrada(conexion.player));
        UseBlockCallback.EVENT.register(this::bloque);
        UseEntityCallback.EVENT.register((jugador, mundo, mano, entidad, golpe) -> npc(jugador, mano, entidad, golpe == null));
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> apagar());
    }

    // ---------- comandos ----------
    private static final List<String> PUNTOS = List.of("pedestal1", "pedestal2", "pedestal3", "prisionero",
            "candado", "chimenea", "inicio", "duende", "muneco", "trampa", "puertafalsa", "secreto");

    private void comandos(CommandDispatcher<CommandSourceStack> dispatcher) {
        var marcar = Commands.literal("marcar").requires(s -> s.hasPermission(2));
        var borrar = Commands.literal("borrar").requires(s -> s.hasPermission(2));
        for (String punto : PUNTOS) {
            marcar.then(Commands.literal(punto).executes(c -> marcar(c.getSource(), punto)));
            borrar.then(Commands.literal(punto).executes(c -> borrar(c.getSource(), punto)));
        }
        dispatcher.register(Commands.literal("laberinto")
                .then(Commands.literal("detectar").requires(s -> s.hasPermission(2))
                        .executes(c -> detectar(c.getSource(), 64))
                        .then(Commands.argument("radio", IntegerArgumentType.integer(10, 150))
                                .executes(c -> detectar(c.getSource(), IntegerArgumentType.getInteger(c, "radio")))))
                .then(marcar)
                .then(borrar)
                .then(Commands.literal("mapa").requires(s -> s.hasPermission(2)).executes(c -> revisar(c.getSource())))
                .then(Commands.literal("mobs").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("duendes", IntegerArgumentType.integer(0, 12))
                                .then(Commands.argument("munecos", IntegerArgumentType.integer(0, 12))
                                        .executes(c -> {
                                            Mapa m = mapa(c.getSource());
                                            m.duendes = IntegerArgumentType.getInteger(c, "duendes");
                                            m.munecos = IntegerArgumentType.getInteger(c, "munecos");
                                            return guardar(c.getSource(), m, "Duendes: " + m.duendes + ", muñecos: " + m.munecos);
                                        }))))
                .then(Commands.literal("atrapado").requires(s -> s.hasPermission(2))
                        .then(Commands.literal("reaparecer").executes(c -> modo(c.getSource(), false)))
                        .then(Commands.literal("eliminar").executes(c -> modo(c.getSource(), true))))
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

    private static Mapa mapa(CommandSourceStack s) {
        if (lab == null) lab = Mapa.cargar(s.getLevel());
        return lab;
    }

    private static int guardar(CommandSourceStack s, Mapa m, String texto) {
        if (!m.guardar()) {
            s.sendFailure(Component.literal("No se pudo guardar el mapa en la carpeta del mundo."));
            return 0;
        }
        s.sendSuccess(() -> Component.literal(texto), true);
        return 1;
    }

    private static int modo(CommandSourceStack s, boolean elimina) {
        Mapa m = mapa(s);
        m.atraparElimina = elimina;
        return guardar(s, m, elimina ? "Si un duende te atrapa, quedas ELIMINADO."
                : "Si un duende te atrapa, reapareces en otro punto.");
    }

    private static int detectar(CommandSourceStack s, int radio) {
        terminar();
        Mapa m = mapa(s);
        m.level = s.getLevel();
        m.detectar(BlockPos.containing(s.getPosition()), radio);
        guardar(s, m, "§aDetectado: " + Arrays.stream(m.pedestal).filter(Objects::nonNull).count() + "/3 pedestales, "
                + m.inicios.size() + " puntos de inicio, " + m.trampas.size() + " trampas, "
                + m.secretos.size() + " bloques secretos, " + m.puertasFalsas.size() + " bloques de puerta falsa.");
        return revisar(s);
    }

    private static int revisar(CommandSourceStack s) {
        Mapa m = mapa(s);
        List<String> f = m.faltan();
        if (f.isEmpty()) {
            List<BlockPos> claves = new ArrayList<>(Arrays.asList(m.pedestal));
            claves.addAll(List.of(m.prision, m.candado, m.chimenea));
            for (BlockPos b : claves)
                m.level.sendParticles(ParticleTypes.END_ROD, b.getX() + 0.5, b.getY() + 2, b.getZ() + 0.5, 60, 0.1, 1.5, 0.1, 0);
            s.sendSuccess(() -> Component.literal("§aMapa listo. Usa /laberinto iniciar"), false);
            return 1;
        }
        s.sendFailure(Component.literal("Falta marcar: " + String.join(", ", f) + " (/laberinto marcar <nombre>)"));
        return 0;
    }

    private static int marcar(CommandSourceStack s, String punto) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = s.getPlayerOrException();
        Mapa m = mapa(s);
        m.level = s.getLevel();
        BlockPos pies = p.blockPosition();
        BlockPos mira = p.pick(8, 0, false) instanceof BlockHitResult h && h.getType() == HitResult.Type.BLOCK
                ? h.getBlockPos() : null;
        boolean deBloque = punto.startsWith("pedestal") || punto.equals("candado") || punto.equals("trampa")
                || punto.equals("puertafalsa") || punto.equals("secreto");
        if (deBloque && mira == null) {
            s.sendFailure(Component.literal("Mira el bloque (a menos de 8 bloques) y repite el comando."));
            return 0;
        }
        switch (punto) {
            case "pedestal1" -> m.pedestal[0] = mira;
            case "pedestal2" -> m.pedestal[1] = mira;
            case "pedestal3" -> m.pedestal[2] = mira;
            case "candado" -> m.candado = mira;
            case "prisionero" -> m.prision = pies;
            case "chimenea" -> m.chimenea = pies;
            case "inicio" -> m.inicios.add(pies);
            case "duende" -> m.duendesEn.add(pies);
            case "muneco" -> m.munecosEn.add(pies);
            case "trampa" -> m.trampas.add(mira.above());
            case "secreto" -> m.secretos.add(mira);
            default -> {
                m.puertasFalsas.add(mira);
                if (m.level.getBlockState(mira).getBlock() instanceof DoorBlock) {
                    m.puertasFalsas.add(m.level.getBlockState(mira).getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER
                            ? mira.above() : mira.below());
                }
            }
        }
        return guardar(s, m, "§aMarcado: " + punto);
    }

    private static int borrar(CommandSourceStack s, String punto) {
        Mapa m = mapa(s);
        switch (punto) {
            case "pedestal1" -> m.pedestal[0] = null;
            case "pedestal2" -> m.pedestal[1] = null;
            case "pedestal3" -> m.pedestal[2] = null;
            case "candado" -> m.candado = null;
            case "prisionero" -> m.prision = null;
            case "chimenea" -> m.chimenea = null;
            case "inicio" -> m.inicios.clear();
            case "duende" -> m.duendesEn.clear();
            case "muneco" -> m.munecosEn.clear();
            case "trampa" -> m.trampas.clear();
            case "secreto" -> m.secretos.clear();
            default -> m.puertasFalsas.clear();
        }
        return guardar(s, m, "Borrado: " + punto);
    }

    private static int iniciar(CommandSourceStack s, int n) {
        terminar();
        Mapa m = mapa(s);
        if (!m.faltan().isEmpty()) {
            s.sendFailure(Component.literal("Usa primero /laberinto detectar (dentro del mapa)."));
            return revisar(s);
        }
        List<ServerPlayer> lista = m.level.getServer().getPlayerList().getPlayers().stream()
                .filter(p -> !p.isCreative() && !p.isSpectator()).toList();
        if (lista.isEmpty()) {
            s.sendFailure(Component.literal("No hay jugadores en supervivencia o aventura."));
            return 0;
        }
        activo = true;
        cupos = n;
        orden.addAll(llaves());
        Collections.shuffle(orden);
        Collections.shuffle(lab.inicios);
        forzarChunks();

        // llave grande flotando sobre cada trono
        for (int i = 0; i < 3; i++) {
            BlockPos p = lab.pedestal[i];
            LlaveFlotante f = new LlaveFlotante(LaberintoMod.LLAVE_FLOTANTE, lab.level);
            f.moveTo(p.getX() + 0.5, p.getY() + 1.1, p.getZ() + 0.5, 0, 0);
            f.setColor(llaves().indexOf(orden.get(i)));
            agregar(f);
        }

        Prisionero pr = new Prisionero(LaberintoMod.PRISIONERO, lab.level);
        pr.moveTo(lab.prision.getX() + 0.5, lab.prision.getY(), lab.prision.getZ() + 0.5, 0, 0);
        pr.setCustomName(Component.literal("§6Prisionero Navideño"));
        pr.setCustomNameVisible(true);
        agregar(pr);
        prisionero = pr;

        int i = 0;
        for (ServerPlayer p : lista) {
            jugadores.add(p.getUUID());
            quitarLlaves(p);
            p.setGameMode(GameType.ADVENTURE);
            p.setHealth(p.getMaxHealth());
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

    /** Mantiene cargado el mapa para que no desaparezcan los personajes. */
    private static void forzarChunks() {
        List<BlockPos> todo = new ArrayList<>(lab.inicios);
        todo.addAll(Arrays.asList(lab.pedestal));
        todo.addAll(List.of(lab.prision, lab.chimenea));
        for (BlockPos b : todo) {
            int x = b.getX() >> 4, z = b.getZ() >> 4;
            if (lab.level.setChunkForced(x, z, true)) forzados.add(new long[]{x, z});
        }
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
        Agarre.limpiar();
        gracia.clear();
        eliminados = 0;
        if (lab != null) forzados.forEach(c -> lab.level.setChunkForced((int) c[0], (int) c[1], false));
        forzados.clear();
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

    static boolean cazable(ServerPlayer p) {
        return activo && cuenta == 0 && p.isAlive() && !p.isSpectator() && !p.isCreative()
                && jugadores.contains(p.getUUID()) && !Agarre.agarrado(p.getUUID())
                && ticks >= gracia.getOrDefault(p.getUUID(), 0);
    }

    static void congelado(ServerPlayer p) {
        if (!cazable(p)) return;
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 4));
        sonido(p.blockPosition(), SoundEvents.GLASS_BREAK);
        particulas(ParticleTypes.SNOWFLAKE, p.blockPosition(), 50);
        titulo(p, "§b❄ ¡Congelado! ❄", "§fEl muñeco de nieve te tocó");
    }

    static void atrapado(ServerPlayer p) {
        if (!cazable(p)) return;
        sonido(p.blockPosition(), SoundEvents.WITCH_CELEBRATE);
        titulo(p, "§4§l¡TE ATRAPÓ!", "§7Algo sale del suelo...");
        Agarre.iniciar(p, lab.atraparElimina);
    }

    /** La mano termino de arrastrar al jugador. */
    static void tragado(ServerPlayer p, boolean eliminar, Vec3 donde) {
        if (!activo || !jugadores.contains(p.getUUID())) return;
        p.removeEffect(MobEffects.DARKNESS);
        if (!eliminar) {
            gracia.put(p.getUUID(), ticks + 100);
            aparecer(p, lab.inicios.get(p.getRandom().nextInt(lab.inicios.size())));
            p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0));
            titulo(p, "§eDespiertas en otro lugar", "§fConservas tus llaves");
            return;
        }
        eliminar(p);
        p.teleportTo(lab.level, donde.x, donde.y + 2, donde.z, p.getYRot(), 30);
        titulo(p, "§4§lELIMINADO", "§7La oscuridad te tragó");
        anunciar("§8☠ §c" + p.getGameProfile().getName() + " §7fue arrastrado bajo la nieve");
        revisarFinal();
    }

    private static void eliminar(ServerPlayer p) {
        jugadores.remove(p.getUUID());
        libres.remove(p.getUUID());
        pendiente.remove(p.getUUID());
        eliminados++;
        quitarLlaves(p);
        p.setGameMode(GameType.SPECTATOR);
        actualizarBarra();
    }

    private static void revisarFinal() {
        if (activo && jugadores.isEmpty()) granFinal();
    }

    /** Morir en el evento no muestra la pantalla de muerte: sale la mano. */
    /** false = se cancela la muerte. */
    private boolean muerte(LivingEntity entidad) {
        if (!activo || !(entidad instanceof ServerPlayer p) || !jugadores.contains(p.getUUID())) return true;
        p.setHealth(p.getMaxHealth());
        p.clearFire();
        if (!Agarre.agarrado(p.getUUID())) titulo(p, "§4§lHAS MUERTO", "§7Algo sale del suelo...");
        // si cayo al vacio no hay suelo del que salga la mano
        if (p.getY() < lab.chimenea.getY() - 12) aparecer(p, lab.inicios.get(0));
        Agarre.iniciar(p, true);
        return false;
    }

    /** false = se cancela el daño. */
    private boolean golpe(LivingEntity entidad, DamageSource fuente) {
        if (!activo || !(entidad instanceof ServerPlayer p) || !jugadores.contains(p.getUUID())) return true;
        // sin PvP, y nada te dania mientras la mano te arrastra
        return !(fuente.getEntity() instanceof ServerPlayer) && !Agarre.agarrado(p.getUUID());
    }

    private void salida(ServerPlayer p) {
        if (!activo || !jugadores.contains(p.getUUID())) return;
        boolean muerto = Agarre.eliminaba(p.getUUID());
        Agarre.cancelar(p.getUUID());
        barra.removePlayer(p);
        if (muerto) {
            eliminar(p);
            revisarFinal();
        }
    }

    private void entrada(ServerPlayer p) {
        if (activo && jugadores.contains(p.getUUID())) barra.addPlayer(p);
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
        if (!p.blockPosition().closerThan(lab.pedestal[i], 7)) {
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
        LlaveFlotante premio = new LlaveFlotante(LaberintoMod.LLAVE_FLOTANTE, lab.level);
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
                c.getX() + r.nextInt(9) - 4, c.getY() + 6, c.getZ() + r.nextInt(9) - 4, pila));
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
    private InteractionResult bloque(Player jugador, Level mundo, InteractionHand mano, BlockHitResult golpe) {
        if (!activo || !(jugador instanceof ServerPlayer p) || !jugadores.contains(p.getUUID())) return InteractionResult.PASS;
        BlockPos pos = golpe.getBlockPos();
        if (Agarre.agarrado(p.getUUID())) return InteractionResult.FAIL;
        int pedestal = Arrays.asList(lab.pedestal).indexOf(pos);
        boolean falsa = lab.puertasFalsas.contains(pos);
        boolean secreto = lab.secretos.contains(pos);
        if (pos.equals(lab.candado)) {
            if (mano == InteractionHand.MAIN_HAND) liberar(p);
            return InteractionResult.SUCCESS;
        }
        if (pedestal < 0 && !falsa && !secreto) return InteractionResult.PASS;
        if (mano != InteractionHand.MAIN_HAND) return InteractionResult.SUCCESS;

        if (pedestal >= 0) {
            if (p.getInventory().countItem(orden.get(pedestal)) > 0) {
                msg(p, "Ya tienes esta llave.");
                return InteractionResult.SUCCESS;
            }
            preguntar(p, pedestal);
        } else if (falsa) {
            sonido(pos, SoundEvents.CHEST_LOCKED);
            particulas(ParticleTypes.SMOKE, pos, 20);
            p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0));
            msg(p, "§c¡Puerta falsa!");
        } else {
            // abre la seccion tocada (hasta 2 bloques alrededor) durante 5 segundos
            for (BlockPos s : lab.secretos) {
                if (Math.abs(s.getX() - pos.getX()) <= 2 && Math.abs(s.getZ() - pos.getZ()) <= 2
                        && !lab.level.getBlockState(s).isAir()) {
                    abiertos.put(s, lab.level.getBlockState(s));
                    lab.level.setBlock(s, Blocks.AIR.defaultBlockState(), 3);
                    particulas(ParticleTypes.CLOUD, s, 8);
                }
            }
            cerrarEn = ticks + 100;
            sonido(pos, SoundEvents.PISTON_CONTRACT);
        }
        return InteractionResult.SUCCESS;
    }

    /** El cliente manda dos paquetes por clic; solo se actua con el segundo para no repetir mensajes. */
    private InteractionResult npc(Player jugador, InteractionHand mano, Entity objetivo, boolean actuar) {
        if (!(objetivo instanceof Prisionero) || !(jugador instanceof ServerPlayer p)) return InteractionResult.PASS;
        if (actuar && mano == InteractionHand.MAIN_HAND && activo && jugadores.contains(p.getUUID())) liberar(p);
        return InteractionResult.SUCCESS;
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
        Prisionero guia = new Prisionero(LaberintoMod.PRISIONERO, lab.level);
        guia.saltar(Vec3.atBottomCenterOf(frenteJaula()), Vec3.atBottomCenterOf(lab.chimenea));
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

    /** El bloque libre delante del candado, del lado contrario al prisionero. */
    private static BlockPos frenteJaula() {
        int dx = Integer.signum(lab.candado.getX() - lab.prision.getX());
        int dz = Integer.signum(lab.candado.getZ() - lab.prision.getZ());
        return new BlockPos(lab.candado.getX() + dx, lab.prision.getY(), lab.candado.getZ() + dz);
    }

    // ---------- trampas, chimenea y efectos ----------
    private void tick(MinecraftServer server) {
        ticks++;
        if (activo) Agarre.tick(server);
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
                    if (jugadores.contains(p.getUUID())) titulo(p, "§a§l¡CORRE!", "§cLos duendes están sueltos");
            }
        }

        // espirales en pedestales y chimenea, nieve cayendo y rastro de los duendes
        if (ticks % 2 == 0) {
            for (int i = 0; i < 3; i++) espiral(ParticleTypes.END_ROD, lab.pedestal[i], 0.9, i);
            espiral(ParticleTypes.FLAME, lab.chimenea, 0.6, 0);
            for (Entity en : entidades)
                if (en.getClass() == Duende.class) punto(ParticleTypes.WITCH, en.getX(), en.getY() + 0.1, en.getZ());
        }
        // columna de luz del color de cada llave
        if (ticks % 4 == 0) {
            int[] colores = {0xFF2838, 0x28DC60, 0xFFC828};
            for (int i = 0; i < 3; i++) {
                BlockPos p = lab.pedestal[i];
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
                if (entidades.stream().anyMatch(en -> en.getClass() == Duende.class && en.distanceToSqr(p) < 100)) {
                    p.playNotifySound(SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 1F, 1F);
                    p.displayClientMessage(Component.literal("§4⚠ Un duende está cerca ⚠"), true);
                }
            }
        }
        if (ticks % 10 == 0) enviarHud();
        // camino de chispas de la jaula a la chimenea
        if (!libres.isEmpty() && ticks % 5 == 0) {
            Vec3 de = Vec3.atCenterOf(frenteJaula()), a = Vec3.atCenterOf(lab.chimenea);
            for (int i = 0; i <= 8; i++) {
                Vec3 v = de.lerp(a, i / 8.0);
                punto(ParticleTypes.HAPPY_VILLAGER, v.x, lab.chimenea.getY() + 0.2, v.z);
            }
        }
        if (ticks % 4 != 0) return;

        for (ServerPlayer p : List.copyOf(lab.level.players())) {
            UUID id = p.getUUID();
            if (!jugadores.contains(id) || Agarre.agarrado(id)) continue;
            BlockPos pos = p.blockPosition();
            if (lab.trampas.contains(pos) && ticks >= espera.getOrDefault(id, 0)) {
                espera.put(id, ticks + 100);
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 3));
                sonido(pos, SoundEvents.GLASS_BREAK);
                particulas(ParticleTypes.SNOWFLAKE, pos, 40);
                msg(p, "§b¡Trampa de hielo!");
            }
            if (libres.contains(id) && pos.equals(lab.chimenea)) {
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
            for (Item llave : llaves()) metas.add(lab.pedestal[orden.indexOf(llave)]);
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
        else revisarFinal();
    }

    private static void cerrarSecretos() {
        if (lab != null) abiertos.forEach((p, s) -> lab.level.setBlock(p, s, 3));
        abiertos.clear();
    }

    private void apagar() {
        terminar();
        fiesta = 0;
        lab = null;
    }
}
