package com.ikorex.laberinto;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import java.util.*;

/** Genera un laberinto distinto cada vez. */
public class Laberinto {
    static final int CELDAS = 15, PASO = 4, LADO = CELDAS * PASO + 1, ALTO = 4;

    final ServerLevel level;
    final BlockPos origen;
    final List<BlockPos> pedestales = new ArrayList<>();
    final Set<BlockPos> trampas = new HashSet<>();
    final Set<BlockPos> puertasFalsas = new HashSet<>();
    final Set<BlockPos> secretos = new HashSet<>();
    final List<BlockPos> inicios = new ArrayList<>();
    BlockPos prision, chimenea, meta, candado;

    private final boolean[][] pared = new boolean[LADO][LADO];
    private final Random azar = new Random();

    Laberinto(ServerLevel level, BlockPos origen) {
        this.level = level;
        this.origen = origen;
    }

    private BlockPos pos(int x, int y, int z) {
        return origen.offset(x, y, z);
    }

    private static int centro(int celda) {
        return celda * PASO + 2;
    }

    private void poner(BlockPos p, BlockState s) {
        level.setBlock(p, s, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    void construir() {
        for (boolean[] fila : pared) Arrays.fill(fila, true);
        tallar();
        // 3 salas de llaves + 1 sala del prisionero, en zonas al azar
        List<int[]> zonas = new ArrayList<>(List.of(
                new int[]{1, 1}, new int[]{11, 1}, new int[]{1, 11}, new int[]{11, 11}, new int[]{6, 6}));
        Collections.shuffle(zonas, azar);
        for (int i = 0; i < 4; i++) abrirSala(zonas.get(i)[0], zonas.get(i)[1]);

        for (int x = 0; x < LADO; x++) {
            for (int z = 0; z < LADO; z++) {
                boolean borde = x == 0 || z == 0 || x == LADO - 1 || z == LADO - 1;
                poner(pos(x, 0, z), LaberintoMod.SUELO_NIEVE.get().defaultBlockState());
                for (int y = 1; y <= ALTO; y++) {
                    Block b = !(pared[x][z] || borde) ? Blocks.AIR : LaberintoMod.MURO_PINO.get();
                    BlockState s = b.defaultBlockState();
                    poner(pos(x, y, z), s);
                }
                poner(pos(x, ALTO + 1, z), Blocks.BARRIER.defaultBlockState());
                if (!pared[x][z] && x % 6 == 3 && z % 6 == 3) poner(pos(x, 0, z), LaberintoMod.FAROL.get().defaultBlockState());
            }
        }

        for (int i = 0; i < 3; i++) {
            BlockPos p = pos(centro(zonas.get(i)[0] + 1), 1, centro(zonas.get(i)[1] + 1));
            poner(p, LaberintoMod.PEDESTAL.get().defaultBlockState());
            pedestales.add(p);
        }

        int px = centro(zonas.get(3)[0] + 1), pz = centro(zonas.get(3)[1] + 1);
        prision = pos(px, 1, pz);
        chimenea = pos(px + 3, 1, pz + 3);
        meta = chimenea;
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) continue;
                for (int y = 1; y <= 2; y++) poner(chimenea.offset(dx, y - 1, dz),
                        (dx == 0 && dz == -1) ? Blocks.AIR.defaultBlockState() : LaberintoMod.LADRILLO_CHIMENEA.get().defaultBlockState());
            }
        poner(chimenea.below(), Blocks.MAGENTA_GLAZED_TERRACOTTA.defaultBlockState());

        decorar(zonas);
        pedestales.forEach(this::trono);
        puntosDeInicio(zonas);
        ponerTrampas();
        ponerPuertasYSecretos();
    }

    private void decorar(List<int[]> zonas) {
        // pilares de baston de caramelo y luces sobre los muros
        for (int x = 0; x < LADO; x += PASO)
            for (int z = 0; z < LADO; z += PASO) {
                if (!pared[x][z]) continue;
                for (int y = 1; y < ALTO; y++)
                    poner(pos(x, y, z), LaberintoMod.BASTON.get().defaultBlockState());
                poner(pos(x, ALTO, z), LaberintoMod.FAROL.get().defaultBlockState());
            }
        for (int i = 0; i < 4; i++) {
            int cx = centro(zonas.get(i)[0] + 1), cz = centro(zonas.get(i)[1] + 1);
            // alfombra roja y verde
            for (int dx = -2; dx <= 2; dx++)
                for (int dz = -2; dz <= 2; dz++)
                    poner(pos(cx + dx, 0, cz + dz), (Math.max(Math.abs(dx), Math.abs(dz)) == 2
                            ? LaberintoMod.HOJA_LUCES.get() : LaberintoMod.ALFOMBRA.get()).defaultBlockState());
            arbol(cx - 3, cz - 3);
            // regalos
            Block[] cajas = {LaberintoMod.REGALO_ROJO.get(), LaberintoMod.REGALO_VERDE.get(), LaberintoMod.REGALO_AZUL.get()};
            poner(pos(cx - 1, 1, cz - 4), cajas[i % 3].defaultBlockState());
            poner(pos(cx - 4, 1, cz - 1), cajas[(i + 1) % 3].defaultBlockState());
            poner(pos(cx + 4, 1, cz - 4), cajas[(i + 2) % 3].defaultBlockState());
        }
        // jaula cerrada del prisionero, con candado al frente (lado sur)
        int px = centro(zonas.get(3)[0] + 1), pz = centro(zonas.get(3)[1] + 1);
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) continue;
                BlockState reja = Blocks.IRON_BARS.defaultBlockState()
                        .setValue(IronBarsBlock.EAST, dz != 0 && dx < 1)
                        .setValue(IronBarsBlock.WEST, dz != 0 && dx > -1)
                        .setValue(IronBarsBlock.SOUTH, dx != 0 && dz < 1)
                        .setValue(IronBarsBlock.NORTH, dx != 0 && dz > -1);
                for (int y = 1; y <= 3; y++) poner(pos(px + dx, y, pz + dz), reja);
                poner(pos(px + dx, 4, pz + dz), LaberintoMod.TRONO.get().defaultBlockState());
            }
        candado = pos(px, 2, pz + 1);
        poner(candado, LaberintoMod.CANDADO.get().defaultBlockState());
        // chimenea alta (se construyo la base antes; aqui sube hasta el techo)
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++)
                if (dx != 0 || dz != 0)
                    for (int y = 2; y <= 3; y++)
                        poner(chimenea.offset(dx, y, dz), LaberintoMod.LADRILLO_CHIMENEA.get().defaultBlockState());
        poner(chimenea.offset(-1, 2, -1), LaberintoMod.FAROL.get().defaultBlockState());
        poner(chimenea.offset(1, 2, -1), LaberintoMod.FAROL.get().defaultBlockState());
        // esferas colgando del techo en las salas
        for (int i = 0; i < 4; i++) {
            int cx = centro(zonas.get(i)[0] + 1), cz = centro(zonas.get(i)[1] + 1);
            for (int[] d : new int[][]{{-4, 3}, {4, -2}, {1, 4}, {-2, -4}})
                poner(pos(cx + d[0], ALTO, cz + d[1]), LaberintoMod.ESFERA.get().defaultBlockState());
        }
    }

    /** Trono detras del pedestal, con escalon dorado y dos columnas con farol. */
    private void trono(BlockPos p) {
        BlockState oro = LaberintoMod.TRONO.get().defaultBlockState();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) poner(p.offset(dx, -1, dz), oro);
            for (int y = 0; y <= 2; y++) poner(p.offset(dx, y, -1), oro); // respaldo
        }
        poner(p.offset(0, 3, -1), LaberintoMod.FAROL.get().defaultBlockState()); // corona
        for (int lado : new int[]{-1, 1}) {
            poner(p.offset(lado, 0, 0), oro); // brazos
            for (int y = 0; y <= 2; y++)
                poner(p.offset(lado * 2, y, 1), LaberintoMod.BASTON.get().defaultBlockState());
            poner(p.offset(lado * 2, 3, 1), LaberintoMod.FAROL.get().defaultBlockState());
        }
    }

    private void arbol(int x, int z) {
        BlockState hoja = LaberintoMod.HOJA_LUCES.get().defaultBlockState();
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                poner(pos(x + dx, 2, z + dz), hoja);
                if (dx == 0 || dz == 0) poner(pos(x + dx, 3, z + dz), hoja);
            }
        poner(pos(x, 1, z), Blocks.SPRUCE_LOG.defaultBlockState());
        poner(pos(x, 3, z), LaberintoMod.FAROL.get().defaultBlockState());
        poner(pos(x, 4, z), LaberintoMod.FAROL.get().defaultBlockState());
    }

    private void tallar() {
        boolean[][] visto = new boolean[CELDAS][CELDAS];
        Deque<int[]> pila = new ArrayDeque<>();
        pila.push(new int[]{0, 0});
        visto[0][0] = true;
        abrirCelda(0, 0);
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!pila.isEmpty()) {
            int[] c = pila.peek();
            List<int[]> libres = new ArrayList<>();
            for (int[] d : dirs) {
                int x = c[0] + d[0], z = c[1] + d[1];
                if (x >= 0 && z >= 0 && x < CELDAS && z < CELDAS && !visto[x][z]) libres.add(new int[]{x, z});
            }
            if (libres.isEmpty()) {
                pila.pop();
                continue;
            }
            int[] n = libres.get(azar.nextInt(libres.size()));
            visto[n[0]][n[1]] = true;
            abrirCelda(n[0], n[1]);
            int mx = (centro(c[0]) + centro(n[0])) / 2, mz = (centro(c[1]) + centro(n[1])) / 2;
            for (int i = -1; i <= 1; i++) {
                if (c[0] != n[0]) pared[mx][mz + i] = false;
                else pared[mx + i][mz] = false;
            }
            pila.push(n);
        }
    }

    private void abrirCelda(int cx, int cz) {
        for (int x = -1; x <= 1; x++)
            for (int z = -1; z <= 1; z++) pared[centro(cx) + x][centro(cz) + z] = false;
    }

    private void abrirSala(int cx, int cz) {
        for (int x = cx * PASO + 1; x < (cx + 3) * PASO; x++)
            for (int z = cz * PASO + 1; z < (cz + 3) * PASO; z++) pared[x][z] = false;
    }

    private boolean enSala(int cx, int cz, List<int[]> zonas) {
        for (int i = 0; i < 4; i++) {
            int[] s = zonas.get(i);
            if (cx >= s[0] && cx < s[0] + 3 && cz >= s[1] && cz < s[1] + 3) return true;
        }
        return false;
    }

    private void puntosDeInicio(List<int[]> zonas) {
        for (int x = 0; x < CELDAS; x++)
            for (int z = 0; z < CELDAS; z++)
                if (!enSala(x, z, zonas)) inicios.add(pos(centro(x), 1, centro(z)));
        Collections.shuffle(inicios, azar);
    }

    private void ponerTrampas() {
        for (int i = 0; i < 25 && i < inicios.size(); i++) {
            // se ponen al lado del centro, para no coincidir con los puntos de aparicion
            BlockPos t = inicios.get(i).offset(1, 0, 1);
            trampas.add(t);
            poner(t.below(), LaberintoMod.HIELO_TRAMPA.get().defaultBlockState());
        }
    }

    private void ponerPuertasYSecretos() {
        List<BlockPos[]> muros = new ArrayList<>();
        for (int cx = 0; cx < CELDAS - 1; cx++)
            for (int cz = 0; cz < CELDAS; cz++) {
                int x = cx * PASO + PASO, z = centro(cz);
                if (pared[x][z] && pared[x][z - 1] && pared[x][z + 1])
                    muros.add(new BlockPos[]{pos(x, 1, z)});
            }
        Collections.shuffle(muros, azar);
        int i = 0;
        // caminos secretos: muro de musgo que se abre al tocarlo
        for (; i < 10 && i < muros.size(); i++) {
            BlockPos p = muros.get(i)[0];
            for (int dz = -1; dz <= 1; dz++)
                for (int dy = 0; dy < 2; dy++) {
                    BlockPos s = p.offset(0, dy, dz);
                    poner(s, LaberintoMod.MURO_SECRETO.get().defaultBlockState());
                    secretos.add(s);
                }
        }
        // puertas falsas: no llevan a ningun lado
        for (; i < 22 && i < muros.size(); i++) {
            BlockPos p = muros.get(i)[0].west();
            BlockState puerta = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.WEST);
            poner(p, puerta.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
            poner(p.above(), puerta.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
            puertasFalsas.add(p);
            puertasFalsas.add(p.above());
        }
    }
}
