package com.ikorex.laberinto;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * Puntos del mapa YA CONSTRUIDO. No pone ni quita bloques: solo recuerda
 * donde esta cada cosa y lo guarda en la carpeta del mundo.
 */
public class Mapa {
    ServerLevel level;
    final BlockPos[] pedestal = new BlockPos[3];
    BlockPos prision, candado, chimenea;
    final List<BlockPos> inicios = new ArrayList<>();
    final List<BlockPos> duendesEn = new ArrayList<>();
    final List<BlockPos> munecosEn = new ArrayList<>();
    final Set<BlockPos> trampas = new HashSet<>();
    final Set<BlockPos> puertasFalsas = new HashSet<>();
    final Set<BlockPos> secretos = new HashSet<>();
    int duendes = 2, munecos = 2;
    boolean mobsAuto = true; // cantidad segun los jugadores
    boolean atraparElimina = false;

    Mapa(ServerLevel level) {
        this.level = level;
    }

    /** Lo obligatorio que falta para iniciar. Los inicios se calculan solos si no se marcan. */
    List<String> faltan() {
        List<String> f = new ArrayList<>();
        for (int i = 0; i < 3; i++) if (pedestal[i] == null) f.add("Pedestal " + (i + 1));
        if (candado == null) f.add("Candado");
        if (prision == null) f.add("Prisionero");
        if (chimenea == null) f.add("Chimenea");
        return f;
    }

    static boolean esPedestal(BlockState s) {
        return s.is(LaberintoMod.PEDESTAL) || s.is(Navidad.PEDESTAL);
    }

    /** Busca los bloques del mod alrededor. Solo completa lo que falta: nunca borra lo ya marcado. */
    void detectar(BlockPos centro, int radio) {
        for (BlockPos p : BlockPos.betweenClosed(centro.offset(-radio, -10, -radio), centro.offset(radio, 14, radio))) {
            if (!level.hasChunkAt(p)) level.getChunkAt(p);
            BlockState s = level.getBlockState(p);
            if (s.isAir()) continue;
            if (esPedestal(s)) {
                agregarPedestal(p.immutable());
            } else if (s.is(LaberintoMod.CANDADO)) {
                if (candado == null) candado = p.immutable();
            } else if (s.is(Blocks.MAGENTA_GLAZED_TERRACOTTA)) {
                if (chimenea == null) chimenea = p.above().immutable();
            } else if (s.is(LaberintoMod.HIELO_TRAMPA)) {
                trampas.add(p.above().immutable());
            } else if (s.is(LaberintoMod.MURO_SECRETO)) {
                secretos.add(p.immutable());
            } else if (s.is(Blocks.SPRUCE_DOOR)) {
                puertasFalsas.add(p.immutable());
            }
        }
        // la jaula original tiene el candado al sur del prisionero y un bloque arriba
        if (candado != null && prision == null) prision = candado.relative(Direction.NORTH).below();
        if (inicios.isEmpty()) buscarInicios(radio);
    }

    private void agregarPedestal(BlockPos p) {
        for (BlockPos ya : pedestal) if (p.equals(ya)) return;
        for (int i = 0; i < 3; i++) {
            if (pedestal[i] == null) {
                pedestal[i] = p;
                return;
            }
        }
    }

    private boolean libre(BlockPos p) {
        return level.getBlockState(p).getCollisionShape(level, p).isEmpty();
    }

    private boolean pisable(BlockPos p) {
        return libre(p) && libre(p.above()) && !libre(p.below());
    }

    /** Recorre los pasillos desde los pedestales y reparte puntos de aparicion. */
    void buscarInicios(int radio) {
        Deque<BlockPos> cola = new ArrayDeque<>();
        Set<BlockPos> visto = new HashSet<>();
        BlockPos base = null;
        // el pedestal puede estar sobre un trono: se busca suelo alrededor y algo mas abajo
        for (BlockPos ped : pedestal) {
            if (ped == null) continue;
            if (base == null) base = ped;
            for (int bajo = 0; bajo <= 2; bajo++)
                for (int lejos = 1; lejos <= 3; lejos++)
                    for (Direction d : Direction.Plane.HORIZONTAL) {
                        BlockPos v = ped.below(bajo).relative(d, lejos);
                        if (pisable(v) && visto.add(v)) cola.add(v);
                    }
        }
        if (base == null) return;
        List<BlockPos> celdas = new ArrayList<>();
        while (!cola.isEmpty() && visto.size() < 30000) {
            BlockPos p = cola.poll();
            celdas.add(p);
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos v = p.relative(d);
                if (Math.abs(v.getX() - base.getX()) > radio * 2 || Math.abs(v.getZ() - base.getZ()) > radio * 2) continue;
                if (pisable(v) && visto.add(v)) cola.add(v);
            }
        }
        Collections.shuffle(celdas);
        repartir(celdas, true, 8, 5);
        // pasillos estrechos o mapa pequeño: se piden menos condiciones
        if (inicios.size() < 4) repartir(celdas, false, 4, 3);
        if (inicios.isEmpty()) repartir(celdas, false, 0, 1);
    }

    private void repartir(List<BlockPos> celdas, boolean soloAnchos, int lejosDeMetas, int separacion) {
        List<BlockPos> evitar = new ArrayList<>(Arrays.asList(pedestal));
        evitar.add(prision);
        evitar.add(chimenea);
        for (BlockPos c : celdas) {
            if (inicios.size() >= 80) break;
            if (soloAnchos && (!pisable(c.north()) || !pisable(c.south())
                    || !pisable(c.east()) || !pisable(c.west()))) continue;
            if (trampas.contains(c)) continue;
            if (evitar.stream().anyMatch(e -> e != null && e.closerThan(c, lejosDeMetas))) continue;
            if (inicios.stream().anyMatch(e -> e.closerThan(c, separacion))) continue;
            inicios.add(c);
        }
    }

    // ---------- guardado ----------
    private static Path archivo(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("laberinto_mapa.properties");
    }

    private static String texto(Collection<BlockPos> lista) {
        StringBuilder b = new StringBuilder();
        for (BlockPos p : lista) if (p != null) b.append(p.asLong()).append(',');
        return b.toString();
    }

    private static List<BlockPos> posiciones(Properties p, String clave) {
        List<BlockPos> l = new ArrayList<>();
        for (String s : p.getProperty(clave, "").split(","))
            if (!s.isEmpty()) l.add(BlockPos.of(Long.parseLong(s)));
        return l;
    }

    private static BlockPos una(Properties p, String clave) {
        List<BlockPos> l = posiciones(p, clave);
        return l.isEmpty() ? null : l.get(0);
    }

    boolean guardar() {
        Properties p = new Properties();
        p.setProperty("dimension", level.dimension().location().toString());
        for (int i = 0; i < 3; i++) p.setProperty("pedestal" + i, texto(Collections.singletonList(pedestal[i])));
        p.setProperty("prision", texto(Collections.singletonList(prision)));
        p.setProperty("candado", texto(Collections.singletonList(candado)));
        p.setProperty("chimenea", texto(Collections.singletonList(chimenea)));
        p.setProperty("inicios", texto(inicios));
        p.setProperty("duendesEn", texto(duendesEn));
        p.setProperty("munecosEn", texto(munecosEn));
        p.setProperty("trampas", texto(trampas));
        p.setProperty("puertas", texto(puertasFalsas));
        p.setProperty("secretos", texto(secretos));
        p.setProperty("duendes", String.valueOf(duendes));
        p.setProperty("mobsAuto", String.valueOf(mobsAuto));
        p.setProperty("munecos", String.valueOf(munecos));
        p.setProperty("atraparElimina", String.valueOf(atraparElimina));
        try (Writer w = Files.newBufferedWriter(archivo(level.getServer()), StandardCharsets.UTF_8)) {
            p.store(w, "Laberinto del Grunon - puntos del mapa");
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    /** Devuelve el mapa guardado, o uno vacio en la dimension indicada. */
    static Mapa cargar(ServerLevel actual) {
        Mapa m = new Mapa(actual);
        Path f = archivo(actual.getServer());
        if (!Files.exists(f)) return m;
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(f, StandardCharsets.UTF_8)) {
            p.load(r);
        } catch (IOException e) {
            return m;
        }
        String dim = p.getProperty("dimension", "");
        for (ServerLevel l : actual.getServer().getAllLevels())
            if (l.dimension().location().toString().equals(dim)) m.level = l;
        for (int i = 0; i < 3; i++) m.pedestal[i] = una(p, "pedestal" + i);
        m.prision = una(p, "prision");
        m.candado = una(p, "candado");
        m.chimenea = una(p, "chimenea");
        m.inicios.addAll(posiciones(p, "inicios"));
        m.duendesEn.addAll(posiciones(p, "duendesEn"));
        m.munecosEn.addAll(posiciones(p, "munecosEn"));
        m.trampas.addAll(posiciones(p, "trampas"));
        m.puertasFalsas.addAll(posiciones(p, "puertas"));
        m.secretos.addAll(posiciones(p, "secretos"));
        m.mobsAuto = Boolean.parseBoolean(p.getProperty("mobsAuto", "true"));
        m.duendes = Integer.parseInt(p.getProperty("duendes", "2"));
        m.munecos = Integer.parseInt(p.getProperty("munecos", "2"));
        m.atraparElimina = Boolean.parseBoolean(p.getProperty("atraparElimina", "false"));
        return m;
    }
}
