package br.com.frxcode.frxworld.protecao;

import br.com.frxcode.frxworld.FrxWorld;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Áreas protegidas da superfície (labirinto, arenas, construções do admin): dentro delas ninguém quebra nem
 * coloca bloco, e explosão não estraga nada. Só admin no criativo mexe. Cada área pode ter um "refúgio":
 * uma caixa menor de onde os monstros são retirados (sala segura).
 * Dentro do refúgio também não nasce monstro. Registro por mundo em frx_protegidas.txt, uma área por linha:
 * "id;minX;minY;minZ;maxX;maxY;maxZ" e, opcional, mais seis números com a caixa do refúgio.
 */
public class AreasProtegidas {
    private record Area(String id, BoundingBox caixa, BoundingBox refugio, boolean livre) {}
    private static volatile List<Area> AREAS = List.of();
    private int ticks;

    private static boolean admin(Player p) { return p.isCreative() && p.hasPermissions(2); }

    /** Túmulo (mod Gravestone): toda proteção do servidor deixa quebrar, para o jogador recuperar os itens de onde morreu. */
    public static boolean tumulo(net.minecraft.world.level.block.state.BlockState estado) {
        net.minecraft.resources.ResourceLocation bloco = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(estado.getBlock());
        return bloco != null && bloco.getNamespace().equals("gravestone");
    }

    /** Área onde ninguém quebra nem coloca bloco (as marcadas "livre" ficam de fora). */
    public static boolean protegido(Level n, BlockPos p) {
        if (n.dimension() != Level.OVERWORLD) return false;
        for (Area a : AREAS) if (!a.livre() && a.caixa().isInside(p)) return true;
        return false;
    }

    /** O ponto está dentro do labirinto? (áreas cujo id começa com "labirinto") */
    public static boolean noLabirinto(Level n, BlockPos p) {
        if (n.dimension() != Level.OVERWORLD) return false;
        for (Area a : AREAS) if (a.id().startsWith("labirinto") && a.caixa().isInside(p)) return true;
        return false;
    }

    /** Qualquer área (inclusive as "livre"): explosão não estraga nada. */
    private static boolean semExplosao(Level n, BlockPos p) {
        if (n.dimension() != Level.OVERWORLD) return false;
        for (Area a : AREAS) if (a.caixa().isInside(p)) return true;
        return false;
    }

    @SubscribeEvent
    public void aoLigar(ServerStartedEvent ev) {
        List<Area> novo = new ArrayList<>();
        try {
            Path arq = ev.getServer().getWorldPath(LevelResource.ROOT).resolve("frx_protegidas.txt");
            if (Files.exists(arq))
                for (String l : Files.readAllLines(arq, StandardCharsets.UTF_8)) {
                    String[] p = l.trim().split(";");
                    if (p.length < 7) continue;
                    boolean livre = p[p.length - 1].trim().equalsIgnoreCase("livre");   // jogadores podem construir; só explosões e monstros ficam barrados
                    int qtd = p.length - 1 - (livre ? 1 : 0);
                    int[] v = new int[qtd];
                    for (int i = 0; i < qtd; i++) v[i] = Integer.parseInt(p[i + 1].trim());
                    novo.add(new Area(p[0], new BoundingBox(v[0], v[1], v[2], v[3], v[4], v[5]),
                            v.length >= 12 ? new BoundingBox(v[6], v[7], v[8], v[9], v[10], v[11]) : null, livre));
                }
        } catch (Exception e) {
            FrxWorld.LOG.warn("Áreas protegidas: não li frx_protegidas.txt: {}", e.toString());
        }
        AREAS = List.copyOf(novo);
        FrxWorld.LOG.info("Áreas protegidas: {}.", novo.size());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void aoQuebrar(BlockEvent.BreakEvent ev) {
        if (!(ev.getLevel() instanceof Level n) || n.isClientSide() || !protegido(n, ev.getPos())) return;
        Player p = ev.getPlayer();
        if (p != null && admin(p)) return;
        // túmulo de quem morreu aqui dentro: pode ser quebrado para recuperar os itens (o próprio mod decide quem pode)
        if (tumulo(ev.getState())) return;
        ev.setCanceled(true);
        if (p != null) p.displayClientMessage(Component.literal("Este lugar é protegido: nada aqui pode ser quebrado.").withStyle(ChatFormatting.RED), true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void aoColocar(BlockEvent.EntityPlaceEvent ev) {
        if (!(ev.getLevel() instanceof Level n) || n.isClientSide() || !protegido(n, ev.getPos())) return;
        if (ev.getEntity() instanceof Player p && admin(p)) return;
        ev.setCanceled(true);
        if (ev.getEntity() instanceof Player p) p.displayClientMessage(Component.literal("Este lugar é protegido: não dá para colocar blocos aqui.").withStyle(ChatFormatting.RED), true);
    }

    /** Monstros não mexem nos blocos de uma área protegida (enderman pegando bloco, dragão e wither quebrando, bola de fogo...). */
    @SubscribeEvent
    public void monstroQuebra(net.minecraftforge.event.entity.living.LivingDestroyBlockEvent ev) {
        if (protegido(ev.getEntity().level(), ev.getPos())) ev.setCanceled(true);
    }

    @SubscribeEvent
    public void monstroMexe(net.minecraftforge.event.entity.EntityMobGriefingEvent ev) {
        if (ev.getEntity() != null && protegido(ev.getEntity().level(), ev.getEntity().blockPosition())) ev.setResult(net.minecraftforge.eventbus.api.Event.Result.DENY);
    }

    /** Balde de água ou lava não despeja dentro de área protegida. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void balde(net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock ev) {
        Level n = ev.getLevel();
        if (n.isClientSide() || !(ev.getItemStack().getItem() instanceof net.minecraft.world.item.BucketItem) || admin(ev.getEntity())) return;
        if (!protegido(n, ev.getPos()) && !protegido(n, ev.getPos().relative(ev.getFace() == null ? net.minecraft.core.Direction.UP : ev.getFace()))) return;
        ev.setCanceled(true);
        ev.getEntity().displayClientMessage(Component.literal("Este lugar é protegido: não dá para despejar nada aqui.").withStyle(ChatFormatting.RED), true);
    }

    @SubscribeEvent
    public void naExplosao(ExplosionEvent.Detonate ev) {
        Level n = ev.getLevel();
        if (n.isClientSide() || AREAS.isEmpty()) return;
        ev.getAffectedBlocks().removeIf(b -> semExplosao(n, b));
    }

    // ------------------------------------------------------------------ quem já chegou ao refúgio (Mural dos Primeiros)

    private static com.google.gson.JsonObject chegadas;

    private static Path arquivoChegadas(ServerLevel n) { return n.getServer().getWorldPath(LevelResource.ROOT).resolve("frx_chegadas.json"); }

    /**
     * Jogador dentro do refúgio de uma área: na primeira vez de cada personagem, fica registrado em
     * <mundo>/frx_chegadas.json ({ área: { primeiro: {nome, quando}, todos: { id: {nome, quando} } } }).
     * O primeiro de todos ganha o anúncio no chat e vai para o Mural dos Primeiros do site.
     * Quem está no criativo, de espectador ou é operador não conta (conhece o caminho ou chegou voando).
     */
    private static void chegou(ServerLevel nivel, String area, net.minecraft.server.level.ServerPlayer p) {
        if (p.hasPermissions(2)) return;
        Boolean primeiro = registrar(nivel, area, p);
        if (primeiro == null) return;
        if (primeiro) {
            nivel.getServer().getPlayerList().broadcastSystemMessage(Component.literal("✦ " + br.com.frxcode.frxworld.acesso.Personagens.nome(p) + " foi o primeiro a chegar ao coração do Labirinto do Dragão! ✦").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
            nivel.playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, net.minecraft.sounds.SoundSource.PLAYERS, 1f, 1f);
        } else {
            p.displayClientMessage(Component.literal("Você chegou ao coração do labirinto. Aqui dentro nenhum monstro entra.").withStyle(ChatFormatting.GOLD), false);
        }
    }

    /**
     * Registra a primeira chegada do personagem a um marco (área de refúgio, enigma...) em frx_chegadas.json.
     * Devolve true se foi o primeiro do servidor, false se não, null se já estava registrado ou não conta
     * (criativo, espectador, morto). Quem chama decide se operadores contam.
     */
    public static Boolean registrar(ServerLevel nivel, String area, net.minecraft.server.level.ServerPlayer p) {
        if (!p.isAlive() || p.isCreative() || p.isSpectator()) return null;
        if (chegadas == null) {
            chegadas = new com.google.gson.JsonObject();
            try {
                Path arq = arquivoChegadas(nivel);
                if (Files.exists(arq)) chegadas = com.google.gson.JsonParser.parseString(Files.readString(arq, StandardCharsets.UTF_8)).getAsJsonObject();
            } catch (Exception e) { FrxWorld.LOG.warn("Chegadas: não li frx_chegadas.json: {}", e.toString()); }
        }
        if (!chegadas.has(area)) chegadas.add(area, new com.google.gson.JsonObject());
        com.google.gson.JsonObject a = chegadas.getAsJsonObject(area);
        if (!a.has("todos")) a.add("todos", new com.google.gson.JsonObject());
        com.google.gson.JsonObject todos = a.getAsJsonObject("todos");
        String id = br.com.frxcode.frxworld.acesso.Personagens.id(p).toString();
        if (todos.has(id)) return null;
        String nome = br.com.frxcode.frxworld.acesso.Personagens.nome(p);
        com.google.gson.JsonObject eu = new com.google.gson.JsonObject();
        eu.addProperty("nome", nome);
        eu.addProperty("quando", System.currentTimeMillis());
        todos.add(id, eu);
        boolean primeiro = !a.has("primeiro");
        if (primeiro) a.add("primeiro", eu.deepCopy());
        try { Files.writeString(arquivoChegadas(nivel), chegadas.toString(), StandardCharsets.UTF_8); }
        catch (Exception e) { FrxWorld.LOG.warn("Chegadas: não gravei frx_chegadas.json: {}", e.toString()); }
        FrxWorld.LOG.info("Chegadas: {} chegou a {}{}.", nome, area, primeiro ? " (primeiro do servidor)" : "");
        return primeiro;
    }

    /** Dentro de um refúgio não nasce monstro (nem natural, nem de spawner, nem de evento); só por comando ou ovo. */
    @SubscribeEvent
    public void semMonstros(net.minecraftforge.event.entity.living.MobSpawnEvent.FinalizeSpawn ev) {
        if (AREAS.isEmpty() || ev.getLevel().isClientSide() || ev.getEntity().getType().getCategory() != net.minecraft.world.entity.MobCategory.MONSTER) return;
        net.minecraft.world.entity.MobSpawnType t = ev.getSpawnType();
        if (t == net.minecraft.world.entity.MobSpawnType.COMMAND || t == net.minecraft.world.entity.MobSpawnType.SPAWN_EGG) return;
        if (!(ev.getLevel() instanceof ServerLevel n) || n.dimension() != Level.OVERWORLD) return;
        BlockPos pos = BlockPos.containing(ev.getX(), ev.getY(), ev.getZ());
        for (Area a : AREAS) if (a.refugio() != null && a.refugio().isInside(pos)) { ev.setSpawnCancelled(true); return; }
    }

    /** A cada segundo tira os monstros que entraram num refúgio. */
    @SubscribeEvent
    public void aoTick(TickEvent.ServerTickEvent ev) {
        if (ev.phase != TickEvent.Phase.END || ++ticks % 20 != 0 || AREAS.isEmpty()) return;
        ServerLevel nivel = ev.getServer().overworld();
        for (Area a : AREAS) {
            BoundingBox r = a.refugio();
            if (r == null || !nivel.hasChunkAt(r.getCenter())) continue;
            AABB caixa = new AABB(r.minX(), r.minY(), r.minZ(), r.maxX() + 1, r.maxY() + 1, r.maxZ() + 1);
            for (Mob m : nivel.getEntitiesOfClass(Mob.class, caixa, x -> x instanceof Enemy && !x.getTags().contains("frx_npc") && br.com.frxcode.frxworld.criaturas.CavalosMortos.donoMontaria(x) == null)) m.discard();
            if (a.id().startsWith("labirinto"))   // o anúncio de chegada é do coração do labirinto
                for (net.minecraft.server.level.ServerPlayer p : nivel.getEntitiesOfClass(net.minecraft.server.level.ServerPlayer.class, caixa)) chegou(nivel, a.id(), p);
        }
    }
}
