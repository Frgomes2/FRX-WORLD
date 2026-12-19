package br.com.frxcode.frxworld.aventura;

import br.com.frxcode.frxworld.FrxWorld;
import br.com.frxcode.frxworld.progressao.ConfigJogo;
import br.com.frxcode.frxworld.progressao.Guilda;
import br.com.frxcode.frxworld.progressao.Sistema;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerSetSpawnEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.loading.FMLPaths;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Terras Inexploradas (expedição): um mundo à parte, como o Nether, só para explorar conteúdo novo.
 *
 * O Forge 1.20.1 não cria nem apaga dimensões com o servidor ligado e todas usam a seed do mundo principal. Por isso o
 * mundo `frxworld:expedicao` é fixo e cada expedição é uma ÁREA nova dele (2000 × 2000, longe das anteriores):
 * terreno, estruturas e masmorras inéditos a cada troca, sem tocar no mundo principal.
 *
 * - Troca a cada 7 dias às 05:00 (horário de Brasília), com o servidor ligado: quem está lá volta, a borda muda de
 *   lugar e a área nova (pré-gerada antes, com o servidor vazio) é liberada. Se o servidor estava desligado na hora,
 *   a troca acontece ao ligar, antes de o mundo carregar.
 * - Os arquivos das áreas velhas só são apagados ao ligar o servidor (mundo descarregado), e só dentro de
 *   dimensions/frxworld/expedicao. O mundo principal e o Nether nunca são tocados.
 * - Entrada pelo pórtico das Terras Inexploradas (rank D da Guilda ou mais); volta pelo pórtico da chegada.
 * - Morrer lá não é morte: volta ao mundo principal com tudo e fica 30 min sem poder entrar.
 * - Lá dentro não funcionam portais de nenhum tipo (Nether, End, mods), camas nem âncoras, e não dá para colocar waystones.
 *   Sair por Pedra de Teleporte / pergaminho de waystone é permitido (entrar, não).
 */
public class Expedicao {
    public static final ResourceKey<Level> MUNDO = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(FrxWorld.MOD_ID, "expedicao"));

    private static final int RAIO = 1000;              // áreas antigas (antes de grandeDesde): 2000 × 2000
    private static final int RAIO_GRANDE = 2000;       // a partir de grandeDesde: 4000 × 4000
    private static final int ESPACO_GRANDE = 10_000;   // centros das áreas grandes (com folga para o centro andar até 1000 blocos)
    private static final int BASE_GRANDE = 400_000;    // longe das áreas antigas (que vão até ~356 mil)
    private static final int EXTRAS_LADO_GRANDE = 12;  // grade 12 × 12 nas áreas grandes
    private static int grandeDesde;                    // primeira área grande (gravado no estado; 0 = ainda não migrou)
    private static int raio(int n) { return grandeDesde > 0 && n >= grandeDesde ? RAIO_GRANDE : RAIO; }
    private static final int ESPACO = 4000;            // distância entre os centros de duas áreas
    private static final int BASE = 200_000;           // longe de tudo o que já foi explorado
    private static final int POR_LINHA = 40;
    private static final int DIAS = 7;
    private static final int HORA = 5;
    private static final long ESPERA_MORTE_MS = 30 * 60_000L;
    private static final String RANK_MINIMO = "D";
    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM 'às' HH:mm");
    private static final String TAG_ROTULO = "frx_expedicao_rotulo";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Pattern ARQUIVO_REGIAO = Pattern.compile("^r\\.(-?\\d+)\\.(-?\\d+)\\.mca$");

    // estado (gravado em <mundo>/frx_expedicao.json)
    private static boolean ativa;
    private static int numero;
    private static long inicio, proxima;
    private static int pronta;                 // maior número de área já pré-gerada
    private static BlockPos portal;            // piso do centro do pórtico no mundo principal
    private static int voltaDe;                // número da expedição cujo pórtico de volta já existe
    private static BlockPos volta;             // piso do centro do pórtico de volta
    private static int rotuloDe;
    private static JsonArray historico = new JsonArray();

    private static Path arquivoEstado;
    private static final Set<UUID> PERMITIDO = new HashSet<>();
    private static final Map<UUID, Long> RECARGA = new HashMap<>();
    private static final Set<UUID> NO_MAPA = new HashSet<>();
    private static long ultimaTarefa;
    private static int avisado;                // 10 = aviso de 10 min dado, 1 = aviso de 1 min dado

    // ------------------------------------------------------------------ área

    /** Centro "de fábrica" da área n (grade de 4000 em 4000). O centro de verdade pode andar até 1000 blocos dele, atrás de terra firme. */
    private static int baseX(int n) {
        if (grandeDesde > 0 && n >= grandeDesde) return BASE_GRANDE + ((n - grandeDesde) % POR_LINHA) * ESPACO_GRANDE;
        return BASE + ((n - 1) % POR_LINHA) * ESPACO;
    }
    private static int baseZ(int n) {
        if (grandeDesde > 0 && n >= grandeDesde) return BASE_GRANDE + ((n - grandeDesde) / POR_LINHA) * ESPACO_GRANDE;
        return BASE + ((n - 1) / POR_LINHA) * ESPACO;
    }

    /** Centros escolhidos (número → {x, z}), gravados no estado. */
    private static final Map<Integer, int[]> CENTROS = new HashMap<>();
    private static MinecraftServer servidor;

    private static int centroX(int n) { return centro(n)[0]; }
    private static int centroZ(int n) { return centro(n)[1]; }

    /**
     * Centro da área n. Na primeira vez (com o mundo da expedição carregado) procura, até 1000 blocos em volta do centro
     * de fábrica, o ponto com mais terra na área e o centro em terra firme (nada de chegar no meio do mar), pelos biomas
     * do gerador, sem gerar terreno. Antes de o mundo carregar devolve o de fábrica sem guardar.
     */
    private static int[] centro(int n) {
        int[] c = CENTROS.get(n);
        if (c != null) return c;
        ServerLevel nv = servidor == null ? null : servidor.getLevel(MUNDO);
        if (nv == null) return new int[]{baseX(n), baseZ(n)};
        c = escolherCentro(nv, baseX(n), baseZ(n), raio(n));
        CENTROS.put(n, c);
        for (int i = historico.size() - 1; i >= 0; i--) {
            JsonObject h = historico.get(i).getAsJsonObject();
            if (h.get("numero").getAsInt() == n) { h.addProperty("centroX", c[0]); h.addProperty("centroZ", c[1]); break; }
        }
        FrxWorld.LOG.info("Expedição: área #{} com centro em {}, {}", n, c[0], c[1]);
        gravar();
        return c;
    }

    private static int[] escolherCentro(ServerLevel nv, int bx, int bz, int r) {
        try {
            var gerador = nv.getChunkSource().getGenerator();
            var amostra = nv.getChunkSource().randomState().sampler();
            java.util.function.BiPredicate<Integer, Integer> terra = (x, z) -> {
                var b = gerador.getBiomeSource().getNoiseBiome(x >> 2, 64 >> 2, z >> 2, amostra);
                return !(b.is(net.minecraft.tags.BiomeTags.IS_OCEAN) || b.is(net.minecraft.tags.BiomeTags.IS_DEEP_OCEAN) || b.is(net.minecraft.tags.BiomeTags.IS_RIVER));
            };
            int[] melhor = {bx, bz};
            double melhorNota = -1;
            for (int dx = -1000; dx <= 1000; dx += 250) for (int dz = -1000; dz <= 1000; dz += 250) {
                int cx = bx + dx, cz = bz + dz;
                boolean meio = true;
                for (int ox = -48; ox <= 48 && meio; ox += 48) for (int oz = -48; oz <= 48 && meio; oz += 48) meio = terra.test(cx + ox, cz + oz);
                if (!meio) continue;
                int secos = 0, total = 0;
                int am = r * 9 / 10, pa = Math.max(1, r * 9 / 40);
                for (int ox = -am; ox <= am; ox += pa) for (int oz = -am; oz <= am; oz += pa) { total++; if (terra.test(cx + ox, cz + oz)) secos++; }
                double nota = secos / (double) total - (Math.abs(dx) + Math.abs(dz)) / 20000.0;   // empate: mais perto do de fábrica
                if (nota > melhorNota) { melhorNota = nota; melhor = new int[]{cx, cz}; }
            }
            return melhor;
        } catch (Throwable t) {
            FrxWorld.LOG.warn("Expedição: não consegui escolher o centro por bioma ({}); fica o de fábrica.", t.toString());
            return new int[]{bx, bz};
        }
    }

    public static boolean naExpedicao(Level l) { return l != null && l.dimension() == MUNDO; }

    private static boolean dentro(double x, double z) {
        int r = raio(numero);
        return Math.abs(x - (centroX(numero) + 0.5)) <= r - 1 && Math.abs(z - (centroZ(numero) + 0.5)) <= r - 1;
    }

    private static long calcularProxima(long agora) {
        ZonedDateTime z = Instant.ofEpochMilli(agora).atZone(FUSO);
        ZonedDateTime base = z.toLocalDate().atTime(LocalTime.of(HORA, 0)).atZone(FUSO);
        if (z.isBefore(base)) base = base.minusDays(1);
        return base.plusDays(DIAS).toInstant().toEpochMilli();
    }

    private static String quando(long ms) { return Instant.ofEpochMilli(ms).atZone(FUSO).format(DATA_HORA); }

    private static String falta(long agora) {
        long m = Math.max(0, (proxima - agora) / 60_000);
        return m >= 60 ? (m / 60) + " h " + (m % 60) + " min" : m + " min";
    }

    // ------------------------------------------------------------------ estado

    private static void ler(MinecraftServer s) {
        arquivoEstado = s.getWorldPath(LevelResource.ROOT).resolve("frx_expedicao.json");
        ativa = false; numero = 0; inicio = 0; proxima = 0; pronta = 0; portal = null; voltaDe = 0; volta = null; rotuloDe = 0; grandeDesde = 0;
        historico = new JsonArray();
        CENTROS.clear();
        USADAS.clear();
        MASMORRAS.clear();
        servidor = s;
        if (!Files.exists(arquivoEstado)) return;
        try {
            JsonObject o = JsonParser.parseString(Files.readString(arquivoEstado, StandardCharsets.UTF_8)).getAsJsonObject();
            ativa = o.has("ativa") && o.get("ativa").getAsBoolean();
            numero = o.has("numero") ? o.get("numero").getAsInt() : 0;
            inicio = o.has("inicio") ? o.get("inicio").getAsLong() : 0;
            proxima = o.has("proxima") ? o.get("proxima").getAsLong() : 0;
            pronta = o.has("pronta") ? o.get("pronta").getAsInt() : 0;
            povoada = o.has("povoada") ? o.get("povoada").getAsInt() : 0;
            portal = pos(o, "portal");
            volta = pos(o, "volta");
            voltaDe = o.has("voltaDe") ? o.get("voltaDe").getAsInt() : 0;
            rotuloDe = o.has("rotuloDe") ? o.get("rotuloDe").getAsInt() : 0;
            grandeDesde = o.has("grandeDesde") ? o.get("grandeDesde").getAsInt() : 0;
            if (o.has("historico") && o.get("historico").isJsonArray()) historico = o.getAsJsonArray("historico");
            if (o.has("usadas")) for (Map.Entry<String, com.google.gson.JsonElement> e : o.getAsJsonObject("usadas").entrySet()) {
                List<String> l = new ArrayList<>();
                for (com.google.gson.JsonElement x : e.getValue().getAsJsonArray()) l.add(x.getAsString());
                USADAS.put(Integer.parseInt(e.getKey()), l);
            }
            if (o.has("masmorras")) for (Map.Entry<String, com.google.gson.JsonElement> e : o.getAsJsonObject("masmorras").entrySet())
                MASMORRAS.put(Integer.parseInt(e.getKey()), e.getValue().getAsJsonObject());
            if (o.has("centros")) for (Map.Entry<String, com.google.gson.JsonElement> e : o.getAsJsonObject("centros").entrySet()) {
                JsonArray a = e.getValue().getAsJsonArray();
                CENTROS.put(Integer.parseInt(e.getKey()), new int[]{a.get(0).getAsInt(), a.get(1).getAsInt()});
            }
        } catch (Exception e) {
            FrxWorld.LOG.warn("Expedição: não consegui ler {}: {}", arquivoEstado, e.toString());
        }
        // áreas de 4000 × 4000 (16/12/2026): valem a partir da próxima expedição. A seguinte, se já tinha sido escolhida,
        // pré-gerada ou povoada no tamanho antigo, é descartada e refeita em outro lugar (os arquivos velhos somem na limpeza).
        if (grandeDesde == 0 && numero > 0) {
            grandeDesde = numero + 1;
            for (int k = grandeDesde; k <= grandeDesde + 2; k++) { CENTROS.remove(k); USADAS.remove(k); MASMORRAS.remove(k); }
            pronta = Math.min(pronta, numero);
            povoada = Math.min(povoada, numero);
            FrxWorld.LOG.info("Expedição: áreas de {} × {} a partir da #{}", RAIO_GRANDE * 2, RAIO_GRANDE * 2, grandeDesde);
            gravar();
        }
    }

    private static BlockPos pos(JsonObject o, String k) {
        if (!o.has(k) || !o.get(k).isJsonArray()) return null;
        JsonArray a = o.getAsJsonArray(k);
        return new BlockPos(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt());
    }

    private static JsonArray arr(BlockPos p) { JsonArray a = new JsonArray(); a.add(p.getX()); a.add(p.getY()); a.add(p.getZ()); return a; }

    private static void gravar() {
        if (arquivoEstado == null) return;
        JsonObject o = new JsonObject();
        o.addProperty("ativa", ativa);
        o.addProperty("numero", numero);
        o.addProperty("inicio", inicio);
        o.addProperty("proxima", proxima);
        o.addProperty("pronta", pronta);
        o.addProperty("povoada", povoada);
        if (portal != null) o.add("portal", arr(portal));
        if (volta != null) o.add("volta", arr(volta));
        o.addProperty("voltaDe", voltaDe);
        o.addProperty("rotuloDe", rotuloDe);
        if (grandeDesde > 0) o.addProperty("grandeDesde", grandeDesde);
        o.add("historico", historico);
        JsonObject cs = new JsonObject();
        for (Map.Entry<Integer, int[]> e : CENTROS.entrySet()) { JsonArray a = new JsonArray(); a.add(e.getValue()[0]); a.add(e.getValue()[1]); cs.add(String.valueOf(e.getKey()), a); }
        o.add("centros", cs);
        JsonObject us = new JsonObject();
        for (Map.Entry<Integer, List<String>> e : USADAS.entrySet()) { JsonArray a = new JsonArray(); e.getValue().forEach(a::add); us.add(String.valueOf(e.getKey()), a); }
        o.add("usadas", us);
        JsonObject ms = new JsonObject();
        for (Map.Entry<Integer, JsonObject> e : MASMORRAS.entrySet()) if (e.getKey() >= numero - 12) ms.add(String.valueOf(e.getKey()), e.getValue());
        o.add("masmorras", ms);
        try { Files.writeString(arquivoEstado, GSON.toJson(o), StandardCharsets.UTF_8); }
        catch (Exception e) { FrxWorld.LOG.warn("Expedição: não consegui gravar: {}", e.toString()); }
    }

    /** Começa a expedição seguinte (só o estado; quem chama cuida dos jogadores e da borda). */
    private static void avancar(long agora) {
        numero++;
        inicio = agora;
        proxima = calcularProxima(agora);
        JsonObject h = new JsonObject();
        h.addProperty("numero", numero);
        h.addProperty("data", Instant.ofEpochMilli(agora).atZone(FUSO).format(DATA));
        h.addProperty("inicio", agora);
        h.addProperty("centroX", baseX(numero));
        h.addProperty("centroZ", baseZ(numero));
        historico.add(h);
        while (historico.size() > 200) historico.remove(0);
        avisado = 0;
        FrxWorld.LOG.info("Expedição #{} aberta (até {})", numero, quando(proxima));
    }

    // ------------------------------------------------------------------ estatísticas

    /** O que cada participante fez na expedição atual. */
    private static final class Ficha {
        String nick = "";
        long primeira, ultima, tempoMs;
        int mortes, chefes;
        int marcos;   // marcos de pontos já pagos nesta expedição
        final Set<Long> chunks = new HashSet<>();
        final Set<String> estruturas = new HashSet<>();
        final Set<Long> tesouros = new HashSet<>();
    }

    private static final Map<UUID, Ficha> FICHAS = new HashMap<>();
    private static final Set<String> ESTRUTURAS = new HashSet<>();   // da expedição inteira
    private static int fichasDe;                                     // número da expedição dessas fichas
    private static boolean sujo;
    private static Path arquivoFichas;
    private static final Set<String> ESTRUTURAS_IGNORADAS = Set.of("minecraft:mineshaft", "minecraft:mineshaft_mesa", "minecraft:buried_treasure",
            "minecraft:ruined_portal", "minecraft:ruined_portal_desert", "minecraft:ruined_portal_jungle", "minecraft:ruined_portal_swamp",
            "minecraft:ruined_portal_mountain", "minecraft:ruined_portal_ocean", "minecraft:ruined_portal_nether");

    private static Ficha ficha(ServerPlayer p) {
        Ficha f = FICHAS.computeIfAbsent(p.getUUID(), k -> new Ficha());
        long agora = System.currentTimeMillis();
        if (f.primeira == 0) f.primeira = agora;
        f.nick = p.getGameProfile().getName();
        sujo = true;
        return f;
    }

    private static boolean contando(ServerPlayer p) { return ativa && numero > 0 && naExpedicao(p.level()) && !p.isSpectator() && !admin(p); }

    private static void lerFichas(MinecraftServer s) {
        arquivoFichas = s.getWorldPath(LevelResource.ROOT).resolve("frx_expedicao_stats.json");
        FICHAS.clear(); ESTRUTURAS.clear(); fichasDe = 0; sujo = false;
        if (!Files.exists(arquivoFichas)) return;
        try {
            JsonObject o = JsonParser.parseString(Files.readString(arquivoFichas, StandardCharsets.UTF_8)).getAsJsonObject();
            fichasDe = o.get("numero").getAsInt();
            if (o.has("estruturas")) o.getAsJsonArray("estruturas").forEach(e -> ESTRUTURAS.add(e.getAsString()));
            for (Map.Entry<String, com.google.gson.JsonElement> e : o.getAsJsonObject("jogadores").entrySet()) {
                JsonObject j = e.getValue().getAsJsonObject();
                Ficha f = new Ficha();
                f.nick = j.get("nick").getAsString();
                f.primeira = j.get("primeira").getAsLong();
                f.ultima = j.get("ultima").getAsLong();
                f.tempoMs = j.get("tempoMs").getAsLong();
                f.mortes = j.get("mortes").getAsInt();
                f.chefes = j.get("chefes").getAsInt();
                f.marcos = j.has("marcos") ? j.get("marcos").getAsInt() : 0;
                j.getAsJsonArray("chunks").forEach(x -> f.chunks.add(x.getAsLong()));
                j.getAsJsonArray("estruturas").forEach(x -> f.estruturas.add(x.getAsString()));
                j.getAsJsonArray("tesouros").forEach(x -> f.tesouros.add(x.getAsLong()));
                FICHAS.put(UUID.fromString(e.getKey()), f);
            }
        } catch (Exception e) {
            FrxWorld.LOG.warn("Expedição: não consegui ler as estatísticas: {}", e.toString());
            FICHAS.clear(); ESTRUTURAS.clear(); fichasDe = 0;
        }
    }

    private static void gravarFichas() {
        if (arquivoFichas == null || fichasDe == 0) return;
        JsonObject o = new JsonObject();
        o.addProperty("numero", fichasDe);
        JsonArray es = new JsonArray(); ESTRUTURAS.forEach(es::add); o.add("estruturas", es);
        JsonObject js = new JsonObject();
        for (Map.Entry<UUID, Ficha> e : FICHAS.entrySet()) {
            Ficha f = e.getValue();
            JsonObject j = new JsonObject();
            j.addProperty("nick", f.nick); j.addProperty("primeira", f.primeira); j.addProperty("ultima", f.ultima);
            j.addProperty("tempoMs", f.tempoMs); j.addProperty("mortes", f.mortes); j.addProperty("chefes", f.chefes); j.addProperty("marcos", f.marcos);
            JsonArray c = new JsonArray(); f.chunks.forEach(c::add); j.add("chunks", c);
            JsonArray t = new JsonArray(); f.estruturas.forEach(t::add); j.add("estruturas", t);
            JsonArray q = new JsonArray(); f.tesouros.forEach(q::add); j.add("tesouros", q);
            js.add(e.getKey().toString(), j);
        }
        o.add("jogadores", js);
        try { Files.writeString(arquivoFichas, o.toString(), StandardCharsets.UTF_8); }
        catch (Exception e) { FrxWorld.LOG.warn("Expedição: não consegui gravar as estatísticas: {}", e.toString()); }
    }

    /** Manda ao painel a expedição `n` com as fichas atuais; `fim` > 0 encerra a expedição no site. */
    private static void enviar(MinecraftServer s, int n, long ini, long prox, long fim) {
        if (n <= 0) return;
        JsonObject e = new JsonObject();
        e.addProperty("numero", n);
        e.addProperty("inicio", ini);
        e.addProperty("proxima", prox);
        if (fim > 0) e.addProperty("fim", fim);
        e.addProperty("tamanho", raio(n) * 2);
        e.addProperty("tipo", "normal");
        e.addProperty("ativa", ativa);
        e.addProperty("versao", net.minecraftforge.fml.ModList.get().getModContainerById(FrxWorld.MOD_ID).map(c -> c.getModInfo().getVersion().toString()).orElse(""));
        e.addProperty("estruturas", n == fichasDe ? ESTRUTURAS.size() : 0);
        JsonArray agoraLa = new JsonArray();
        ServerLevel nivel = s.getLevel(MUNDO);
        if (fim == 0 && nivel != null) for (ServerPlayer p : nivel.players()) if (!p.isSpectator() && !admin(p)) agoraLa.add(p.getGameProfile().getName());
        e.add("agora", agoraLa);
        JsonArray ps = new JsonArray();
        if (n == fichasDe) for (Map.Entry<UUID, Ficha> x : FICHAS.entrySet()) {
            Ficha f = x.getValue();
            JsonObject j = new JsonObject();
            j.addProperty("uuid", x.getKey().toString());
            j.addProperty("nick", f.nick);
            j.addProperty("primeira", f.primeira);
            j.addProperty("ultima", Math.max(f.primeira, f.ultima));
            j.addProperty("tempoSeg", f.tempoMs / 1000);
            j.addProperty("chunks", f.chunks.size());
            j.addProperty("mortes", f.mortes);
            j.addProperty("chefes", f.chefes);
            j.addProperty("estruturas", f.estruturas.size());
            j.addProperty("tesouros", f.tesouros.size());
            ps.add(j);
        }
        JsonObject corpo = new JsonObject();
        corpo.add("expedicao", e);
        corpo.add("participantes", ps);
        br.com.frxcode.frxworld.acesso.PainelApi.enviarExpedicao(corpo);
    }

    /** Fecha as fichas da expedição que terminou (manda ao site) e começa as da atual. */
    private static void virarFichas(MinecraftServer s, long fimDaAnterior) {
        if (fichasDe != 0 && fichasDe != numero) {
            long ini = inicioDe(fichasDe);
            enviar(s, fichasDe, ini, fimDaAnterior, fimDaAnterior);
        }
        if (fichasDe != numero) {
            if (fichasDe != 0) premiarFim(s, fichasDe);
            FICHAS.clear(); ESTRUTURAS.clear();
            fichasDe = numero;
            sujo = true;
            gravarFichas();
        }
    }

    private static long inicioDe(int n) {
        for (int i = historico.size() - 1; i >= 0; i--) {
            JsonObject h = historico.get(i).getAsJsonObject();
            if (h.get("numero").getAsInt() == n && h.has("inicio")) return h.get("inicio").getAsLong();
        }
        return 0;
    }

    private static void contarJogadores(MinecraftServer s, ServerLevel n, long agora) {
        for (ServerPlayer p : n.players()) {
            if (!contando(p)) continue;
            Ficha f = ficha(p);
            if (f.ultima > 0) f.tempoMs += Math.max(0, Math.min(5000, agora - f.ultima));
            f.ultima = agora;
            f.chunks.add(p.chunkPosition().toLong());
        }
    }

    private static void procurarEstruturas(ServerLevel n) {
        var registro = n.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (ServerPlayer p : n.players()) {
            if (!contando(p)) continue;
            BlockPos pe = p.blockPosition();
            for (net.minecraft.world.level.levelgen.structure.Structure st : n.structureManager().getAllStructuresAt(pe).keySet()) {
                ResourceLocation id = registro.getKey(st);
                if (id == null || ESTRUTURAS_IGNORADAS.contains(id.toString())) continue;
                var inicio = n.structureManager().getStructureWithPieceAt(pe, st);
                if (!inicio.isValid()) continue;
                String chave = id + "@" + inicio.getChunkPos().x + "," + inicio.getChunkPos().z;
                if (ficha(p).estruturas.add(chave)) {
                    boolean nova = ESTRUTURAS.add(chave);
                    p.displayClientMessage(Component.literal((nova ? "🏰 Estrutura descoberta: " : "🏰 Estrutura: ") + nomeEstrutura(id)).withStyle(nova ? ChatFormatting.GOLD : ChatFormatting.GRAY), true);
                }
            }
        }
    }

    private static String nomeEstrutura(ResourceLocation id) {
        String s = id.getPath().replace('_', ' ').replace('/', ' ');
        return s.isEmpty() ? id.toString() : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    /** Chefão derrotado na expedição: conta para todos que estavam na luta (até 40 blocos). */
    @SubscribeEvent(priority = EventPriority.LOW)
    public void aoMatarChefe(LivingDeathEvent ev) {
        net.minecraft.world.entity.LivingEntity morto = ev.getEntity();
        if (morto instanceof net.minecraft.world.entity.player.Player || !(morto.level() instanceof ServerLevel n) || !naExpedicao(n)) return;
        boolean chefao = Chefes.ehChefao(morto) || morto.getType().is(net.minecraftforge.common.Tags.EntityTypes.BOSSES) || morto.getMaxHealth() >= 200;
        if (!chefao) return;
        for (ServerPlayer p : n.players()) if (contando(p) && p.isAlive() && p.distanceTo(morto) <= 40) ficha(p).chefes++;
    }

    /** Baú de tesouro (Lootr) aberto pela primeira vez por aquele jogador nesta expedição. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public void aoAbrirTesouro(PlayerInteractEvent.RightClickBlock ev) {
        if (ev.isCanceled() || !(ev.getEntity() instanceof ServerPlayer p) || !contando(p)) return;
        ResourceLocation id = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(ev.getLevel().getBlockState(ev.getPos()).getBlock());
        if (id != null && id.getNamespace().equals("lootr")) ficha(p).tesouros.add(ev.getPos().asLong());
    }

    // ------------------------------------------------------------------ ligar

    /** Antes de o mundo carregar: troca atrasada (servidor estava desligado às 05:00) e limpeza das áreas velhas. */
    @SubscribeEvent
    public void antesDeLigar(ServerAboutToStartEvent ev) {
        MinecraftServer s = ev.getServer();
        ler(s);
        PERMITIDO.clear(); RECARGA.clear(); NO_MAPA.clear(); ultimaTarefa = 0; avisado = 0;
        lerFichas(s);
        if (!ativa || numero == 0) return;
        long agora = System.currentTimeMillis();
        if (agora >= proxima) avancar(agora);
        gravar();
        limparAreasVelhas(s);
    }

    private static void limparAreasVelhas(MinecraftServer s) {
        Path raiz = s.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
        Path dim = raiz.resolve("dimensions").resolve(FrxWorld.MOD_ID).resolve("expedicao").normalize();
        if (!dim.startsWith(raiz.resolve("dimensions")) || !dim.endsWith(Path.of("dimensions", FrxWorld.MOD_ID, "expedicao"))) {
            FrxWorld.LOG.error("Expedição: caminho inesperado {}, limpeza cancelada", dim);
            return;
        }
        int apagados = 0;
        long bytes = 0;
        for (String sub : new String[]{"region", "entities", "poi"}) {
            Path pasta = dim.resolve(sub);
            if (!Files.isDirectory(pasta)) continue;
            List<Path> arquivos;
            try (Stream<Path> st = Files.list(pasta)) { arquivos = st.toList(); }
            catch (Exception e) { continue; }
            for (Path a : arquivos) {
                if (!a.toAbsolutePath().normalize().getParent().equals(pasta)) continue;
                Matcher m = ARQUIVO_REGIAO.matcher(a.getFileName().toString());
                if (!m.matches()) continue;
                int rx = Integer.parseInt(m.group(1)), rz = Integer.parseInt(m.group(2));
                if (manter(rx, rz, numero) || manter(rx, rz, numero + 1)) continue;
                try { bytes += Files.size(a); Files.delete(a); apagados++; }
                catch (Exception e) { FrxWorld.LOG.warn("Expedição: não apaguei {}: {}", a, e.toString()); }
            }
        }
        if (apagados > 0) FrxWorld.LOG.info("Expedição: {} arquivos de áreas antigas apagados ({} MB)", apagados, bytes / 1_048_576);
    }

    private static boolean manter(int rx, int rz, int n) {
        int x0 = rx * 512, z0 = rz * 512, folga = 64;
        int[] c = CENTROS.get(n);
        int cx = c != null ? c[0] : baseX(n), cz = c != null ? c[1] : baseZ(n);
        if (c == null) folga += 1000;   // centro ainda não escolhido: guarda tudo o que ele pode ocupar
        int r = raio(n);
        return x0 + 511 >= cx - r - folga && x0 <= cx + r + folga && z0 + 511 >= cz - r - folga && z0 <= cz + r + folga;
    }

    @SubscribeEvent
    public void aoLigar(ServerStartedEvent ev) {
        MinecraftServer s = ev.getServer();
        servidor = s;
        aplicarBorda(s);
        if (ativa && numero > 0) { virarFichas(s, inicio); enviar(s, numero, inicio, proxima, 0); }
    }

    @SubscribeEvent
    public void aoDesligar(net.minecraftforge.event.server.ServerStoppingEvent ev) { gravarFichas(); }

    private static void aplicarBorda(MinecraftServer s) {
        ServerLevel n = s.getLevel(MUNDO);
        if (n == null || numero == 0) return;
        n.getWorldBorder().setCenter(centroX(numero) + 0.5, centroZ(numero) + 0.5);
        n.getWorldBorder().setSize(raio(numero) * 2);
    }

    // ------------------------------------------------------------------ entrar e sair

    private static int indiceRank(String letra) {
        for (int i = 0; i < ConfigJogo.totalRanks(); i++) if (ConfigJogo.nomeRank(i).equalsIgnoreCase(letra)) return i;
        return 2;
    }

    private static boolean admin(ServerPlayer p) { return p.hasPermissions(2) && p.isCreative(); }

    private static void tentarEntrar(ServerPlayer p, boolean forcar) {
        long agora = System.currentTimeMillis();
        if (!forcar) {
            if (!ativa || numero == 0) { p.displayClientMessage(Component.literal("As Terras Inexploradas ainda não foram abertas.").withStyle(ChatFormatting.RED), true); return; }
            if (proxima - agora <= 60_000) { p.displayClientMessage(Component.literal("A expedição está terminando. A próxima abre em instantes.").withStyle(ChatFormatting.RED), true); return; }
            if (!admin(p) && Guilda.indice(p) < indiceRank(RANK_MINIMO)) {
                p.displayClientMessage(Component.literal("Só aventureiros de Rank " + RANK_MINIMO + " ou mais da Guilda entram nas Terras Inexploradas.").withStyle(ChatFormatting.RED), true);
                return;
            }
            long espera = p.getPersistentData().getLong("frx_exp_bloqueio") - agora;
            if (espera > 0) { p.displayClientMessage(Component.literal("Você caiu na expedição há pouco. Volte em " + (espera / 60_000 + 1) + " min.").withStyle(ChatFormatting.RED), true); return; }
        }
        ServerLevel n = p.server.getLevel(MUNDO);
        if (n == null) { p.sendSystemMessage(Component.literal("O mundo da expedição não carregou. Avise um administrador.").withStyle(ChatFormatting.RED)); return; }
        if (numero == 0) { avancar(agora); gravar(); aplicarBorda(p.server); }
        BlockPos chegada = garantirVolta(n).offset(0, 1, 2);
        p.getPersistentData().putInt("frx_exp_num", numero);
        teleportar(p, n, chegada);
        marcarNaExpedicao(p);
        sujo = true;
        Sistema.avisar(p, "Expedição #" + numero, "Terras Inexploradas. Tudo aqui some na troca, " + quando(proxima)
                + ". Morrer não tira seus itens, mas deixa você 30 min fora. Portais e camas não funcionam; para voltar, use o pórtico ou a Pedra de Teleporte.", Sistema.VERDE);
    }

    /** No mapa da expedição: o pórtico de volta (verde) e o contorno da área desta expedição. */
    private static void marcarNaExpedicao(ServerPlayer p) {
        String dim = MUNDO.location().toString();
        if (volta != null && voltaDe == numero)
            br.com.frxcode.frxworld.protecao.MapaJm.mostrarEm(p, dim, "expedicao_volta", volta.getX() - 3, volta.getZ() - 3, volta.getX() + 3, volta.getZ() + 3, 0x2E7D32, 0.6f,
                    "⇦ Mundo principal", "Pórtico de volta ao mundo principal");
        JsonObject ms = MASMORRAS.get(numero);
        if (ms != null) {
            int mx = ms.get("x").getAsInt(), mz = ms.get("z").getAsInt();
            String nome = ms.get("nome").getAsString();
            br.com.frxcode.frxworld.protecao.MapaJm.mostrarEm(p, dim, "expedicao_masmorra", mx - 40, mz - 40, mx + 40, mz + 40, 0xB71C1C, 0.35f,
                    "⚔ " + nome, "Masmorra desta expedição: " + nome);
            p.sendSystemMessage(Component.literal("⚔ Masmorra desta expedição: " + nome + " — marcada em vermelho no seu mapa (perto de " + mx + ", " + mz + ").").withStyle(ChatFormatting.RED));
        }
        int cx = centroX(numero), cz = centroZ(numero), ra = raio(numero);
        br.com.frxcode.frxworld.protecao.MapaJm.mostrarEm(p, dim, "expedicao_area", cx - ra, cz - ra, cx + ra - 1, cz + ra - 1, 0xD4A93A, 0.03f,
                "Expedição #" + numero, "Área da expedição #" + numero + " (" + (ra * 2) + " × " + (ra * 2) + ")");
    }

    private static void voltarAoPrincipal(ServerPlayer p, String motivo) {
        ServerLevel principal = p.server.getLevel(Level.OVERWORLD);
        if (principal == null) return;
        BlockPos d = portal != null ? portal.offset(0, 1, 3) : principal.getSharedSpawnPos();
        sujo = true;
        teleportar(p, principal, d);
        if (motivo != null) p.sendSystemMessage(Component.literal(motivo).withStyle(ChatFormatting.GOLD));
    }

    private static void teleportar(ServerPlayer p, ServerLevel n, BlockPos d) {
        PERMITIDO.add(p.getUUID());
        try {
            RECARGA.put(p.getUUID(), System.currentTimeMillis() + 4000);
            List<net.minecraft.world.entity.Entity> criaturas = Fenda.criaturasDe(p);   // domadas e de cajado: entram e saem com o dono
            p.teleportTo(n, d.getX() + 0.5, d.getY(), d.getZ() + 0.5, p.getYRot(), p.getXRot());
            Fenda.levar(criaturas, n, d.getX() + 0.5, d.getY(), d.getZ() + 0.5);
            p.fallDistance = 0;
            n.sendParticles(ParticleTypes.REVERSE_PORTAL, d.getX() + 0.5, d.getY() + 1, d.getZ() + 0.5, 60, 0.4, 0.8, 0.4, 0.05);
            n.playSound(null, d, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8f, 0.8f);
        } finally {
            PERMITIDO.remove(p.getUUID());
        }
    }

    /** Pórtico de volta no centro da área atual; construído na primeira entrada de cada expedição. */
    private static BlockPos garantirVolta(ServerLevel n) {
        int x = centroX(numero), z = centroZ(numero);
        if (volta != null && voltaDe == numero) {
            if (Math.abs(volta.getX() - x) <= 2 && Math.abs(volta.getZ() - z) <= 2) return volta;
            apagarPortico(n, volta);   // o centro mudou (ex.: a área foi escolhida de novo atrás de terra firme)
        }
        n.getChunk(x >> 4, z >> 4);
        int y = Math.max(n.getSeaLevel(), n.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z)) - 1;
        BlockPos base = new BlockPos(x, Math.min(y, n.getMaxBuildHeight() - 12), z);
        porticoDe(n, base, Blocks.MOSSY_STONE_BRICKS.defaultBlockState(), Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
        rotulo(n, base, "⇦ Mundo principal", "Pise no centro para voltar");
        volta = base;
        voltaDe = numero;
        gravar();
        return volta;
    }

    /** Desfaz um pórtico de volta antigo: abaixo do nível do mar vira água, acima vira ar. */
    private static void apagarPortico(ServerLevel n, BlockPos base) {
        n.getChunk(base.getX() >> 4, base.getZ() >> 4);
        for (ArmorStand a : n.getEntitiesOfClass(ArmorStand.class, new AABB(base).inflate(4), e -> e.getTags().contains(TAG_ROTULO))) a.discard();
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) for (int dy = -4; dy <= 4; dy++) {
            BlockPos b = base.offset(dx, dy, dz);
            n.setBlock(b, b.getY() < n.getSeaLevel() ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
        }
    }

    /** Pórtico 5×5: piso, quatro pilares com lanterna e o centro brilhante onde se pisa. `base` = piso do centro. */
    private static void porticoDe(ServerLevel n, BlockPos base, BlockState piso, BlockState pilar) {
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            boolean borda = Math.abs(dx) == 2 || Math.abs(dz) == 2;
            n.setBlock(base.offset(dx, 0, dz), dx == 0 && dz == 0 ? Blocks.CRYING_OBSIDIAN.defaultBlockState() : borda ? piso : Blocks.MOSS_BLOCK.defaultBlockState(), 2);
            for (int dy = 1; dy <= 4; dy++) n.setBlock(base.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 2);
            for (int dy = 1; dy <= 4; dy++) {   // apoio, para não flutuar em morro ou água
                BlockPos b = base.offset(dx, -dy, dz);
                BlockState e = n.getBlockState(b);
                if (!e.isAir() && e.getFluidState().isEmpty() && e.canBeReplaced() == false) break;
                n.setBlock(b, Blocks.STONE_BRICKS.defaultBlockState(), 2);
            }
        }
        for (int dx : new int[]{-2, 2}) for (int dz : new int[]{-2, 2}) {
            for (int dy = 1; dy <= 3; dy++) n.setBlock(base.offset(dx, dy, dz), pilar, 2);
            n.setBlock(base.offset(dx, 4, dz), Blocks.SEA_LANTERN.defaultBlockState(), 2);
        }
    }

    private static void rotulo(ServerLevel n, BlockPos p, String linha1, String linha2) {
        for (ArmorStand a : n.getEntitiesOfClass(ArmorStand.class, new AABB(p).inflate(4), e -> e.getTags().contains(TAG_ROTULO))) a.discard();
        String[] linhas = {linha1, linha2};
        for (int i = 0; i < linhas.length; i++) {
            ArmorStand a = EntityType.ARMOR_STAND.create(n);
            if (a == null) continue;
            a.moveTo(p.getX() + 0.5, p.getY() + 2.6 - i * 0.3, p.getZ() + 0.5, 0, 0);
            a.setInvisible(true);
            a.setNoGravity(true);
            a.setInvulnerable(true);
            a.setSilent(true);
            a.getPersistentData().putBoolean("frx_fixo", true);
            a.addTag(TAG_ROTULO);
            a.setCustomName(Component.literal(linhas[i]).withStyle(i == 0 ? ChatFormatting.DARK_GREEN : ChatFormatting.GRAY, i == 0 ? ChatFormatting.BOLD : ChatFormatting.ITALIC));
            a.setCustomNameVisible(true);
            n.addFreshEntity(a);
        }
    }

    private static void rotuloDoPortal(ServerLevel principal) {
        if (portal == null) return;
        rotulo(principal, portal, "🌍 Terras Inexploradas", ativa && numero > 0 ? "Expedição #" + numero + " · Rank " + RANK_MINIMO + "+" : "Ainda fechadas");
        rotuloDe = ativa ? numero : -1;
    }

    // ------------------------------------------------------------------ prêmios

    /*
     * Pontos = a mesma conta do ranking do site (pesos em Configuracao "expedicao_pesos", mandados junto com a config de jogo
     * como "expedicaoPesos"). A cada `expMarcoPontos` pontos, o jogador ganha moedas e uma parte da XP do nível. Quando a
     * expedição fecha, o 1º, o 2º e o 3º do ranking (com `expPodioMinPontos`) ganham o pódio (moedas + parte da XP do nível).
     * Quem estiver fora do jogo recebe ao entrar (frx_expedicao_premios.json). Tudo ajustável no painel (Engajamento).
     */
    private static double peso(String k, double padrao) {
        try { JsonObject o = ConfigJogo.secaoCrua("expedicaoPesos"); if (o != null && o.has(k)) return o.get(k).getAsDouble(); } catch (Exception ignorado) { }
        return padrao;
    }

    static long pontos(Ficha f) {
        double v = f.chunks.size() * peso("chunks", 0.5) + f.chefes * peso("chefes", 40) + f.estruturas.size() * peso("estruturas", 15)
                + f.tesouros.size() * peso("tesouros", 5) + (f.tempoMs / 60_000.0) * peso("minutos", 0.2);
        return Math.max(0, Math.round(v));
    }

    private static boolean premiosLigados() { return br.com.frxcode.frxworld.eventos.Engajamento.sim("expPremiosAtivo", true); }
    private static long passoMarco() { return Math.round(br.com.frxcode.frxworld.eventos.Engajamento.num("expMarcoPontos", 500, 50, 100_000)); }
    private static long moedasMarco() { return Math.round(br.com.frxcode.frxworld.eventos.Engajamento.num("expMarcoMoedas", 500, 0, 1_000_000)); }
    private static double xpMarcoPct() { return br.com.frxcode.frxworld.eventos.Engajamento.num("expMarcoXpPct", 2, 0, 100); }
    private static long minPodio() { return Math.round(br.com.frxcode.frxworld.eventos.Engajamento.num("expPodioMinPontos", 1000, 0, 1_000_000)); }
    private static final long[] PODIO_MOEDAS = {10_000, 6_000, 3_000};   // 100, 60 e 30 ouro
    private static final double[] PODIO_XP = {20, 12, 6};               // % da XP do nível
    private static long moedasPodio(int pos) { return Math.round(br.com.frxcode.frxworld.eventos.Engajamento.num("expPodioMoedas" + pos, PODIO_MOEDAS[pos - 1], 0, 10_000_000)); }
    private static double xpPodioPct(int pos) { return br.com.frxcode.frxworld.eventos.Engajamento.num("expPodioXpPct" + pos, PODIO_XP[pos - 1], 0, 500); }

    private static long xpDoNivel(ServerPlayer p, double pct) {
        int nivel = br.com.frxcode.frxworld.progressao.Progressao.dados(p).nivel();
        return Math.round(br.com.frxcode.frxworld.progressao.Progressao.xpParaProximo(nivel) * pct / 100.0);
    }

    /** A cada minuto: quem passou de mais um marco de pontos (estando no jogo) recebe na hora. */
    private static void pagarMarcos(MinecraftServer s) {
        if (!premiosLigados() || fichasDe != numero) return;
        long passo = passoMarco();
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            Ficha f = FICHAS.get(p.getUUID());
            if (f == null) continue;
            long pts = pontos(f);
            int m = (int) Math.min(Integer.MAX_VALUE, pts / passo);
            if (m <= f.marcos) continue;
            int novos = m - f.marcos;
            f.marcos = m;
            sujo = true;
            long moedas = moedasMarco() * novos;
            long xp = 0;
            for (int i = 0; i < novos; i++) xp += xpDoNivel(p, xpMarcoPct());
            if (moedas > 0) br.com.frxcode.frxworld.moedas.Moedas.dar(p, moedas);
            if (xp > 0) br.com.frxcode.frxworld.progressao.Progressao.ganharXp(p, xp);
            Sistema.avisar(p, "Expedição #" + numero + ": " + (m * passo) + " pontos!",
                    "+" + br.com.frxcode.frxworld.moedas.Moedas.texto(moedas) + " e +" + xp + " XP. Próximo prêmio em " + ((m + 1) * passo) + " pontos.", Sistema.OURO);
            p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, net.minecraft.sounds.SoundSource.PLAYERS, 0.6f, 1.3f);
        }
        gravarFichas();
    }

    private static Path arquivoPremios(MinecraftServer s) { return s.getWorldPath(LevelResource.ROOT).resolve("frx_expedicao_premios.json"); }

    private static JsonObject lerPremios(MinecraftServer s) {
        try { Path a = arquivoPremios(s); if (Files.exists(a)) return JsonParser.parseString(Files.readString(a, StandardCharsets.UTF_8)).getAsJsonObject(); }
        catch (Exception e) { FrxWorld.LOG.warn("Expedição: não li os prêmios pendentes: {}", e.toString()); }
        return new JsonObject();
    }

    private static void gravarPremios(MinecraftServer s, JsonObject o) {
        try { Files.writeString(arquivoPremios(s), GSON.toJson(o), StandardCharsets.UTF_8); }
        catch (Exception e) { FrxWorld.LOG.warn("Expedição: não gravei os prêmios pendentes: {}", e.toString()); }
    }

    /** Fim da expedição n: 1º, 2º e 3º do ranking (com o mínimo de pontos) ganham o pódio; todos recebem os marcos que faltaram pagar. */
    private static void premiarFim(MinecraftServer s, int n) {
        if (!premiosLigados() || FICHAS.isEmpty()) return;
        long passo = passoMarco(), min = Math.max(1, minPodio());
        // mesma ordem do ranking do site: mais pontos; empate, mais área
        List<Map.Entry<UUID, Ficha>> ordem = new ArrayList<>(FICHAS.entrySet());
        ordem.sort((a, b) -> {
            int c = Long.compare(pontos(b.getValue()), pontos(a.getValue()));
            return c != 0 ? c : Integer.compare(b.getValue().chunks.size(), a.getValue().chunks.size());
        });
        JsonObject pend = lerPremios(s);
        List<String> podio = new ArrayList<>();
        for (int i = 0; i < ordem.size(); i++) {
            Ficha f = ordem.get(i).getValue();
            long pts = pontos(f);
            int faltam = (int) Math.max(0, Math.min(Integer.MAX_VALUE, pts / passo) - f.marcos);
            int pos = i < 3 && pts >= min ? i + 1 : 0;
            if (faltam == 0 && pos == 0) continue;
            f.marcos += faltam;
            JsonObject j = new JsonObject();
            j.addProperty("expedicao", n);
            j.addProperty("pontos", pts);
            j.addProperty("marcos", faltam);
            j.addProperty("posicao", pos);
            String id = ordem.get(i).getKey().toString();
            JsonArray lista = pend.has(id) ? pend.getAsJsonArray(id) : new JsonArray();
            lista.add(j);
            pend.add(id, lista);
            if (pos > 0) podio.add(pos + "º " + f.nick + " (" + pts + " pts)");
        }
        gravarPremios(s, pend);
        if (!podio.isEmpty()) {
            String txt = "🏆 Expedição #" + n + " encerrada! Pódio: " + String.join(", ", podio) + ".";
            s.getPlayerList().broadcastSystemMessage(Component.literal(txt).withStyle(ChatFormatting.GOLD), false);
            br.com.frxcode.frxworld.acesso.Discord.avisar(txt);
        }
        for (ServerPlayer p : s.getPlayerList().getPlayers()) pagarPendente(p);
    }

    /** Paga o que ficou guardado para o jogador (prêmios de expedições que terminaram com ele fora do jogo). */
    private static void pagarPendente(ServerPlayer p) {
        if (!(p.level() instanceof ServerLevel)) return;
        MinecraftServer s = p.server;
        JsonObject pend = lerPremios(s);
        String id = p.getUUID().toString();
        if (!pend.has(id)) return;
        JsonArray lista = pend.getAsJsonArray(id);
        pend.remove(id);
        gravarPremios(s, pend);
        for (com.google.gson.JsonElement el : lista) {
            JsonObject j = el.getAsJsonObject();
            int n = j.get("expedicao").getAsInt(), marcos = j.get("marcos").getAsInt();
            int pos = j.has("posicao") ? j.get("posicao").getAsInt() : 0;
            boolean fim = pos >= 1 && pos <= 3;
            long moedas = moedasMarco() * marcos + (fim ? moedasPodio(pos) : 0);
            long xp = 0;
            for (int i = 0; i < marcos; i++) xp += xpDoNivel(p, xpMarcoPct());
            if (fim) xp += xpDoNivel(p, xpPodioPct(pos));
            if (moedas > 0) br.com.frxcode.frxworld.moedas.Moedas.dar(p, moedas);
            if (xp > 0) br.com.frxcode.frxworld.progressao.Progressao.ganharXp(p, xp);
            Sistema.avisar(p, fim ? pos + "º lugar na expedição #" + n + "!" : "Prêmios da expedição #" + n,
                    (fim ? "Você ficou em " + pos + "º no ranking, com " + j.get("pontos").getAsLong() + " pontos. " : "") + "+" + br.com.frxcode.frxworld.moedas.Moedas.texto(moedas) + " e +" + xp + " XP.", Sistema.OURO);
            if (fim) p.level().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, net.minecraft.sounds.SoundSource.PLAYERS, 1f, 1f);
        }
    }

    // ------------------------------------------------------------------ troca

    private static void trocar(MinecraftServer s, long agora) {
        ServerLevel n = s.getLevel(MUNDO);
        if (n != null) for (ServerPlayer p : new ArrayList<>(n.players()))
            voltarAoPrincipal(p, "A expedição #" + numero + " terminou. Você voltou ao mundo principal com tudo o que carregava.");
        avancar(agora);
        gravar();
        aplicarBorda(s);
        virarFichas(s, agora);
        enviar(s, numero, inicio, proxima, 0);
        s.getPlayerList().broadcastSystemMessage(Component.literal("🌍 A expedição #" + numero + " às Terras Inexploradas está aberta, com terras nunca vistas. Próxima troca: "
                + quando(proxima) + ".").withStyle(ChatFormatting.GREEN), false);
        br.com.frxcode.frxworld.acesso.Discord.avisar("🌍 **A expedição #" + numero + " às Terras Inexploradas está aberta**, com terras nunca vistas. Próxima troca: " + quando(proxima) + ".");
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent ev) {
        if (ev.phase != TickEvent.Phase.END) return;
        MinecraftServer s = ev.getServer();
        int t = s.getTickCount();
        if (t % 5 != 0) return;
        ServerLevel principal = s.getLevel(Level.OVERWORLD);
        ServerLevel n = s.getLevel(MUNDO);
        long agora = System.currentTimeMillis();

        // pórtico de entrada (mundo principal) e de volta (expedição)
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            if (p.isSpectator() || RECARGA.getOrDefault(p.getUUID(), 0L) > agora) continue;
            BlockPos pe = p.blockPosition();
            if (portal != null && p.level() == principal && pe.equals(portal.above())) { RECARGA.put(p.getUUID(), agora + 3000); tentarEntrar(p, false); }
            else if (volta != null && voltaDe == numero && p.level() == n && pe.equals(volta.above())) voltarAoPrincipal(p, "Você voltou das Terras Inexploradas.");
        }

        if (t % 20 != 0 || numero == 0) return;

        if (n != null && ativa) {
            if (t % 60 == 0) povoarMonstros(n);
            contarJogadores(s, n, agora);
            if (t % 100 == 0) procurarEstruturas(n);
            if (t % 1200 == 600) pagarMarcos(s);
            if (t % 1200 == 0 && sujo) { sujo = false; enviar(s, numero, inicio, proxima, 0); }
            if (t % 6000 == 0) gravarFichas();
        }

        // borda: quem passar é trazido de volta para dentro (a borda do Minecraft é do mundo principal)
        if (n != null) for (ServerPlayer p : n.players()) {
            if (dentro(p.getX(), p.getZ())) continue;
            int ra = raio(numero);
            double cx = centroX(numero) + 0.5, cz = centroZ(numero) + 0.5, lim = ra - 3;
            double x = Math.max(cx - lim, Math.min(cx + lim, p.getX())), z = Math.max(cz - lim, Math.min(cz + lim, p.getZ()));
            if (Math.abs(p.getX() - cx) > ra + 200 || Math.abs(p.getZ() - cz) > ra + 200) { voltarAoPrincipal(p, "Aquela expedição já terminou."); continue; }
            int y = n.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z));
            p.teleportTo(x, Math.max(p.getY(), y + 1), z);
            p.displayClientMessage(Component.literal("Fim da área desta expedição.").withStyle(ChatFormatting.RED), true);
        }

        if (!ativa) return;

        // rótulo do pórtico desatualizado (troca, abertura) e marca no mapa
        if (principal != null && portal != null && rotuloDe != numero && principal.isLoaded(portal)) { rotuloDoPortal(principal); gravar(); }
        if (portal != null && t % 100 == 0) for (ServerPlayer p : s.getPlayerList().getPlayers())
            if (p.tickCount > 100 && NO_MAPA.add(p.getUUID()))
                br.com.frxcode.frxworld.protecao.MapaJm.mostrar(p, "expedicao_portal", portal.getX() - 4, portal.getZ() - 4, portal.getX() + 4, portal.getZ() + 4, 0x2E7D32, 0.55f,
                        "🌍 Terras Inexploradas", "Portal das Terras Inexploradas (Rank " + RANK_MINIMO + "+)");

        // avisos e troca
        long resta = proxima - agora;
        if (resta <= 10 * 60_000 && resta > 60_000 && avisado == 0) {
            avisado = 10;
            s.getPlayerList().broadcastSystemMessage(Component.literal("🌍 A expedição #" + numero + " termina em 10 minutos. Quem estiver lá volta sozinho ao mundo principal, com tudo o que carrega. Baús e construções de lá somem.").withStyle(ChatFormatting.GOLD), false);
        }
        if (resta <= 60_000 && resta > 0 && avisado < 100) {
            avisado = 100;
            s.getPlayerList().broadcastSystemMessage(Component.literal("🌍 A expedição #" + numero + " termina em 1 minuto. A entrada já fechou.").withStyle(ChatFormatting.RED), false);
        }
        if (resta <= 0) trocar(s, agora);

        // pré-geração: área atual e depois a próxima, só com o servidor vazio
        if (t % 1200 == 0 && s.getPlayerCount() == 0) preGerar(s, agora);
        if (t % 40 == 0 && s.getPlayerCount() == 0 && !FILA.isEmpty()) colocarUma(s);
        // masmorra garantida (com o servidor vazio): da atual e da próxima, quando a área já foi pré-gerada
        if (t % 200 == 0 && s.getPlayerCount() == 0)
            for (int a : new int[]{numero, numero + 1})
                if (pronta >= a && !MASMORRAS.containsKey(a) && TENTOU_MASMORRA.getOrDefault(a, 0) < 3) { colocarMasmorra(s, a); break; }
    }

    private static void preGerar(MinecraftServer s, long agora) {
        if (agora - ultimaTarefa < 3 * 60_000) return;
        Path tarefa = FMLPaths.GAMEDIR.get().resolve("config").resolve("chunky").resolve("tasks").resolve(FrxWorld.MOD_ID).resolve("expedicao.properties");
        if (Files.exists(tarefa)) {
            Map<String, String> v = new HashMap<>();
            try {
                for (String l : Files.readAllLines(tarefa, StandardCharsets.ISO_8859_1)) {
                    int i = l.indexOf('=');
                    if (i > 0) v.put(l.substring(0, i).trim(), l.substring(i + 1).trim());
                }
            } catch (Exception e) { return; }
            boolean cancelada = "true".equals(v.get("cancelled"));
            int area = 0;
            try {
                double x = Double.parseDouble(v.getOrDefault("center-x", "0")), z = Double.parseDouble(v.getOrDefault("center-z", "0"));
                for (int k : new int[]{numero, numero + 1}) if (Math.abs(x - centroX(k)) < 2 && Math.abs(z - centroZ(k)) < 2) area = k;
            } catch (NumberFormatException e) { return; }
            if (!cancelada) {
                if (area != 0) return;   // gerando a área certa
                comando(s, "chunky cancel " + MUNDO.location());   // tarefa de uma área que já passou
                ultimaTarefa = agora;
                return;
            }
            if (area > pronta) { pronta = area; gravar(); FrxWorld.LOG.info("Expedição: área #{} pré-gerada", area); }
            if (area >= numero && povoada < area && FILA.isEmpty()) { montarFila(s, area); return; }
        }
        int alvo = pronta < numero ? numero : pronta < numero + 1 ? numero + 1 : 0;
        if (alvo == 0) return;
        FrxWorld.LOG.info("Expedição: pré-gerando a área #{} ({}, {})", alvo, centroX(alvo), centroZ(alvo));
        comando(s, "chunky world " + MUNDO.location());
        comando(s, "chunky shape square");
        comando(s, "chunky center " + centroX(alvo) + " " + centroZ(alvo));
        comando(s, "chunky radius " + raio(alvo));
        comando(s, "chunky start");
        ultimaTarefa = agora;
    }

    // ------------------------------------------------------------------ estruturas extras

    /**
     * A geração normal põe poucas estruturas numa área de 2000 × 2000, e quase todas do Minecraft. Depois de pré-gerar a
     * área (servidor vazio), o mod espalha ~60 estruturas SÓ de mods numa grade com sorteio (uma a cada 2 s, com o
     * servidor vazio), pelo comando /place structure. Para cada expedição ser única:
     *  - nenhuma estrutura (nem a mesma "família", como as variantes de bioma de uma torre) se repete na mesma área;
     *  - as usadas nas últimas expedições (USADAS, gravado no estado) vão para o fim da fila;
     *  - a fila alterna entre mods, para não sair tudo de um mod só.
     * A estrutura que não combina com o bioma do lugar é trocada pela próxima da fila.
     */
    private static final int EXTRAS_LADO = 8;   // grade 8 × 8 = até 64 lugares
    private static final int LEMBRAR = 6;
    private static final int CARREGAR = 6;      // raio em chunks carregado em volta de cada lugar (estruturas grandes precisam)       // quantas expedições anteriores contam como "já usadas"
    private static final java.util.Set<String> MODS_EXPLORACAO = java.util.Set.of("mvs", "repurposed_structures", "idas", "towns_and_towers", "nova_structures",
            "dungeons_arise", "born_in_chaos_v1", "dungeons_enhanced", "betterarcheology", "explorify", "graveyard", "structory", "structory_towers",
            "samurai_dynasty", "betterdungeons", "betterwitchhuts", "illagerinvasion", "mowziesmobs", "terralith", "fossil", "cataclysm", "aquamirae",
            "iceandfire", "dungeonnowloading", "betterdeserttemples", "betterjungletemples");
    private static final String[] FORA = {"ocean", "underwater", "sunken", "ship", "mineshaft", "nether", "end_", "the_end", "warped", "crimson", "basalt",
            "soul", "bastion", "fortress", "buried", "ruined_portal", "aether", "twilight", "deep_dark", "ancient_city", "stronghold", "trail_ruins",
            "monument", "lava", "sky", "floating", "iceberg", "acropolis", "sunken_city"};
    private static final String[] VARIANTES = {"_plains", "_plain", "_forest", "_taiga", "_desert", "_savanna", "_snowy", "_snow", "_jungle", "_grassy",
            "_badlands", "_swamp", "_mountain", "_birch", "_dark_forest", "_mesa", "_redsand", "_sand", "_autumn", "_cherry", "_mangrove", "_mushroom",
            "_stone", "_classic", "_iberian", "_mediterranean", "_oriental", "_rustic", "_swedish", "_small", "_large", "_medium", "_1", "_2", "_3"};
    private static final java.util.ArrayDeque<int[]> FILA = new java.util.ArrayDeque<>();
    private static final Map<Integer, List<String>> USADAS = new HashMap<>();
    private static final java.util.ArrayDeque<String> ORDEM = new java.util.ArrayDeque<>();
    private static final java.util.Set<String> FAMILIAS_AGORA = new java.util.HashSet<>();
    private static int povoada, povoando;
    private static List<String> candidatas;

    private static List<String> candidatas(MinecraftServer s) {
        if (candidatas != null) return candidatas;
        List<String> l = new ArrayList<>();
        for (ResourceLocation id : s.registryAccess().registryOrThrow(Registries.STRUCTURE).keySet()) {
            if (!MODS_EXPLORACAO.contains(id.getNamespace())) continue;
            String caminho = id.getPath();
            boolean ruim = false;
            for (String f : FORA) if (caminho.contains(f)) { ruim = true; break; }
            if (!ruim) l.add(id.toString());
        }
        java.util.Collections.sort(l);
        candidatas = l;
        FrxWorld.LOG.info("Expedição: {} estruturas de mods candidatas para espalhar", l.size());
        return l;
    }

    /** Família da estrutura: o mesmo prédio em variantes de bioma ou tamanho conta como um só. */
    private static String familia(String id) {
        String f = id.contains("/") ? id.substring(0, id.lastIndexOf('/')) + "/" + id.substring(id.lastIndexOf('/') + 1) : id;
        boolean mudou = true;
        while (mudou) {
            mudou = false;
            for (String v : VARIANTES) if (f.endsWith(v)) { f = f.substring(0, f.length() - v.length()); mudou = true; }
        }
        return f;
    }

    /** Ordem de uso desta área: primeiro o que não apareceu nas últimas expedições, alternando entre mods. */
    private static void montarOrdem(MinecraftServer s, int area) {
        ORDEM.clear();
        FAMILIAS_AGORA.clear();
        java.util.Set<String> recentes = new java.util.HashSet<>();
        for (Map.Entry<Integer, List<String>> e : USADAS.entrySet())
            if (e.getKey() < area && e.getKey() >= area - LEMBRAR) for (String id : e.getValue()) recentes.add(familia(id));
        java.util.Random r = new java.util.Random(area * 104729L + 17);
        for (int rodada = 0; rodada < 2; rodada++) {
            Map<String, List<String>> porMod = new java.util.TreeMap<>();
            for (String id : candidatas(s)) {
                boolean recente = recentes.contains(familia(id));
                if ((rodada == 0) == recente) continue;
                porMod.computeIfAbsent(id.substring(0, id.indexOf(':')), k -> new ArrayList<>()).add(id);
            }
            List<List<String>> grupos = new ArrayList<>(porMod.values());
            for (List<String> g : grupos) java.util.Collections.shuffle(g, r);
            java.util.Collections.shuffle(grupos, r);
            boolean sobrou = true;
            for (int k = 0; sobrou; k++) {
                sobrou = false;
                for (List<String> g : grupos) if (k < g.size()) { ORDEM.add(g.get(k)); sobrou = true; }
            }
        }
        FrxWorld.LOG.info("Expedição: área #{} com {} estruturas na fila ({} famílias usadas nas últimas {} expedições ficam no fim)",
                area, ORDEM.size(), recentes.size(), LEMBRAR);
    }

    private static void montarFila(MinecraftServer s, int area) {
        FILA.clear();
        povoando = area;
        USADAS.put(area, new ArrayList<>());
        montarOrdem(s, area);
        java.util.Random r = new java.util.Random(area * 7919L);
        int ra = raio(area), lado = ra >= RAIO_GRANDE ? EXTRAS_LADO_GRANDE : EXTRAS_LADO;
        int cx = centroX(area), cz = centroZ(area), passo = (ra * 2 - 200) / lado;
        List<int[]> lugares = new ArrayList<>();
        for (int i = 0; i < lado; i++) for (int j = 0; j < lado; j++) {
            int x = cx - ra + 100 + i * passo + r.nextInt(Math.max(1, passo - 60)) + 30;
            int z = cz - ra + 100 + j * passo + r.nextInt(Math.max(1, passo - 60)) + 30;
            if (Math.abs(x - cx) < 80 && Math.abs(z - cz) < 80) continue;   // longe do pórtico de chegada
            lugares.add(new int[]{x, z});
        }
        java.util.Collections.shuffle(lugares, r);
        FILA.addAll(lugares);
        FrxWorld.LOG.info("Expedição: espalhando estruturas na área #{} ({} lugares)", area, FILA.size());
    }

    private static void colocarUma(MinecraftServer s) {
        int[] lugar = FILA.poll();
        if (lugar == null) return;
        if (ORDEM.isEmpty()) montarOrdem(s, povoando);
        List<String> usadas = USADAS.computeIfAbsent(povoando, k -> new ArrayList<>());
        List<String> devolver = new ArrayList<>();
        // /place structure só aceita lugar carregado: carrega (do disco, a área já foi pré-gerada) os chunks em volta, neste mesmo tick
        ServerLevel nivel = s.getLevel(MUNDO);
        if (nivel == null) { FILA.addFirst(lugar); return; }
        int ccx = lugar[0] >> 4, ccz = lugar[1] >> 4;
        for (int dx = -CARREGAR; dx <= CARREGAR; dx++) for (int dz = -CARREGAR; dz <= CARREGAR; dz++) nivel.getChunk(ccx + dx, ccz + dz);
        for (int tentativa = 0; tentativa < 15 && !ORDEM.isEmpty(); tentativa++) {
            String id = ORDEM.poll();
            if (FAMILIAS_AGORA.contains(familia(id))) { tentativa--; continue; }
            int ok = 0;
            try { ok = s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(),
                    "execute in " + MUNDO.location() + " run place structure " + id + " " + lugar[0] + " 64 " + lugar[1]); }
            catch (Exception e) { ok = 0; }
            if (ok > 0) {
                FAMILIAS_AGORA.add(familia(id));
                usadas.add(id);
                FrxWorld.LOG.info("Expedição #{}: {} em {}, {}", povoando, id, lugar[0], lugar[1]);
                break;
            }
            devolver.add(id);   // não coube neste bioma (ou é maior que a área carregada): volta para o fim da fila e tenta em outro lugar
        }
        ORDEM.addAll(devolver);
        if (FILA.isEmpty()) {
            povoada = Math.max(povoada, povoando);
            USADAS.keySet().removeIf(n -> n < povoando - LEMBRAR);
            gravar();
            FrxWorld.LOG.info("Expedição: {} estruturas extras de mods na área #{} ({} mods diferentes)", usadas.size(), povoando,
                    usadas.stream().map(x -> x.substring(0, x.indexOf(':'))).distinct().count());
        }
    }

    // ------------------------------------------------------------------ masmorra garantida (marcada no mapa)

    /** Mods de masmorras e construções com chefe ou muitos monstros: uma delas é a masmorra de cada expedição. */
    private static final java.util.Set<String> MODS_MASMORRA = java.util.Set.of("dungeons_arise", "dungeons_enhanced", "betterdungeons", "cataclysm",
            "mowziesmobs", "idas", "born_in_chaos_v1", "graveyard", "dungeonnowloading", "iceandfire", "samurai_dynasty", "betterdeserttemples", "betterjungletemples");
    private static final String[] PALAVRAS_MASMORRA = {"dungeon", "tower", "castle", "fortress", "keep", "temple", "crypt", "catacomb", "lair", "citadel",
            "cathedral", "monastery", "prison", "mausoleum", "labyrinth", "sanctum", "factory", "arena", "palace", "stronghold", "pyramid", "ziggurat",
            "ruins", "shrine", "manor", "mansion", "bastion", "outpost", "colosseum", "cave", "den", "hideout", "abyss", "forge", "spire", "citadel"};

    /** Estrutura com cara de masmorra (nome com torre, castelo, cripta...) e não uma pequena (cova, poço, acampamento). */
    private static boolean pareceMasmorra(String id) {
        String p = id.substring(id.indexOf(':') + 1).toLowerCase(java.util.Locale.ROOT);
        if (p.contains("small") || p.contains("tiny") || p.contains("mini") || p.contains("grave") && !p.contains("crypt")) return false;
        for (String w : PALAVRAS_MASMORRA) if (p.contains(w)) return true;
        return false;
    }

    /** Masmorra de cada área: id, nome, x, z. */
    private static final Map<Integer, JsonObject> MASMORRAS = new HashMap<>();
    private static final Map<Integer, Integer> TENTOU_MASMORRA = new HashMap<>();

    /**
     * Põe a masmorra da área: uma estrutura de mod de masmorra, entre 250 e 650 blocos do centro, sempre diferente das últimas
     * expedições (as usadas nas últimas 12 vão para o fim da fila). Carrega os chunks em volta antes (a área já foi pré-gerada).
     */
    private static boolean colocarMasmorra(MinecraftServer s, int area) {
        ServerLevel nivel = s.getLevel(MUNDO);
        if (nivel == null) return false;
        TENTOU_MASMORRA.merge(area, 1, Integer::sum);
        java.util.Set<String> recentes = new java.util.HashSet<>();
        for (Map.Entry<Integer, JsonObject> e : MASMORRAS.entrySet()) if (e.getKey() != area) recentes.add(familia(e.getValue().get("id").getAsString()));
        java.util.Random r = new java.util.Random(area * 31337L + TENTOU_MASMORRA.get(area));
        // primeiro as que têm cara de masmorra de verdade (torre, castelo, cripta...), nunca vistas; depois o resto; repetidas no fim
        List<String> novasBoas = new ArrayList<>(), novas = new ArrayList<>(), velhas = new ArrayList<>();
        for (String id : candidatas(s)) {
            if (!MODS_MASMORRA.contains(id.substring(0, id.indexOf(':')))) continue;
            if (recentes.contains(familia(id))) velhas.add(id);
            else if (pareceMasmorra(id)) novasBoas.add(id);
            else novas.add(id);
        }
        java.util.Collections.shuffle(novasBoas, r);
        java.util.Collections.shuffle(novas, r);
        java.util.Collections.shuffle(velhas, r);
        List<String> ordem = new ArrayList<>(novasBoas);
        ordem.addAll(novas);
        ordem.addAll(velhas);
        if (ordem.isEmpty()) { FrxWorld.LOG.warn("Expedição: nenhuma estrutura de masmorra dos mods encontrada"); return false; }
        int cx = centroX(area), cz = centroZ(area), i = 0;
        for (int lugar = 0; lugar < 3; lugar++) {
            double ang = r.nextDouble() * Math.PI * 2, d = 250 + r.nextDouble() * 400;
            int x = cx + (int) (Math.cos(ang) * d), z = cz + (int) (Math.sin(ang) * d);
            int ccx = x >> 4, ccz = z >> 4;
            for (int dx = -8; dx <= 8; dx++) for (int dz = -8; dz <= 8; dz++) nivel.getChunk(ccx + dx, ccz + dz);
            for (int tentativa = 0; tentativa < 20 && i < ordem.size(); tentativa++, i++) {
                String id = ordem.get(i);
                int ok;
                try { ok = s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(),
                        "execute in " + MUNDO.location() + " run place structure " + id + " " + x + " 64 " + z); }
                catch (Exception e) { ok = 0; }
                if (ok <= 0) continue;
                JsonObject m = new JsonObject();
                m.addProperty("id", id);
                m.addProperty("nome", nomeEstrutura(new ResourceLocation(id)));
                m.addProperty("x", x);
                m.addProperty("z", z);
                MASMORRAS.put(area, m);
                USADAS.computeIfAbsent(area, k -> new ArrayList<>()).add(id);
                if (area == povoando) FAMILIAS_AGORA.add(familia(id));
                gravar();
                FrxWorld.LOG.info("Expedição #{}: masmorra {} em {}, {}", area, id, x, z);
                return true;
            }
        }
        FrxWorld.LOG.warn("Expedição #{}: não consegui pôr a masmorra (tentativa {})", area, TENTOU_MASMORRA.get(area));
        return false;
    }

    // ------------------------------------------------------------------ mais monstros, de todos os mods

    /**
     * Quantos monstros manter em volta de cada jogador (48 blocos): 10 de dia na superfície, 16 de noite ou em caverna.
     * Era 30 a qualquer hora, com 3 novos a cada 3 s, e não dava para explorar. Agora nasce 1 por vez, no máximo a cada 9 s
     * por jogador, e mais longe (30 a 46 blocos), para a área limpa ficar limpa por um tempo.
     */
    private static final int MONSTROS_DIA = 10, MONSTROS_NOITE = 16, MONSTROS_RAIO = 48;
    private static final long MONSTROS_PAUSA_MS = 9_000L;
    private static final java.util.Map<java.util.UUID, Long> MONSTROS_PROXIMO = new java.util.HashMap<>();
    private static final java.util.Set<String> MONSTROS_FORA = java.util.Set.of("minecraft:ender_dragon", "minecraft:wither", "minecraft:warden", "minecraft:elder_guardian",
            "minecraft:giant", "minecraft:ghast", "minecraft:shulker", "minecraft:vex", "minecraft:guardian", "minecraft:endermite", "minecraft:silverfish", "minecraft:illusioner");
    private static List<EntityType<?>> poolMonstros;
    private static final java.util.Set<EntityType<?>> MONSTROS_RUINS = new java.util.HashSet<>();

    /** Todos os monstros do jogo e dos mods que andam em terra (sem chefes, sem os do servidor e sem os de água ou lava). */
    private static List<EntityType<?>> poolMonstros() {
        if (poolMonstros != null) return poolMonstros;
        List<EntityType<?>> l = new ArrayList<>();
        for (EntityType<?> t : net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE) {
            if (t.getCategory() != net.minecraft.world.entity.MobCategory.MONSTER || t.is(net.minecraftforge.common.Tags.EntityTypes.BOSSES)) continue;
            ResourceLocation id = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(t);
            if (FrxWorld.MOD_ID.equals(id.getNamespace()) || "easy_npc".equals(id.getNamespace()) || MONSTROS_FORA.contains(id.toString())) continue;
            var lugar = net.minecraft.world.entity.SpawnPlacements.getPlacementType(t);
            if (lugar == net.minecraft.world.entity.SpawnPlacements.Type.IN_WATER || lugar == net.minecraft.world.entity.SpawnPlacements.Type.IN_LAVA) continue;
            l.add(t);
        }
        poolMonstros = l;
        FrxWorld.LOG.info("Expedição: {} tipos de monstro (de todos os mods) para reforçar a área", l.size());
        return l;
    }

    /** Chão perto da altura y (para quem está em caverna): bloco firme embaixo e dois livres em cima. */
    private static int chao(ServerLevel n, int x, int y, int z) {
        for (int yy = y + 6; yy >= y - 10; yy--) {
            BlockPos b = new BlockPos(x, yy, z);
            if (n.getBlockState(b.below()).isFaceSturdy(n, b.below(), net.minecraft.core.Direction.UP) && n.getBlockState(b).isAir() && n.getBlockState(b.above()).isAir()) return yy;
        }
        return Integer.MIN_VALUE;
    }

    /** A cada 3 s: em volta de cada jogador, completa aos poucos até o alvo com monstros sorteados entre todos os mods (1 de cada vez). */
    private static void povoarMonstros(ServerLevel n) {
        List<EntityType<?>> pool = poolMonstros();
        if (pool.isEmpty()) return;
        net.minecraft.util.RandomSource r = n.random;
        for (ServerPlayer p : n.players()) {
            if (p.isSpectator() || p.isCreative()) continue;
            long agora = System.currentTimeMillis();
            if (agora < MONSTROS_PROXIMO.getOrDefault(p.getUUID(), 0L)) continue;
            int perto = n.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(MONSTROS_RAIO), m -> m instanceof net.minecraft.world.entity.monster.Enemy).size();
            boolean escuro = !n.isDay() || p.getBlockY() < n.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getBlockX(), p.getBlockZ()) - 12;
            int alvo = (int) (escuro ? br.com.frxcode.frxworld.progressao.ConfigJogo.combate("expMonstrosNoite", MONSTROS_NOITE, 0, 60) : br.com.frxcode.frxworld.progressao.ConfigJogo.combate("expMonstrosDia", MONSTROS_DIA, 0, 60));
            for (int k = 0; k < Math.min(1, alvo - perto); k++) {
                MONSTROS_PROXIMO.put(p.getUUID(), agora + (long) (br.com.frxcode.frxworld.progressao.ConfigJogo.combate("expPausaSeg", MONSTROS_PAUSA_MS / 1000.0, 1, 120) * 1000));
                double ang = r.nextDouble() * Math.PI * 2, d = 30 + r.nextDouble() * 16;
                int x = (int) Math.floor(p.getX() + Math.cos(ang) * d), z = (int) Math.floor(p.getZ() + Math.sin(ang) * d);
                if (!dentro(x, z) || !n.hasChunkAt(new BlockPos(x, 64, z))) continue;
                if (volta != null && volta.distSqr(new BlockPos(x, volta.getY(), z)) < 32 * 32) continue;   // a chegada fica tranquila
                int sup = n.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                int y = Math.abs(p.getBlockY() - sup) > 12 ? chao(n, x, p.getBlockY(), z) : sup;
                if (y == Integer.MIN_VALUE) continue;
                EntityType<?> t = pool.get(r.nextInt(pool.size()));
                if (MONSTROS_RUINS.contains(t)) continue;
                net.minecraft.world.entity.Entity e;
                try { e = t.create(n); } catch (Exception ex) { MONSTROS_RUINS.add(t); continue; }
                if (!(e instanceof net.minecraft.world.entity.Mob m)) { MONSTROS_RUINS.add(t); continue; }
                m.moveTo(x + 0.5, y, z + 0.5, r.nextFloat() * 360, 0);
                if (m.getMaxHealth() > 150) { MONSTROS_RUINS.add(t); continue; }   // mini-chefe sem marca de chefe: fica para as masmorras
                if (!n.noCollision(m) || n.containsAnyLiquid(m.getBoundingBox())) continue;
                try { m.finalizeSpawn(n, n.getCurrentDifficultyAt(m.blockPosition()), net.minecraft.world.entity.MobSpawnType.NATURAL, null, null); }
                catch (Exception ex) { MONSTROS_RUINS.add(t); continue; }
                m.getPersistentData().putBoolean("frx_exp_extra", true);
                n.addFreshEntity(m);
            }
        }
    }

    private static void comando(MinecraftServer s, String c) {
        try { s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), c); }
        catch (Exception e) { FrxWorld.LOG.warn("Expedição: {} falhou: {}", c, e.toString()); }
    }

    // ------------------------------------------------------------------ regras

    /** Morrer na expedição não é morte: volta ao mundo principal com tudo e fica 30 min sem poder entrar. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void aoMorrer(LivingDeathEvent ev) {
        if (!(ev.getEntity() instanceof ServerPlayer p) || !naExpedicao(p.level())) return;
        ev.setCanceled(true);
        p.setHealth(p.getMaxHealth());
        p.clearFire();
        p.setAirSupply(p.getMaxAirSupply());
        for (MobEffectInstance e : new ArrayList<>(p.getActiveEffects()))
            if (e.getEffect().getCategory() == MobEffectCategory.HARMFUL) p.removeEffect(e.getEffect());
        if (contando(p)) ficha(p).mortes++;
        p.getPersistentData().putLong("frx_exp_bloqueio", System.currentTimeMillis() + ESPERA_MORTE_MS);
        voltarAoPrincipal(p, null);
        Sistema.avisar(p, "Você caiu na expedição", "Voltou ao mundo principal com todos os seus itens. Pode entrar de novo em 30 minutos.", Sistema.VERMELHO);
    }

    /**
     * Ninguém ENTRA na expedição por portal de mod, waystone ou comando de outro sistema: só pelo pórtico (rank D).
     * SAIR é livre para jogadores: Pedra de Teleporte / pergaminhos de waystone e afins levam de volta para casa.
     * (Portais não acendem lá dentro e waystones não podem ser colocadas, então não há como abrir caminho de volta para dentro.)
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public void aoViajar(EntityTravelToDimensionEvent ev) {
        boolean deLa = naExpedicao(ev.getEntity().level()), paraLa = ev.getDimension() == MUNDO;
        if (!deLa && !paraLa) return;
        if (PERMITIDO.contains(ev.getEntity().getUUID())) return;
        if (deLa && !paraLa && ev.getEntity() instanceof ServerPlayer) { sujo = true; return; }
        if (ev.getEntity() instanceof ServerPlayer p && admin(p)) return;
        ev.setCanceled(true);
        if (ev.getEntity() instanceof ServerPlayer p)
            p.displayClientMessage(Component.literal(deLa ? "Portais não funcionam nas Terras Inexploradas. Use o pórtico da chegada." : "Só se entra nas Terras Inexploradas pelo pórtico.").withStyle(ChatFormatting.RED), true);
    }

    @SubscribeEvent
    public void aoAcenderPortal(BlockEvent.PortalSpawnEvent ev) {
        if (ev.getLevel() instanceof Level l && naExpedicao(l)) ev.setCanceled(true);
    }

    @SubscribeEvent
    public void aoUsarBloco(PlayerInteractEvent.RightClickBlock ev) {
        if (!naExpedicao(ev.getLevel())) return;
        BlockState b = ev.getLevel().getBlockState(ev.getPos());
        boolean olhoNoPortal = b.is(Blocks.END_PORTAL_FRAME) && ev.getItemStack().is(Items.ENDER_EYE);
        boolean cama = b.getBlock() instanceof net.minecraft.world.level.block.BedBlock || b.is(Blocks.RESPAWN_ANCHOR);
        if (!olhoNoPortal && !cama) return;
        ev.setCanceled(true);
        if (ev.getEntity() instanceof ServerPlayer p)
            p.displayClientMessage(Component.literal(olhoNoPortal ? "O portal do End não desperta nas Terras Inexploradas." : "Não dá para dormir nem marcar retorno nas Terras Inexploradas.").withStyle(ChatFormatting.RED), true);
    }

    @SubscribeEvent
    public void aoMarcarRetorno(PlayerSetSpawnEvent ev) {
        if (ev.getSpawnLevel() == MUNDO) ev.setCanceled(true);
    }

    @SubscribeEvent
    public void aoColocar(BlockEvent.EntityPlaceEvent ev) {
        if (!(ev.getLevel() instanceof Level l) || !naExpedicao(l)) return;
        ResourceLocation id = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(ev.getPlacedBlock().getBlock());
        if (id == null || !id.getNamespace().equals("waystones")) return;
        ev.setCanceled(true);
        if (ev.getEntity() instanceof ServerPlayer p) p.displayClientMessage(Component.literal("Waystones não funcionam nas Terras Inexploradas.").withStyle(ChatFormatting.RED), true);
    }

    private static boolean noPortico(Level l, BlockPos b) {
        BlockPos c = l.dimension() == Level.OVERWORLD ? portal : naExpedicao(l) && voltaDe == numero ? volta : null;
        return c != null && Math.abs(b.getX() - c.getX()) <= 2 && Math.abs(b.getZ() - c.getZ()) <= 2 && b.getY() >= c.getY() - 1 && b.getY() <= c.getY() + 4;
    }

    @SubscribeEvent
    public void aoQuebrar(BlockEvent.BreakEvent ev) {
        if (ev.getLevel() instanceof Level l && noPortico(l, ev.getPos()) && !(ev.getPlayer() instanceof ServerPlayer p && admin(p))) ev.setCanceled(true);
    }

    @SubscribeEvent
    public void aoExplodir(ExplosionEvent.Detonate ev) {
        ev.getAffectedBlocks().removeIf(b -> noPortico(ev.getLevel(), b));
    }

    /** Quem saiu do jogo dentro de uma expedição que já terminou volta ao mundo principal ao entrar. */
    @SubscribeEvent
    public void aoEntrar(PlayerEvent.PlayerLoggedInEvent ev) {
        if (ev.getEntity() instanceof ServerPlayer pp) pp.server.execute(() -> pagarPendente(pp));
        if (!(ev.getEntity() instanceof ServerPlayer p) || !naExpedicao(p.level())) return;
        if (!ativa || p.getPersistentData().getInt("frx_exp_num") != numero || !dentro(p.getX(), p.getZ()))
            voltarAoPrincipal(p, "A expedição em que você estava terminou. Você voltou ao mundo principal com tudo o que carregava.");
        else p.server.execute(() -> marcarNaExpedicao(p));
    }

    @SubscribeEvent
    public void aoSair(PlayerEvent.PlayerLoggedOutEvent ev) {
        NO_MAPA.remove(ev.getEntity().getUUID());
        RECARGA.remove(ev.getEntity().getUUID());
    }

    // ------------------------------------------------------------------ comandos

    private static int info(CommandContext<CommandSourceStack> c, boolean detalhe) {
        long agora = System.currentTimeMillis();
        CommandSourceStack f = c.getSource();
        if (!ativa || numero == 0) {
            f.sendSuccess(() -> Component.literal("🌍 As Terras Inexploradas ainda não foram abertas.").withStyle(ChatFormatting.GRAY), false);
            if (!detalhe) return 1;
        } else {
            String data = Instant.ofEpochMilli(inicio).atZone(FUSO).format(DATA);
            f.sendSuccess(() -> Component.literal("╔══════════════════════════╗\n").withStyle(ChatFormatting.DARK_GREEN)
                    .append(Component.literal("      EXPEDIÇÃO #" + numero + "\n").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD))
                    .append(Component.literal("╠══════════════════════════╣\n").withStyle(ChatFormatting.DARK_GREEN))
                    .append(Component.literal(" Aberta em: " + data + "\n Tamanho: " + (raio(numero) * 2) + " × " + (raio(numero) * 2) + "\n Troca: " + quando(proxima)
                            + " (em " + falta(agora) + ")\n Acesso: Rank " + RANK_MINIMO + " ou mais\n").withStyle(ChatFormatting.WHITE))
                    .append(Component.literal("╚══════════════════════════╝").withStyle(ChatFormatting.DARK_GREEN)), false);
        }
        if (detalhe) {
            String extra = "ativa=" + ativa + " · centro " + centroX(Math.max(1, numero)) + ", " + centroZ(Math.max(1, numero)) + " · pré-gerada até #" + pronta
                    + " · próxima área " + centroX(numero + 1) + ", " + centroZ(numero + 1)
                    + " · pórtico " + (portal == null ? "não colocado" : portal.getX() + ", " + portal.getY() + ", " + portal.getZ())
                    + " · volta " + (volta != null && voltaDe == numero ? volta.getX() + ", " + volta.getY() + ", " + volta.getZ() : "ainda não feita");
            f.sendSuccess(() -> Component.literal(extra).withStyle(ChatFormatting.GRAY), false);
        }
        return 1;
    }

    @SubscribeEvent
    public void comandos(RegisterCommandsEvent ev) {
        ev.getDispatcher().register(Commands.literal("expedicao")
                .executes(c -> info(c, false))
                .then(Commands.literal("sair").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    if (!naExpedicao(p.level())) { c.getSource().sendFailure(Component.literal("Você não está numa expedição.")); return 0; }
                    voltarAoPrincipal(p, "Você voltou das Terras Inexploradas.");
                    return 1;
                }))
                .then(Commands.literal("info").requires(c -> c.hasPermission(2)).executes(c -> info(c, true)))
                .then(Commands.literal("ir").requires(c -> c.hasPermission(2)).executes(c -> {
                    tentarEntrar(c.getSource().getPlayerOrException(), true);   // funciona fechada: é o teste antes de abrir
                    return 1;
                }))
                .then(Commands.literal("portal").requires(c -> c.hasPermission(2)).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    if (p.level().dimension() != Level.OVERWORLD) { c.getSource().sendFailure(Component.literal("O pórtico fica no mundo principal.")); return 0; }
                    ServerLevel principal = (ServerLevel) p.level();
                    if (portal != null && principal.isLoaded(portal))
                        for (ArmorStand a : principal.getEntitiesOfClass(ArmorStand.class, new AABB(portal).inflate(4), e -> e.getTags().contains(TAG_ROTULO))) a.discard();
                    portal = p.blockPosition().below();
                    porticoDe(principal, portal, Blocks.PRISMARINE_BRICKS.defaultBlockState(), Blocks.DARK_PRISMARINE.defaultBlockState());
                    rotuloDoPortal(principal);
                    NO_MAPA.clear();
                    gravar();
                    c.getSource().sendSuccess(() -> Component.literal("Pórtico das Terras Inexploradas em " + portal.getX() + ", " + portal.getY() + ", " + portal.getZ() + "."), true);
                    return 1;
                }))
                .then(Commands.literal("abrir").requires(c -> c.hasPermission(2)).executes(c -> {
                    ativa = true;
                    if (numero == 0) avancar(System.currentTimeMillis());
                    gravar();
                    virarFichas(c.getSource().getServer(), System.currentTimeMillis());
                    enviar(c.getSource().getServer(), numero, inicio, proxima, 0);
                    aplicarBorda(c.getSource().getServer());
                    rotuloDe = -2;
                    c.getSource().sendSuccess(() -> Component.literal("Terras Inexploradas abertas: expedição #" + numero + ", troca " + quando(proxima) + "."), true);
                    return 1;
                }))
                .then(Commands.literal("fechar").requires(c -> c.hasPermission(2)).executes(c -> {
                    ativa = false;
                    gravar();
                    ServerLevel n = c.getSource().getServer().getLevel(MUNDO);
                    if (n != null) for (ServerPlayer p : new ArrayList<>(n.players())) voltarAoPrincipal(p, "As Terras Inexploradas foram fechadas.");
                    rotuloDe = -2;
                    c.getSource().sendSuccess(() -> Component.literal("Terras Inexploradas fechadas (a área atual fica guardada)."), true);
                    return 1;
                }))
                .then(Commands.literal("trocar").requires(c -> c.hasPermission(2)).executes(c -> {
                    if (!ativa || numero == 0) { c.getSource().sendFailure(Component.literal("Abra primeiro com /expedicao abrir.")); return 0; }
                    trocar(c.getSource().getServer(), System.currentTimeMillis());
                    c.getSource().sendSuccess(() -> Component.literal("Expedição trocada: agora é a #" + numero + ". As áreas velhas são apagadas no próximo reinício."), true);
                    return 1;
                }))
                .then(Commands.literal("estruturas").requires(c -> c.hasPermission(2)).executes(c -> {
                    if (numero == 0) { c.getSource().sendFailure(Component.literal("Ainda não há expedição.")); return 0; }
                    montarFila(c.getSource().getServer(), numero);
                    c.getSource().sendSuccess(() -> Component.literal("Espalhando " + FILA.size() + " estruturas na expedição #" + numero + " (uma a cada 2 s, com o servidor vazio). Acompanhe no log."), true);
                    return 1;
                }))
                .then(Commands.literal("masmorra").requires(c -> c.hasPermission(2)).executes(c -> {
                    if (numero == 0) { c.getSource().sendFailure(Component.literal("Ainda não há expedição.")); return 0; }
                    MASMORRAS.remove(numero);   // a contagem de tentativas continua: cada vez sorteia outra
                    boolean ok = colocarMasmorra(c.getSource().getServer(), numero);
                    ServerLevel nv = c.getSource().getServer().getLevel(MUNDO);
                    if (ok && nv != null) for (ServerPlayer p : nv.players()) marcarNaExpedicao(p);
                    JsonObject m = MASMORRAS.get(numero);
                    c.getSource().sendSuccess(() -> Component.literal(ok ? "Masmorra da expedição #" + numero + ": " + m.get("nome").getAsString() + " em " + m.get("x").getAsInt() + ", " + m.get("z").getAsInt()
                            : "Não consegui colocar uma masmorra agora (veja o log)."), true);
                    return ok ? 1 : 0;
                }))
                .then(Commands.literal("novocentro").requires(c -> c.hasPermission(2)).executes(c -> {
                    if (numero == 0) { c.getSource().sendFailure(Component.literal("Ainda não há expedição.")); return 0; }
                    CENTROS.remove(numero);
                    int[] novo = centro(numero);
                    aplicarBorda(c.getSource().getServer());
                    pronta = Math.min(pronta, numero - 1);
                    ultimaTarefa = 0;
                    gravar();
                    c.getSource().sendSuccess(() -> Component.literal("Centro da expedição #" + numero + ": " + novo[0] + ", " + novo[1] + ". O pórtico de chegada é refeito na próxima entrada."), true);
                    return 1;
                }))
                .then(Commands.literal("historico").requires(c -> c.hasPermission(2)).executes(c -> {
                    StringBuilder b = new StringBuilder("Últimas expedições:");
                    for (int i = Math.max(0, historico.size() - 10); i < historico.size(); i++) {
                        JsonObject h = historico.get(i).getAsJsonObject();
                        b.append("\n #").append(h.get("numero").getAsInt()).append(" · ").append(h.get("data").getAsString())
                                .append(" · centro ").append(h.get("centroX").getAsInt()).append(", ").append(h.get("centroZ").getAsInt());
                    }
                    c.getSource().sendSuccess(() -> Component.literal(b.toString()), false);
                    return 1;
                })));
    }
}
