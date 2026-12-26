package com.ikorex.laberinto;

import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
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
    private static final int JUEGOS = 6;
    private static final Map<UUID, Integer> abierto = new HashMap<>();
    private static final Map<UUID, Integer> bloqueo = new HashMap<>();
    private static final Set<UUID> listos = new HashSet<>();
    private static boolean esperando;
    private static int limite;
    private static int fiesta;

    private static Mapa lab;
    // llaves grandes de los pedestales y las que ya tomo alguien (dejan de verse para todos)
    private static final Entity[] tronos = new Entity[3];
    private static final Set<Integer> tomadas = new HashSet<>();
    // llaves colectivas, por color: 0 en su pedestal, 1 la lleva alguien, 2 entregada
    private static final int[] estado = new int[3];
    private static final UUID[] dueno = new UUID[3];
    private static final String[] portador = {"", "", ""};
    private static boolean abierta;
    // purga: empieza cuando se abre la chimenea
    private static int purgaSegundos = 120;
    private static int purgaTotal, purgaQueda, siguiente;
    // reloj de las llaves: si llega a 0 antes de abrir la chimenea, todos caen
    private static int llavesSegundos = 300;
    private static int llavesTotal, llavesQueda;
    private static boolean sinTiempo;
    // tope de la ejecucion: si algo se traba, la ronda se cierra igual
    private static int finForzado;
    private static final ResourceLocation QUIETO =
            ResourceLocation.fromNamespaceAndPath("laberinto_navidad", "quieto");
    private static boolean ejecutando;
    private static final Deque<UUID> condenados = new ArrayDeque<>();
    private static final Set<UUID> mirones = new HashSet<>();
    private static final SoundEvent SONIDO_PURGA = SoundEvent.createVariableRangeEvent(
            ResourceLocation.fromNamespaceAndPath("laberinto_navidad", "purga"));
    private static int eliminados;
    private static final List<String> caidos = new ArrayList<>();
    private static final List<long[]> forzados = new ArrayList<>();
    private static boolean activo;
    private static int cupos = 30;
    private static int ticks;
    private static final Set<UUID> jugadores = new HashSet<>();
    private static final List<String> clasificados = new ArrayList<>();
    private static final Map<UUID, Integer> inicioJuego = new HashMap<>();
    private static final Map<UUID, Integer> espera = new HashMap<>();
    private static final List<Item> orden = new ArrayList<>();
    private static final List<Entity> entidades = new ArrayList<>();
    private static final Map<BlockPos, BlockState> abiertos = new HashMap<>();
    private static int cerrarEn;
    private static int cuenta;
    private static final Map<UUID, Vec3> anclas = new HashMap<>();
    private static Prisionero prisionero;
    private static void titulo(ServerPlayer p, String grande, String chico) {
        Red.aviso(p, Red.GRANDE, 3, grande, chico);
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

    /** Punto al azar de todo el mapa, lejos de los jugadores y de los otros mobs. */
    private static BlockPos puntoAleatorio(Set<BlockPos> usados) {
        List<BlockPos> puntos = new ArrayList<>(lab.inicios);
        Collections.shuffle(puntos);
        // si el mapa es pequeño, se va permitiendo menos distancia
        for (int lejos = 14; lejos >= 6; lejos -= 4) {
            int minimo = lejos * lejos;
            for (BlockPos b : puntos) {
                if (usados.stream().anyMatch(u -> u.distSqr(b) < minimo)) continue;
                if (lab.level.players().stream().anyMatch(p -> jugadores.contains(p.getUUID())
                        && p.distanceToSqr(Vec3.atBottomCenterOf(b)) < minimo)) continue;
                return b;
            }
        }
        return puntoLejano(usados);
    }

    private static void soltarDuendes() {
        int duendes = lab.duendes, munecos = lab.munecos;
        if (lab.mobsAuto) {
            // 1 duende cada 5 jugadores y 1 muñeco cada 8, con tope para no saturar
            int n = Math.max(1, jugadores.size());
            int espacio = Math.max(1, lab.inicios.size() / 6);
            duendes = Math.min(Math.min((n + 4) / 5, 10), espacio);
            munecos = Math.min(Math.min((n + 7) / 8, 8), espacio);
        }
        Set<BlockPos> usados = new HashSet<>();
        for (int i = 0; i < duendes; i++) {
            BlockPos p = !lab.mobsAuto && i < lab.duendesEn.size() ? lab.duendesEn.get(i) : puntoAleatorio(usados);
            usados.add(p);
            soltar(new Duende(LaberintoMod.DUENDE, lab.level), p, "§2Duende Gruñón");
        }
        for (int i = 0; i < munecos; i++) {
            BlockPos p = !lab.mobsAuto && i < lab.munecosEn.size() ? lab.munecosEn.get(i) : puntoAleatorio(usados);
            usados.add(p);
            soltar(new Muneco(LaberintoMod.MUNECO, lab.level), p, "§bMuñeco Gruñón");
        }
    }

    private static List<Item> llaves() {
        return List.of(LaberintoMod.LLAVE_ROJA, LaberintoMod.LLAVE_VERDE, LaberintoMod.LLAVE_DORADA);
    }

    private static void msg(ServerPlayer p, String texto) {
        Red.aviso(p, Red.NOTA, 3, texto);
    }

    private static void anunciar(String texto) {
        for (ServerPlayer p : lab.level.getServer().getPlayerList().getPlayers()) Red.aviso(p, Red.LATERAL, 5, texto);
    }

    private static void sonido(BlockPos p, SoundEvent s) {
        lab.level.playSound(null, p, s, SoundSource.PLAYERS, 1F, 1F);
    }

    private static void particulas(ParticleOptions tipo, BlockPos p, int cantidad) {
        lab.level.sendParticles(tipo, p.getX() + 0.5, p.getY() + 1, p.getZ() + 0.5, cantidad, 0.4, 0.6, 0.4, 0.02);
    }

    void registrar() {
        Navidad.registrar();
        ServerPlayNetworking.registerGlobalReceiver(Red.Respuesta.CANAL,
                (r, contexto) -> respuesta(contexto.player(), r.accion(), r.valor()));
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
    private void comandos(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("laberinto")
                .then(Commands.literal("detectar").requires(s -> s.hasPermission(2))
                        .executes(c -> detectar(c.getSource(), 64))
                        .then(Commands.argument("radio", IntegerArgumentType.integer(10, 150))
                                .executes(c -> detectar(c.getSource(), IntegerArgumentType.getInteger(c, "radio")))))
                .then(Commands.literal("panel").requires(s -> s.hasPermission(2)).executes(c -> panel(c.getSource())))
                .then(Commands.literal("purga").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("segundos", IntegerArgumentType.integer(10, 900))
                                .executes(c -> {
                                    purgaSegundos = IntegerArgumentType.getInteger(c, "segundos");
                                    c.getSource().sendSuccess(() -> Component.literal("La purga durará " + purgaSegundos + " s"), true);
                                    return 1;
                                })))
                .then(Commands.literal("llaves").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("segundos", IntegerArgumentType.integer(30, 1800))
                                .executes(c -> {
                                    llavesSegundos = IntegerArgumentType.getInteger(c, "segundos");
                                    c.getSource().sendSuccess(() -> Component.literal("Tiempo para las llaves: " + llavesSegundos + " s"), true);
                                    return 1;
                                })))
                .then(Commands.literal("staff").requires(s -> s.hasPermission(2))
                        .executes(c -> {
                            Staff.vestir(c.getSource().getPlayerOrException());
                            return 1;
                        })
                        .then(Commands.argument("jugadores", net.minecraft.commands.arguments.EntityArgument.players())
                                .executes(c -> {
                                    var lista = net.minecraft.commands.arguments.EntityArgument.getPlayers(c, "jugadores");
                                    lista.forEach(Staff::vestir);
                                    return lista.size();
                                })))
                .then(Commands.literal("mapa").requires(s -> s.hasPermission(2)).executes(c -> revisar(c.getSource())))
                .then(Commands.literal("mobs").requires(s -> s.hasPermission(2))
                        .then(Commands.literal("auto").executes(c -> {
                            Mapa m = mapa(c.getSource());
                            m.mobsAuto = true;
                            return guardar(c.getSource(), m, "Mobs automáticos según los jugadores");
                        }))
                        .then(Commands.argument("duendes", IntegerArgumentType.integer(0, 12))
                                .then(Commands.argument("munecos", IntegerArgumentType.integer(0, 12))
                                        .executes(c -> {
                                            Mapa m = mapa(c.getSource());
                                            m.duendes = IntegerArgumentType.getInteger(c, "duendes");
                                            m.munecos = IntegerArgumentType.getInteger(c, "munecos");
                                            m.mobsAuto = false;
                                            return guardar(c.getSource(), m, "Duendes: " + m.duendes + ", muñecos: " + m.munecos);
                                        }))))
                .then(Commands.literal("iniciar").requires(s -> s.hasPermission(2))
                        .executes(c -> iniciar(c.getSource(), 0))
                        .then(Commands.argument("cupos", IntegerArgumentType.integer(1, 200))
                                .executes(c -> iniciar(c.getSource(), IntegerArgumentType.getInteger(c, "cupos")))))
                .then(Commands.literal("detener").requires(s -> s.hasPermission(2)).executes(c -> {
                    terminar();
                    c.getSource().sendSuccess(() -> Component.literal("Evento detenido."), true);
                    return 1;
                })));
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

    // ---------- panel: la unica forma de marcar el mapa ----------
    /** Mismo orden que los botones del panel. */
    private static final String[] PUNTOS = {"Pedestal 1", "Pedestal 2", "Pedestal 3", "Candado", "Prisionero",
            "Chimenea", "Inicio", "Duende", "Muñeco", "Trampa", "Puerta falsa", "Secreto"};

    /** Abre el panel con el estado actual del mapa. */
    private static int panel(CommandSourceStack s) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = s.getPlayerOrException();
        mapa(s);
        enviarPanel(p, "§7Bloques: míralos. Lugares: párate encima.");
        return 1;
    }

    private static void enviarPanel(ServerPlayer p, String mensaje) {
        Mapa m = lab;
        List<String> falta = m.faltan();
        String estado = falta.isEmpty() ? "§a¡Listo para iniciar!" : "§eFalta: " + String.join(", ", falta);
        Red.enviar(p, Red.PANEL, List.of(mensaje, estado), List.of(
                m.pedestal[0] != null ? 1 : 0, m.pedestal[1] != null ? 1 : 0, m.pedestal[2] != null ? 1 : 0,
                m.candado != null ? 1 : 0, m.prision != null ? 1 : 0, m.chimenea != null ? 1 : 0,
                m.inicios.size(), m.duendesEn.size(), m.munecosEn.size(), m.trampas.size(),
                m.puertasFalsas.size(), m.secretos.size()));
    }

    /** Un clic en el panel. */
    private static void accionPanel(ServerPlayer p, int accion, int valor) {
        if (!p.hasPermissions(2)) return;
        if (lab == null) lab = Mapa.cargar(p.serverLevel());
        String mensaje;
        if (activo) {
            enviarPanel(p, "§cHay un evento en curso: pulsa Detener antes de cambiar el mapa.");
            return;
        }
        if (accion == Red.DETECTAR) {
            terminar();
            lab.level = p.serverLevel();
            lab.detectar(p.blockPosition(), 64);
            mensaje = "§aDetectado. Puntos de inicio: " + lab.inicios.size();
        } else if (valor < 0 || valor >= PUNTOS.length) {
            return;
        } else if (accion == Red.BORRAR) {
            borrar(valor);
            mensaje = "§eBorrado: " + PUNTOS[valor];
        } else if (lab.level != p.serverLevel() && lab.pedestal[0] != null) {
            mensaje = "§cEl mapa marcado está en otra dimensión. Borra esas marcas primero.";
        } else {
            lab.level = p.serverLevel();
            mensaje = marcar(p, valor);
        }
        if (!lab.guardar()) mensaje = "§cNo se pudo guardar en la carpeta del mundo.";
        enviarPanel(p, mensaje);
    }

    private static String marcar(ServerPlayer p, int punto) {
        ServerLevel level = p.serverLevel();
        BlockPos mira = p.pick(12, 0, false) instanceof BlockHitResult h && h.getType() == HitResult.Type.BLOCK
                ? h.getBlockPos() : null;
        // si esta volando, el punto se baja hasta el suelo
        BlockPos pies = p.blockPosition();
        for (int i = 0; i < 10 && level.getBlockState(pies.below()).getCollisionShape(level, pies.below()).isEmpty(); i++)
            pies = pies.below();
        boolean deBloque = punto <= 3 || punto >= 9;
        if (deBloque && mira == null) return "§cMira un bloque (a menos de 12) y vuelve a intentarlo.";
        if (punto <= 2) {
            BlockPos sitio = colocarPedestal(level, mira);
            for (int i = 0; i < 3; i++)
                if (i != punto && sitio.equals(lab.pedestal[i])) return "§cEse bloque ya es el " + PUNTOS[i] + ".";
            lab.pedestal[punto] = sitio;
        }
        switch (punto) {
            case 3 -> lab.candado = mira;
            case 4 -> lab.prision = pies;
            case 5 -> lab.chimenea = pies;
            case 6 -> lab.inicios.add(pies);
            case 7 -> lab.duendesEn.add(pies);
            case 8 -> lab.munecosEn.add(pies);
            case 9 -> lab.trampas.add(mira.above());
            case 10 -> {
                lab.puertasFalsas.add(mira);
                BlockState puerta = level.getBlockState(mira);
                if (puerta.getBlock() instanceof DoorBlock)
                    lab.puertasFalsas.add(puerta.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER
                            ? mira.above() : mira.below());
            }
            case 11 -> lab.secretos.add(mira);
            default -> {
            }
        }
        return "§aMarcado: " + PUNTOS[punto];
    }

    private static void borrar(int punto) {
        switch (punto) {
            case 0, 1, 2 -> lab.pedestal[punto] = null;
            case 3 -> lab.candado = null;
            case 4 -> lab.prision = null;
            case 5 -> lab.chimenea = null;
            case 6 -> lab.inicios.clear();
            case 7 -> lab.duendesEn.clear();
            case 8 -> lab.munecosEn.clear();
            case 9 -> lab.trampas.clear();
            case 10 -> lab.puertasFalsas.clear();
            default -> lab.secretos.clear();
        }
    }

    /** Si se miro el suelo o una pared, pone un pedestal encima; si ya es un pedestal o trono, lo respeta. */
    private static BlockPos colocarPedestal(ServerLevel level, BlockPos mira) {
        BlockState e = level.getBlockState(mira);
        if (Mapa.esPedestal(e) || !e.isCollisionShapeFullBlock(level, mira)) return mira;
        BlockPos arriba = mira.above();
        if (Mapa.esPedestal(level.getBlockState(arriba))) return arriba;
        if (!level.getBlockState(arriba).canBeReplaced()) return mira;
        level.setBlock(arriba, Navidad.PEDESTAL.defaultBlockState(), 3);
        return arriba;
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
        s.sendFailure(Component.literal("Falta marcar en /laberinto panel: " + String.join(", ", f)));
        return 0;
    }

    private static int iniciar(CommandSourceStack s, int n) {
        terminar();
        Mapa m = mapa(s);
        if (!m.faltan().isEmpty()) return revisar(s);
        if (m.inicios.isEmpty()) {
            m.buscarInicios(100);
            if (m.inicios.isEmpty()) {
                s.sendFailure(Component.literal("No encontré pasillos cerca de los pedestales. Marca puntos de Inicio en el panel."));
                return 0;
            }
            m.guardar();
        }
        List<ServerPlayer> lista = m.level.getServer().getPlayerList().getPlayers().stream()
                .filter(p -> !p.isCreative() && !p.isSpectator()).toList();
        if (lista.isEmpty()) {
            s.sendFailure(Component.literal("No hay jugadores en supervivencia o aventura."));
            return 0;
        }
        if (n == 0) n = (lista.size() * 2 + 2) / 3; // sin numero: pasan 2 de cada 3 (60 -> 40)
        // en pacifico los mobs no pueden atacar jugadores
        if (m.level.getDifficulty() == Difficulty.PEACEFUL) m.level.getServer().setDifficulty(Difficulty.EASY, true);
        final int total = n;
        activo = true;
        esperando = true;
        limite = ticks + 500; // la partida empieza 25 s despues de mostrar el tutorial
        cupos = n;
        orden.addAll(llaves());
        Collections.shuffle(orden);
        Collections.shuffle(lab.inicios);
        forzarChunks();

        // llave grande flotando sobre cada trono
        for (int i = 0; i < 3; i++) {
            // si el pedestal marcado esta vacio, se coloca uno
            if (lab.level.getBlockState(lab.pedestal[i]).isAir())
                lab.level.setBlock(lab.pedestal[i], Navidad.PEDESTAL.defaultBlockState(), 3);
            ponerLlave(i);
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
        }

        lista.forEach(p -> {
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 2000, 7));
            Red.enviar(p, Red.TUTORIAL, List.of(), List.of());
        });
        s.sendSuccess(() -> Component.literal("Evento iniciado con " + lista.size() + " jugadores, " + total + " cupos."), true);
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

    private static void ponerLlave(int i) {
        BlockPos p = lab.pedestal[i];
        LlaveFlotante f = new LlaveFlotante(LaberintoMod.LLAVE_FLOTANTE, lab.level);
        f.moveTo(p.getX() + 0.5, p.getY() + 1.1, p.getZ() + 0.5, 0, 0);
        f.setColor(llaves().indexOf(orden.get(i)));
        agregar(f);
        tronos[i] = f;
    }

    /** Si quien lleva una llave cae o se desconecta, la llave vuelve a su pedestal. */
    private static void devolver(UUID id) {
        for (int c = 0; c < 3; c++) {
            if (estado[c] != 1 || !id.equals(dueno[c])) continue;
            estado[c] = 0;
            dueno[c] = null;
            portador[c] = "";
            int i = orden.indexOf(llaves().get(c));
            tomadas.remove(i);
            ponerLlave(i);
            anunciar("§eUna llave volvió a su pedestal");
        }
    }

    private static void terminar() {
        if (lab != null && lab.level != null) {
            for (ServerPlayer p : lab.level.getServer().getPlayerList().getPlayers()) {
                frenar(p, false);
                quitarLlaves(p);
                if ((esperando || ejecutando) && jugadores.contains(p.getUUID())) p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            }
        }
        activo = false;
        esperando = false;
        ejecutando = false;
        purgaTotal = purgaQueda = 0;
        llavesTotal = llavesQueda = 0;
        sinTiempo = false;
        condenados.clear();
        mirones.clear();
        tomadas.clear();
        Arrays.fill(tronos, null);
        Arrays.fill(estado, 0);
        Arrays.fill(dueno, null);
        Arrays.fill(portador, "");
        abierta = false;
        listos.clear();
        abierto.clear();
        fiesta = 0;
        bloqueo.clear();
        cuenta = 0;
        anclas.clear();
        entidades.forEach(Entity::discard);
        entidades.clear();
        cerrarSecretos();
        jugadores.clear();
        clasificados.clear();
        Agarre.limpiar();
        eliminados = 0;
        caidos.clear();
        if (lab != null) forzados.forEach(c -> lab.level.setChunkForced((int) c[0], (int) c[1], false));
        forzados.clear();
        inicioJuego.clear();
        espera.clear();
        orden.clear();
    }

    /** Deja al jugador clavado: sin caminar, correr ni saltar. */
    private static void frenar(ServerPlayer p, boolean quieto) {
        for (var atributo : List.of(Attributes.MOVEMENT_SPEED, Attributes.JUMP_STRENGTH)) {
            var valor = p.getAttribute(atributo);
            if (valor == null) continue;
            if (!quieto) valor.removeModifier(QUIETO);
            else if (!valor.hasModifier(QUIETO))
                valor.addTransientModifier(new AttributeModifier(QUIETO, -1.0,
                        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    private static void aparecer(ServerPlayer p, BlockPos pos) {
        p.teleportTo(lab.level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, p.getYRot(), 0);
    }

    private static void quitarLlaves(ServerPlayer p) {
        p.getInventory().clearOrCountMatchingItems(st -> llaves().contains(st.getItem()), -1,
                p.inventoryMenu.getCraftSlots());
    }

    static boolean cazable(ServerPlayer p) {
        return activo && !esperando && !ejecutando && !enMiniJuego(p.getUUID()) && cuenta == 0 && p.isAlive() && !p.isSpectator() && !p.isCreative()
                && jugadores.contains(p.getUUID()) && !Agarre.agarrado(p.getUUID()) && !Agarre.inmune(p);
    }

    /** Protegido mientras resuelve un mini juego (maximo 60 s, para que no sirva de escondite). */
    private static boolean enMiniJuego(UUID id) {
        return abierto.containsKey(id) && ticks - inicioJuego.getOrDefault(id, 0) < 1200;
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
        Agarre.iniciar(p, true);
        Agarre.permitirEscape(p);
    }

    /** La mano termino de arrastrar al jugador. */
    static void tragado(ServerPlayer p, boolean eliminar, Vec3 donde) {
        if (!activo || !jugadores.contains(p.getUUID())) return;
        p.removeEffect(MobEffects.DARKNESS);
        eliminar(p);
        p.teleportTo(lab.level, donde.x, donde.y + 2, donde.z, p.getYRot(), 30);
        titulo(p, "§4§lELIMINADO", "§7La oscuridad te tragó");
        anunciar("§8☠ §c" + p.getGameProfile().getName() + " §7fue arrastrado bajo la nieve");
        revisarFinal();
    }

    private static void eliminar(ServerPlayer p) {
        jugadores.remove(p.getUUID());
        devolver(p.getUUID());
        abierto.remove(p.getUUID());
        eliminados++;
        caidos.add(p.getGameProfile().getName());
        mirones.add(p.getUUID());
        quitarLlaves(p);
        p.setGameMode(GameType.SPECTATOR);
        enviarHud();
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
        // si cayo al vacio no hay suelo del que salga la mano
        if (p.getY() < lab.chimenea.getY() - 12) aparecer(p, lab.inicios.get(0));
        Agarre.iniciar(p, true);
        return false;
    }

    /** false = se cancela el daño. */
    private boolean golpe(LivingEntity entidad, DamageSource fuente) {
        if (!activo || !(entidad instanceof ServerPlayer p) || !jugadores.contains(p.getUUID())) return true;
        // sin PvP, y nada te dania mientras la mano te arrastra
        // ningun mob ni jugador puede hacer daño durante el evento
        return !(fuente.getEntity() instanceof Player) && !(fuente.getEntity() instanceof Mob)
                && !Agarre.agarrado(p.getUUID());
    }

    private void salida(ServerPlayer p) {
        if (!activo || !jugadores.contains(p.getUUID())) return;
        boolean muerto = Agarre.eliminaba(p.getUUID());
        Agarre.cancelar(p.getUUID());
        abierto.remove(p.getUUID());
        devolver(p.getUUID());
        if (muerto) {
            eliminar(p);
            revisarFinal();
        }
    }

    private void entrada(ServerPlayer p) {
        if (!activo) {
            quitarLlaves(p);
            return;
        }
        if (jugadores.contains(p.getUUID())) {
            listos.add(p.getUUID());
            quitarLlaves(p); // si salio con una llave, esta ya volvio a su pedestal
        }
    }

    private static void abrirJuego(ServerPlayer p, int pedestal) {
        UUID id = p.getUUID();
        if (ticks < bloqueo.getOrDefault(id, 0)) {
            msg(p, "§cEspera " + ((bloqueo.get(id) - ticks) / 20 + 1) + " s para volver a intentar");
            return;
        }
        abierto.put(id, pedestal);
        inicioJuego.put(id, ticks);
        // cada pedestal tiene un mini juego distinto, repartido segun el jugador
        int juego = (pedestal + Math.floorMod(id.hashCode(), JUEGOS)) % JUEGOS;
        Red.enviar(p, Red.JUEGO, List.of(), List.of(juego, p.getRandom().nextInt(1_000_000)));
        sonido(p.blockPosition(), SoundEvents.BELL_BLOCK);
    }

    private static void respuesta(ServerPlayer p, int accion, int valor) {
        if (accion == Red.MARCAR || accion == Red.BORRAR || accion == Red.DETECTAR) {
            accionPanel(p, accion, valor);
            return;
        }
        UUID id = p.getUUID();
        if (!activo || !jugadores.contains(id)) return;
        if (accion == Red.LISTO) {
            listos.add(id);
            return;
        }
        if (accion == Red.SOLTAR) {
            if (Agarre.soltar(p)) {
                titulo(p, "§a§l¡Te soltaste!", "§fTienes 5 segundos para huir");
                anunciar("§a✦ §f" + p.getGameProfile().getName() + " §7escapó de la mano");
            }
            return;
        }
        Integer i = abierto.remove(id);
        if (i == null || Agarre.agarrado(id)) return;
        if (!p.blockPosition().closerThan(lab.pedestal[i], 7)) {
            msg(p, "§cQuédate junto al pedestal para jugar");
            return;
        }
        if (valor != 1 || ticks - inicioJuego.getOrDefault(id, ticks) < 40) {
            bloqueo.put(id, ticks + 100);
            sonido(p.blockPosition(), SoundEvents.WITCH_CELEBRATE);
            titulo(p, "§c✘ Fallaste", "§7El pedestal se enfría 5 segundos");
            return;
        }
        if (tomadas.contains(i)) {
            msg(p, "§eOtro jugador llegó primero. ¡Busca otro pedestal!");
            return;
        }
        Item llave = orden.get(i);
        int color = llaves().indexOf(llave);
        tomadas.add(i);
        if (tronos[i] != null) tronos[i].discard();
        estado[color] = 1;
        dueno[color] = id;
        portador[color] = p.getGameProfile().getName();
        p.getInventory().add(new ItemStack(llave));
        // los demas que estaban jugando por esta llave salen del mini juego
        for (UUID otro : List.copyOf(abierto.keySet())) {
            if (!abierto.get(otro).equals(i)) continue;
            abierto.remove(otro);
            ServerPlayer o = p.getServer().getPlayerList().getPlayer(otro);
            if (o != null) {
                Red.enviar(o, Red.CERRAR, List.of(), List.of());
                msg(o, "§e" + p.getGameProfile().getName() + " consiguió la llave antes");
            }
        }
        titulo(p, "§6✦ ¡Tienes una llave! ✦", "§fSigue la flecha hasta el prisionero");
        anunciar("§6✦ §f" + p.getGameProfile().getName() + " §7encontró una llave");
        sonido(p.blockPosition(), SoundEvents.PLAYER_LEVELUP);
        animarLlave(p, color);
        particulas(ParticleTypes.TOTEM_OF_UNDYING, p.blockPosition(), 40);
        enviarHud();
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
        for (ServerPlayer p : lab.level.getServer().getPlayerList().getPlayers()) {
            int puesto = clasificados.indexOf(p.getGameProfile().getName()) + 1;
            if (jugadores.contains(p.getUUID())) p.setGameMode(GameType.SPECTATOR);
            // 3 portadores de llaves y despues los clasificados en orden
            List<String> textos = new ArrayList<>(Arrays.asList(portador));
            textos.addAll(clasificados);
            textos.addAll(caidos);
            Red.enviar(p, Red.FINAL, textos, List.of(puesto, eliminados, clasificados.size()));
        }
        sonido(lab.chimenea, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE);
        terminar();
        fiesta = 200;
    }

    // ---------- interacciones ----------
    private InteractionResult bloque(Player jugador, Level mundo, InteractionHand mano, BlockHitResult golpe) {
        if (!activo || !(jugador instanceof ServerPlayer p) || !jugadores.contains(p.getUUID())) return InteractionResult.PASS;
        if (ejecutando) return InteractionResult.FAIL;
        BlockPos pos = golpe.getBlockPos();
        if (Agarre.agarrado(p.getUUID())) return InteractionResult.FAIL;
        int pedestal = Arrays.asList(lab.pedestal).indexOf(pos);
        boolean falsa = lab.puertasFalsas.contains(pos);
        boolean secreto = lab.secretos.contains(pos);
        if (pos.equals(lab.candado)) {
            if (mano == InteractionHand.MAIN_HAND) entregar(p);
            return InteractionResult.SUCCESS;
        }
        if (pedestal < 0 && !falsa && !secreto) return InteractionResult.PASS;
        if (mano != InteractionHand.MAIN_HAND) return InteractionResult.SUCCESS;

        if (pedestal >= 0) {
            if (esperando) {
                msg(p, "§eEspera a que empiece la partida");
                return InteractionResult.SUCCESS;
            }
            if (tomadas.contains(pedestal)) {
                msg(p, "§eOtro jugador ya tiene esta llave");
                return InteractionResult.SUCCESS;
            }
            abrirJuego(p, pedestal);
        } else if (falsa) {
            sonido(pos, SoundEvents.CHEST_LOCKED);
            particulas(ParticleTypes.SMOKE, pos, 20);
            p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0));
            msg(p, "§c✘ Puerta falsa: aquí no hay salida");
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
        if (actuar && mano == InteractionHand.MAIN_HAND && activo && jugadores.contains(p.getUUID())) entregar(p);
        return InteractionResult.SUCCESS;
    }

    private static void entregar(ServerPlayer p) {
        if (ejecutando || esperando) return;
        if (abierta) {
            msg(p, "§e¡La chimenea está abierta! ¡Corre!");
            return;
        }
        int entrego = 0;
        for (int c = 0; c < 3; c++) {
            if (estado[c] != 1 || !p.getUUID().equals(dueno[c])) continue;
            estado[c] = 2;
            entrego++;
        }
        long total = Arrays.stream(estado).filter(e -> e == 2).count();
        if (entrego == 0) {
            msg(p, "§ePrisionero: tráiganme las llaves. Van " + total + "/3.");
            return;
        }
        quitarLlaves(p);
        prisionero.swing(InteractionHand.MAIN_HAND);
        sonido(lab.prision, SoundEvents.IRON_TRAPDOOR_OPEN);
        particulas(ParticleTypes.HEART, lab.prision, 12);
        anunciar("§a✔ §f" + p.getGameProfile().getName() + " §7entregó su llave §8(" + total + "/3)");
        if (total == 3) abrirChimenea();
        enviarHud();
    }

    private static void abrirChimenea() {
        abierta = true;
        // un prisionero guia salta desde la jaula hasta la chimenea
        Prisionero guia = new Prisionero(LaberintoMod.PRISIONERO, lab.level);
        guia.saltar(Vec3.atBottomCenterOf(frenteJaula()), Vec3.atBottomCenterOf(lab.chimenea));
        guia.setCustomName(Component.literal("§a¡Sígueme!"));
        guia.setCustomNameVisible(true);
        agregar(guia);
        sonido(lab.chimenea, SoundEvents.FIREWORK_ROCKET_LAUNCH);
        sonido(lab.chimenea, SoundEvents.IRON_DOOR_OPEN);
        particulas(ParticleTypes.FIREWORK, lab.chimenea, 60);
        iniciarPurga();
    }

    // ---------- la purga ----------
    private static void sirena() {
        for (ServerPlayer p : lab.level.players())
            p.playNotifySound(SONIDO_PURGA, SoundSource.MASTER, 1F, 1F);
    }

    private static void iniciarPurga() {
        purgaTotal = purgaQueda = purgaSegundos * 20;
        sirena();
        for (ServerPlayer p : lab.level.players())
            if (jugadores.contains(p.getUUID()))
                titulo(p, "§4§l☠ LA PURGA ☠", "§f¡Todos a la chimenea! " + purgaSegundos + " s");
    }

    private static void tickPurga(MinecraftServer server) {
        if (!ejecutando) {
            purgaQueda--;
            if (purgaQueda % 20 == 0) {
                int s = purgaQueda / 20;
                if (s == 10) sirena();
                if (s > 0 && (s == 30 || s <= 10))
                    for (ServerPlayer p : lab.level.players())
                        if (jugadores.contains(p.getUUID())) {
                            titulo(p, "§c§l" + s, "§f¡A la chimenea!");
                            p.playNotifySound(SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.MASTER, 1F, 0.6F);
                        }
            }
            if (purgaQueda > 0) return;
            // se acabo el tiempo: nadie mas escapa y la mano va por ellos uno por uno
            condenar("§4§lSE CERRÓ LA CHIMENEA", "§7Ya no hay salida");
            return;
        }
        if (ticks >= finForzado) {
            for (UUID id : List.copyOf(jugadores)) {
                Agarre.cancelar(id);
                ServerPlayer p = server.getPlayerList().getPlayer(id);
                if (p != null) eliminar(p);
                else jugadores.remove(id);
            }
            revisarFinal();
            return;
        }
        animarPurga(server);
        if (ticks < siguiente) return;
        while (!condenados.isEmpty()) {
            UUID id = condenados.poll();
            if (!jugadores.contains(id)) continue;
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p == null) {
                jugadores.remove(id);
                eliminados++;
                server.getProfileCache().get(id).ifPresent(perfil -> caidos.add(perfil.getName()));
                continue;
            }
            p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            mirar(server, p);
            rayo(p.position());
            anunciar("§4☠ §fLa mano viene por §c" + p.getGameProfile().getName());
            Agarre.iniciar(p, true);
            // con pocos jugadores se ve cada animacion completa; con muchos se acelera
            int total = Math.max(1, condenados.size() + 1);
            siguiente = ticks + Math.max(30, Math.min(ManoSombra.DURACION, 1800 / total));
            return;
        }
        revisarFinal();
    }

    private static String reloj(int segundos) {
        return String.format("%d:%02d", segundos / 60, segundos % 60);
    }

    private static void tickLlaves() {
        llavesQueda--;
        if (llavesQueda % 20 != 0) return;
        int s = llavesQueda / 20;
        if (s == 0) {
            sinTiempo = true;
            purgaTotal = 1;
            purgaQueda = 0;
            condenar("§4§l⌛ SE ACABÓ EL TIEMPO", "§7No consiguieron las llaves");
            enviarHud();
            return;
        }
        if (s == 60 || s == 30 || s <= 10)
            for (ServerPlayer p : lab.level.players())
                if (jugadores.contains(p.getUUID())) {
                    titulo(p, "§c§l" + reloj(s), "§f¡Las llaves!");
                    p.playNotifySound(SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.MASTER, 1F, s <= 10 ? 1.2F : 0.6F);
                }
    }

    /** Nadie mas se salva: la mano va por los que quedan, uno por uno. */
    private static void condenar(String grande, String chico) {
        ejecutando = true;
        siguiente = ticks + 40;
        condenados.addAll(jugadores);
        finForzado = ticks + 140 + jugadores.size() * 150 + ManoSombra.DURACION;
        sirena();
        for (ServerPlayer p : lab.level.players())
            if (jugadores.contains(p.getUUID())) {
                abierto.remove(p.getUUID());
                p.closeContainer();
                Red.enviar(p, Red.CERRAR, List.of(), List.of());
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * 600, 7));
                titulo(p, grande, chico);
            }
    }

    /** Rayo solo visual: no quema ni hace daño. */
    private static void rayo(Vec3 donde) {
        var r = EntityType.LIGHTNING_BOLT.create(lab.level);
        if (r == null) return;
        r.moveTo(donde.x, donde.y, donde.z);
        r.setVisualOnly(true);
        lab.level.addFreshEntity(r);
    }

    /** Anillos rojos que giran alrededor de cada condenado y brasas que suben. */
    private static void animarPurga(MinecraftServer server) {
        if (ticks % 8 != 0) return;
        DustParticleOptions rojo = new DustParticleOptions(new Vector3f(0.8F, 0.02F, 0.05F), 1.5F);
        for (UUID id : condenados) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p == null || !jugadores.contains(id)) continue;
            for (int i = 0; i < 2; i++) {
                double a = ticks * 0.15 + i * Math.PI;
                punto(rojo, p.getX() + Math.cos(a) * 1.1, p.getY() + 0.1 + (ticks % 36) / 18.0, p.getZ() + Math.sin(a) * 1.1);
            }
            punto(ParticleTypes.SOUL_FIRE_FLAME, p.getX(), p.getY() + 0.1, p.getZ());
        }
    }

    /** Los que ya estan de espectadores miran a la siguiente victima. */
    private static void mirar(MinecraftServer server, ServerPlayer victima) {
        for (UUID id : mirones) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null && p.isSpectator())
                p.teleportTo(lab.level, victima.getX(), victima.getY() + 2, victima.getZ() + 4, 180F, 25F);
        }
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

        for (ServerPlayer p : server.getPlayerList().getPlayers())
            frenar(p, jugadores.contains(p.getUUID()) && (esperando || cuenta > 0 || ejecutando));

        // respaldo: si alguien logra saltar o avanzar antes de empezar, vuelve a su sitio
        if (esperando || cuenta > 0) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                if (!jugadores.contains(p.getUUID())) continue;
                Vec3 a = anclas.computeIfAbsent(p.getUUID(), k -> p.position());
                double dx = p.getX() - a.x, dz = p.getZ() - a.z;
                if (p.getY() > a.y + 0.2 || dx * dx + dz * dz > 0.25)
                    p.connection.teleport(a.x, a.y, a.z, p.getYRot(), p.getXRot());
                else if (p.getY() < a.y)
                    anclas.put(p.getUUID(), new Vec3(a.x, p.getY(), a.z));
            }
        } else {
            anclas.clear();
        }

        if (llavesQueda > 0 && !abierta) {
            tickLlaves();
        }

        if (purgaTotal > 0) {
            tickPurga(server);
            if (!activo) return;
        }

        if (esperando) {
            List<ServerPlayer> en = lab.level.players().stream().filter(p -> jugadores.contains(p.getUUID())).toList();
            long ya = en.stream().filter(p -> listos.contains(p.getUUID())).count();
            if (ticks >= limite) {
                esperando = false;
                cuenta = 100;
                en.forEach(p -> p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN));
                en.forEach(p -> p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 7)));
                en.forEach(p -> Red.enviar(p, Red.INTRO, List.of(), List.of()));
            } else if (ticks % 20 == 0) {
                for (ServerPlayer p : en)
                    if (listos.contains(p.getUUID())) Red.aviso(p, Red.NOTA, 2, "§eLa partida empieza en " + (limite - ticks) / 20 + " s");
            }
        }

        if (cuenta > 0) {
            if (--cuenta == 0) {
                soltarDuendes();
                for (Entity en : entidades)
                    if (en.getClass() == Duende.class) {
                        lab.level.sendParticles(ParticleTypes.LARGE_SMOKE, en.getX(), en.getY() + 1, en.getZ(), 25, 0.4, 0.8, 0.4, 0.03);
                        lab.level.sendParticles(ParticleTypes.WITCH, en.getX(), en.getY() + 1, en.getZ(), 30, 0.5, 0.8, 0.5, 0.1);
                    }
                for (ServerPlayer p : lab.level.players())
                    if (jugadores.contains(p.getUUID()))
                        p.playNotifySound(LaberintoMod.SONIDO_DUENDES, SoundSource.HOSTILE, 1F, 1F);
                anunciar("§c⚠ §fLos duendes despertaron. ¡Cuidado!");
                llavesTotal = llavesQueda = llavesSegundos * 20;
                for (ServerPlayer p : lab.level.players())
                    if (jugadores.contains(p.getUUID()))
                        titulo(p, "§6§l⏳ " + reloj(llavesSegundos), "§fConsigan y entreguen las 3 llaves");
            }
        }

        // espirales en pedestales y chimenea, nieve cayendo y rastro de los duendes
        if (ticks % 2 == 0) {
            
            espiral(ParticleTypes.FLAME, lab.chimenea, 0.6, 0);
            for (Entity en : entidades)
                if (en.getClass() == Duende.class) punto(ParticleTypes.WITCH, en.getX(), en.getY() + 0.1, en.getZ());
        }
        // columna de luz del color de cada llave
        if (ticks % 4 == 0) {
            int[] colores = {0xFF2838, 0x28DC60, 0xFFC828};
            for (int i = 0; i < 3; i++) {
                if (tomadas.contains(i)) continue;
                BlockPos p = lab.pedestal[i];
                int c = colores[llaves().indexOf(orden.get(i))];
                DustParticleOptions polvo = new DustParticleOptions(
                        new Vector3f((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F), 1.4F);
                for (ServerPlayer j : lab.level.players())
                    if (jugadores.contains(j.getUUID()))
                        lab.level.sendParticles(j, polvo, false, p.getX() + 0.5, p.getY() + 2.6, p.getZ() + 0.5,
                                6, 0.08, 0.9, 0.08, 0);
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
                double cerca = 100;
                for (Entity en : entidades)
                    if (en.getClass() == Duende.class) cerca = Math.min(cerca, en.distanceToSqr(p));
                if (cerca < 100) {
                    // cuanto mas cerca, mas fuerte y agudo el latido
                    float miedo = (float) (1 - Math.sqrt(cerca) / 10);
                    p.playNotifySound(SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 0.8F + miedo, 0.8F + miedo * 0.6F);
                    Red.aviso(p, Red.PELIGRO, 2, "§c⚠ Oyes cascabeles muy cerca ⚠");
                }
            }
        }
        if (ticks % 10 == 0) enviarHud();
        // camino de chispas de la jaula a la chimenea
        if (abierta && !ejecutando && ticks % 5 == 0) {
            Vec3 de = Vec3.atCenterOf(frenteJaula()), a = Vec3.atCenterOf(lab.chimenea);
            for (int i = 0; i <= 8; i++) {
                Vec3 v = de.lerp(a, i / 8.0);
                punto(ParticleTypes.HAPPY_VILLAGER, v.x, lab.chimenea.getY() + 0.2, v.z);
            }
        }
        // las llaves no se pueden perder: se borran las tiradas y se devuelven a quien las lleva
        if (ticks % 10 == 0) {
            for (ItemEntity e : lab.level.getEntities(EntityType.ITEM, e -> llaves().contains(e.getItem().getItem())))
                e.discard();
            for (int c = 0; c < 3; c++) {
                if (estado[c] != 1) continue;
                ServerPlayer p = server.getPlayerList().getPlayer(dueno[c]);
                if (p != null && !Agarre.agarrado(dueno[c]) && p.containerMenu.getCarried().isEmpty()
                        && p.getInventory().countItem(llaves().get(c)) == 0)
                    p.getInventory().add(new ItemStack(llaves().get(c)));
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
                msg(p, "§b❄ ¡Hielo agrietado! Vas más lento");
            }
            if (abierta && !ejecutando && clasificados.size() < cupos && pos.equals(lab.chimenea)) {
                escapar(p);
                if (!activo) return;
            }
        }
    }

    private static void enviarHud() {
        for (ServerPlayer p : lab.level.players()) {
            UUID id = p.getUUID();
            if (!jugadores.contains(id) && !mirones.contains(id)) continue;
            int mias = 0;
            for (int c = 0; c < 3; c++)
                if (estado[c] == 1 && id.equals(dueno[c])) mias |= 1 << c;
            // la posicion del prisionero solo la recibe quien lleva una llave; la chimenea, cuando ya abrio
            BlockPos meta = abierta ? lab.chimenea : mias != 0 ? lab.prision : null;
            List<Integer> datos = new ArrayList<>(List.of(estado[0], estado[1], estado[2], mias,
                    purgaQueda, purgaTotal, ejecutando ? 1 : 0, clasificados.size(), cupos, jugadores.size(),
                    meta == null ? 0 : 1, meta == null ? 0 : meta.getX(), meta == null ? 0 : meta.getZ(),
                    jugadores.contains(id) ? 1 : 0,
                    abierta ? 0 : llavesQueda, llavesTotal, sinTiempo ? 1 : 0));
            Red.enviar(p, Red.HUD, List.of(portador), datos);
        }
    }

    private static void escapar(ServerPlayer p) {
        devolver(p.getUUID());
        jugadores.remove(p.getUUID());
        clasificados.add(p.getGameProfile().getName());
        mirones.add(p.getUUID());
        particulas(ParticleTypes.FIREWORK, lab.chimenea, 80);
        // remolino dorado que sube por la chimenea
        for (int i = 0; i < 40; i++) {
            double a = i * 0.5;
            punto(ParticleTypes.END_ROD, lab.chimenea.getX() + 0.5 + Math.cos(a), lab.chimenea.getY() + i * 0.12,
                    lab.chimenea.getZ() + 0.5 + Math.sin(a));
        }
        p.playNotifySound(LaberintoMod.SONIDO_ESCAPE, SoundSource.PLAYERS, 1F, 1F);
        sonido(lab.chimenea, SoundEvents.FIREWORK_ROCKET_LAUNCH);
        p.setGameMode(GameType.SPECTATOR);
        enviarHud();
        titulo(p, "§6¡ESCAPASTE!", "§fPuesto #" + clasificados.size());
        anunciar("§6" + p.getGameProfile().getName() + " escapó (" + clasificados.size() + "/" + cupos + ")");
        for (int i = 0; i < 3; i++) cohete();
        // cupos llenos: la chimenea se cierra ya y empieza la purga para el resto
        if (clasificados.size() >= cupos && !jugadores.isEmpty()) purgaQueda = 1;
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
