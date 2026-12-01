package br.com.frxcode.frxworld.testes;

import br.com.frxcode.frxworld.FrxWorld;
import br.com.frxcode.frxworld.aventura.X1;
import br.com.frxcode.frxworld.blocos.TriagemTeste;
import br.com.frxcode.frxworld.moedas.Moedas;
import br.com.frxcode.frxworld.progressao.ClassesEquip;
import br.com.frxcode.frxworld.progressao.ConfigJogo;
import br.com.frxcode.frxworld.progressao.DadosJogador;
import br.com.frxcode.frxworld.progressao.Guilda;
import br.com.frxcode.frxworld.progressao.Progressao;
import br.com.frxcode.frxworld.progressao.Registro;
import br.com.frxcode.frxworld.protecao.Terrenos;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.scores.Team;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.TradeWithVillagerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Testes automáticos com jogadores falsos (sem cliente), para conferir sistemas sem precisar de gente online.
 *  /frx teste fenda             gera 7 masmorras da Fenda e confere caminhos, selos e passagens escondidas
 *  /frx teste tudo              todos os testes rápidos (também rodam sozinhos 2 minutos depois de o servidor ligar)
 *  /frx teste x1 [a b]          duelo: cada kit e itens próprios, com e sem habilidades; com a b, cópias de jogadores reais
 *  /frx teste xp | economia | classes | mesa | terrenos | racas | missoes | lojas | habilidades
 *  /frx teste raiox [nick]      vida, ataque, armadura e de onde vem cada bônus de cada jogador (do arquivo salvo)
 * O resultado sai no chat de quem rodou e no log com "[TESTE]". O "tudo" também grava <mundo>/frx_testes.json (painel).
 * Os bonecos nunca são salvos, não aparecem no painel e não entram no registro de equilíbrio.
 * O que não dá para testar assim: telas, teclas, movimento e o que só existe no cliente.
 */
public class Testes {
    /** Jogador falso que leva dano e fere como um jogador de verdade (o FakePlayer do Forge é invulnerável e não fere ninguém). */
    public static class Boneco extends FakePlayer {
        public Boneco(ServerLevel nivel, GameProfile perfil) { super(nivel, perfil); semProtecaoDeChegada(); }

        /** Jogador novo nasce com 3 s de proteção (spawnInvulnerableTime = 60), que só cai no tick; o boneco não tem tick. */
        public void semProtecaoDeChegada() {
            try { net.minecraftforge.fml.util.ObfuscationReflectionHelper.setPrivateValue(net.minecraft.server.level.ServerPlayer.class, this, 0, "f_8921_"); }
            catch (Exception e) { FrxWorld.LOG.warn("[TESTE] não tirei a proteção de chegada: {}", e.toString()); }
        }

        @Override
        public boolean isInvulnerableTo(DamageSource fonte) {
            return isRemoved() || (getAbilities().invulnerable && !fonte.is(DamageTypeTags.BYPASSES_INVULNERABILITY));
        }

        @Override
        public boolean canHarmPlayer(Player outro) {
            if (getServer() == null || !getServer().isPvpAllowed()) return false;
            Team t = getTeam(), t2 = outro.getTeam();
            return t == null || !t.isAlliedTo(t2) || t.isAllowFriendlyFire();
        }

        private final java.util.Map<EquipmentSlot, ItemStack> aplicado = new java.util.EnumMap<>(EquipmentSlot.class);

        /** Atributos de arma e armadura (dano, armadura...): no jogador de verdade isso é feito no tick, que o boneco não tem. */
        public void atualizarEquipamento() {
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                ItemStack velho = aplicado.get(slot), novo = getItemBySlot(slot);
                if (velho != null && !velho.isEmpty()) getAttributes().removeAttributeModifiers(velho.getAttributeModifiers(slot));
                if (!novo.isEmpty()) getAttributes().addTransientAttributeModifiers(novo.getAttributeModifiers(slot));
                aplicado.put(slot, novo.copy());
            }
            X1.reajustarKit(this);
        }

        /** Barra de ataque cheia (como quem espera o golpe carregar). */
        public void carregar() { this.attackStrengthTicker = 200; }
    }

    // ------------------------------------------------------------------ escuta: em que etapa o golpe some

    private static boolean ouvindo;
    private static final List<String> ETAPAS = new ArrayList<>();

    private static void anotar(String etapa, net.minecraft.world.entity.Entity alvo, float valor, boolean cancelado) {
        if (!ouvindo || !(alvo instanceof Boneco)) return;
        ETAPAS.add(etapa + (cancelado ? " CANCELADO" : "") + (valor > 0 ? " (" + Math.round(valor * 10) / 10.0 + ")" : ""));
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true) public void m1(AttackEntityEvent e) { anotar("golpe:HIGHEST", e.getTarget(), 0, e.isCanceled()); }
    @SubscribeEvent(priority = EventPriority.NORMAL, receiveCanceled = true) public void m2(AttackEntityEvent e) { anotar("golpe:NORMAL", e.getTarget(), 0, e.isCanceled()); }
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true) public void m3(AttackEntityEvent e) { anotar("golpe:LOWEST", e.getTarget(), 0, e.isCanceled()); }
    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true) public void a1(LivingAttackEvent e) { anotar("ataque:HIGHEST", e.getEntity(), e.getAmount(), e.isCanceled()); }
    @SubscribeEvent(priority = EventPriority.HIGH, receiveCanceled = true) public void a2(LivingAttackEvent e) { anotar("ataque:HIGH", e.getEntity(), e.getAmount(), e.isCanceled()); }
    @SubscribeEvent(priority = EventPriority.NORMAL, receiveCanceled = true) public void a3(LivingAttackEvent e) { anotar("ataque:NORMAL", e.getEntity(), e.getAmount(), e.isCanceled()); }
    @SubscribeEvent(priority = EventPriority.LOW, receiveCanceled = true) public void a4(LivingAttackEvent e) { anotar("ataque:LOW", e.getEntity(), e.getAmount(), e.isCanceled()); }
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true) public void a5(LivingAttackEvent e) { anotar("ataque:LOWEST", e.getEntity(), e.getAmount(), e.isCanceled()); }
    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true) public void h1(LivingHurtEvent e) { anotar("ferida:HIGHEST", e.getEntity(), e.getAmount(), e.isCanceled()); }
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true) public void h2(LivingHurtEvent e) { anotar("ferida:LOWEST", e.getEntity(), e.getAmount(), e.isCanceled()); }
    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true) public void d1(LivingDamageEvent e) { anotar("dano:HIGHEST", e.getEntity(), e.getAmount(), e.isCanceled()); }
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true) public void d2(LivingDamageEvent e) { anotar("dano:LOWEST", e.getEntity(), e.getAmount(), e.isCanceled()); }

    // ------------------------------------------------------------------ comandos e rodada automática

    @SubscribeEvent
    public void comandos(RegisterCommandsEvent ev) {
        ev.getDispatcher().register(Commands.literal("frx").requires(s -> s.hasPermission(2))
                .then(Commands.literal("teste")
                        .then(Commands.literal("tudo").executes(ctx -> tudo(ctx.getSource(), false)))
                        .then(Commands.literal("xp").executes(ctx -> um(ctx.getSource(), "XP", Testes::testeXp)))
                        .then(Commands.literal("economia").executes(ctx -> um(ctx.getSource(), "Economia", Testes::testeEconomia)))
                        .then(Commands.literal("classes").executes(ctx -> um(ctx.getSource(), "Classes e escudos", Testes::testeClasses)))
                        .then(Commands.literal("mesa").executes(ctx -> um(ctx.getSource(), "Mesa de Triagem", Testes::testeMesa)))
                        .then(Commands.literal("terrenos").executes(ctx -> um(ctx.getSource(), "Terrenos", Testes::testeTerrenos)))
                        .then(Commands.literal("habilidades").executes(ctx -> um(ctx.getSource(), "Habilidades das classes", TestesJogo::habilidades)))
                        .then(Commands.literal("lojas").executes(ctx -> um(ctx.getSource(), "Brechas nas lojas", TestesJogo::lojas)))
                        .then(Commands.literal("racas").executes(ctx -> um(ctx.getSource(), "Raças", TestesJogo::racas)))
                        .then(Commands.literal("missoes").executes(ctx -> um(ctx.getSource(), "Missões", TestesJogo::missoes)))
                        .then(Commands.literal("fenda").executes(ctx -> um(ctx.getSource(), "Fenda (masmorras dos portais)", TestesJogo::fenda)))
                        .then(Commands.literal("reino").executes(ctx -> um(ctx.getSource(), "Guerra dos Reinos", Testes::testeReino)))
                        .then(Commands.literal("raiox").executes(ctx -> raiox(ctx.getSource(), null))
                                .then(Commands.argument("nick", StringArgumentType.word()).executes(ctx -> raiox(ctx.getSource(), StringArgumentType.getString(ctx, "nick")))))
                        .then(Commands.literal("x1").executes(ctx -> um(ctx.getSource(), "X1", r -> testeX1(r, null, null)))
                                .then(Commands.argument("a", StringArgumentType.word())
                                        .then(Commands.argument("b", StringArgumentType.word())
                                                .executes(ctx -> um(ctx.getSource(), "X1", r -> testeX1(r, StringArgumentType.getString(ctx, "a"), StringArgumentType.getString(ctx, "b")))))))));
    }

    private static long rodarEm = -1;

    @SubscribeEvent
    public void aoLigar(ServerStartedEvent ev) { rodarEm = ev.getServer().getTickCount() + 20 * 120; }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent ev) {
        if (ev.phase != TickEvent.Phase.END || rodarEm < 0 || ev.getServer().getTickCount() < rodarEm) return;
        rodarEm = -1;
        try { tudo(ev.getServer().createCommandSourceStack().withSuppressedOutput(), true); }
        catch (Exception e) { FrxWorld.LOG.warn("[TESTE] a rodada automática falhou", e); }
    }

    private static String versao() {
        return net.minecraftforge.fml.ModList.get().getModContainerById(FrxWorld.MOD_ID).map(c -> c.getModInfo().getVersion().toString()).orElse("?");
    }

    // ------------------------------------------------------------------ relatório

    static final class Relatorio {
        final CommandSourceStack src; int ok, falha;
        final List<String> linhas = new ArrayList<>();
        Relatorio(CommandSourceStack src) { this.src = src; }
        void linha(String t, ChatFormatting cor) {
            FrxWorld.LOG.info("[TESTE] {}", t);
            linhas.add(t);
            src.sendSuccess(() -> Component.literal(t).withStyle(cor), false);
        }
        void titulo(String t) { linha("▶ " + t, ChatFormatting.GOLD); }
        void info(String t) { linha("   " + t, ChatFormatting.GRAY); }
        boolean conferir(boolean passou, String t) {
            if (passou) ok++; else falha++;
            linha((passou ? "✅ " : "❌ ") + t, passou ? ChatFormatting.GREEN : ChatFormatting.RED);
            return passou;
        }
    }

    private static int fim(Relatorio r) {
        r.linha("Resultado: " + r.ok + " ok, " + r.falha + " com falha.", r.falha == 0 ? ChatFormatting.GREEN : ChatFormatting.RED);
        return r.falha == 0 ? 1 : 0;
    }

    private static int um(CommandSourceStack src, String nome, Consumer<Relatorio> teste) {
        Relatorio r = new Relatorio(src);
        r.titulo(nome);
        protegido(r, nome, teste);
        return fim(r);
    }

    private static void protegido(Relatorio r, String nome, Consumer<Relatorio> teste) {
        try { teste.accept(r); }
        catch (Throwable e) { r.conferir(false, nome + ": erro " + e); FrxWorld.LOG.warn("[TESTE] erro em {}", nome, e); }
        finally { Registro.TESTE = null; }
    }

    /** Guerra dos Reinos: contas e dados (mapa, balanço, ranks, reino, placar). Não mexe no mundo. */
    static void testeReino(Relatorio r) {
        for (Object[] x : br.com.frxcode.frxworld.guerra.Conferencia.rodar()) r.conferir((Boolean) x[0], (String) x[1]);
    }

    private static int tudo(CommandSourceStack src, boolean automatico) {
        Relatorio r = new Relatorio(src);
        r.linha("🧪 Testes automáticos" + (automatico ? " (depois de ligar)" : "") + " · versão " + versao(), ChatFormatting.GOLD);
        // as habilidades ficam fora da rodada automática: criam monstros e efeitos no mundo (rodar com /frx teste habilidades)
        String[] nomes = {"XP", "Economia", "Classes e escudos", "Mesa de Triagem", "Terrenos", "Raças", "Missões", "Brechas nas lojas", "X1", "Fenda", "Guerra dos Reinos"};
        List<Consumer<Relatorio>> testes = List.of(Testes::testeXp, Testes::testeEconomia, Testes::testeClasses, Testes::testeMesa, Testes::testeTerrenos,
                TestesJogo::racas, TestesJogo::missoes, TestesJogo::lojas, rr -> testeX1(rr, null, null), TestesJogo::fenda, Testes::testeReino);
        for (int i = 0; i < nomes.length; i++) { r.titulo(nomes[i]); protegido(r, nomes[i], testes.get(i)); }
        fim(r);
        gravar(src.getServer(), r, automatico);
        return r.falha == 0 ? 1 : 0;
    }

    private static void gravar(MinecraftServer s, Relatorio r, boolean automatico) {
        JsonObject o = new JsonObject();
        o.addProperty("quando", System.currentTimeMillis());
        o.addProperty("versao", versao());
        o.addProperty("automatico", automatico);
        o.addProperty("ok", r.ok);
        o.addProperty("falha", r.falha);
        JsonArray l = new JsonArray();
        for (String t : r.linhas) l.add(t);
        o.add("linhas", l);
        try { Files.writeString(s.getWorldPath(LevelResource.ROOT).resolve("frx_testes.json"), o.toString(), StandardCharsets.UTF_8); }
        catch (Exception e) { FrxWorld.LOG.warn("[TESTE] não gravei frx_testes.json: {}", e.toString()); }
    }

    // ------------------------------------------------------------------ bonecos

    static Boneco boneco(ServerLevel n, String nome, double x, double y, double z) {
        Boneco b = new Boneco(n, new GameProfile(UUID.nameUUIDFromBytes(("frxworld:teste:" + nome).getBytes()), nome));
        b.moveTo(x, y, z, 0, 0);
        b.getInventory().clearContent();
        b.setHealth(b.getMaxHealth());
        return b;
    }

    private static Boneco boneco(ServerLevel n, String nome, double[] pt) { return boneco(n, nome, pt[0], pt[1], pt[2]); }

    /** Boneco num canto do mundo normal sem nada perto (sem chunks carregados, sem terreno). */
    static Boneco bonecoIsolado(MinecraftServer s, String nome) { return boneco(s.overworld(), nome, 29_000_000.5, 100, 29_000_000.5); }

    /**
     * Cópia de um jogador de verdade, lida do arquivo salvo dele (inventário, nível, classe, raça, atributos guardados).
     * A cópia nunca é salva nem entra na lista de jogadores. Bônus que o mod aplica só ao entrar no jogo podem faltar.
     */
    private static Boneco copia(MinecraftServer s, ServerLevel n, GameProfile perfil, double[] pt) {
        Boneco b = new Boneco(n, new GameProfile(perfil.getId(), perfil.getName()));
        if (s.getPlayerList().load(b) == null) return null;
        b.semProtecaoDeChegada();
        if (pt != null) b.moveTo(pt[0], pt[1], pt[2], 0, 0);
        b.setHealth(b.getMaxHealth());
        return b;
    }

    private static Boneco copia(MinecraftServer s, ServerLevel n, String nick, double[] pt) {
        var perfil = s.getProfileCache().get(nick);
        return perfil.isEmpty() ? null : copia(s, n, perfil.get(), pt);
    }

    static String fmt(double v) { return String.valueOf(Math.round(v * 10) / 10.0); }

    // ------------------------------------------------------------------ X1

    private static void golpe(Boneco de, Boneco em, boolean comMao, Relatorio r, String rotulo) {
        em.invulnerableTime = 0;
        em.hurtTime = 0;
        em.semProtecaoDeChegada();
        de.atualizarEquipamento(); em.atualizarEquipamento();
        em.setHealth(em.getMaxHealth());
        float antes = em.getHealth();
        ETAPAS.clear();
        ouvindo = true;
        boolean aceitou;
        try {
            if (comMao) { de.carregar(); de.attack(em); aceitou = em.getHealth() < antes; }
            else aceitou = em.hurt(de.damageSources().playerAttack(de), 4f);
        } catch (Exception e) {
            ouvindo = false;
            r.conferir(false, rotulo + ": erro " + e);
            return;
        }
        ouvindo = false;
        float depois = em.getHealth();
        boolean tirou = depois < antes;
        r.conferir(tirou, rotulo + ": " + fmt(antes) + " → " + fmt(depois) + " de vida" + (tirou ? "" : " (golpe aceito: " + aceitou + ")"));
        if (!tirou) r.info("etapas: " + (ETAPAS.isEmpty() ? "nenhum evento chegou (barrado antes: invulnerável, PvP ou canHarmPlayer)" : String.join(" › ", ETAPAS)));
        else if (comMao) r.info("dano " + fmt(antes - depois) + " · arma " + de.getMainHandItem().getHoverName().getString() + " (ataque " + fmt(de.getAttributeValue(Attributes.ATTACK_DAMAGE)) + ") · armadura do alvo " + em.getArmorValue());
    }

    static void testeX1(Relatorio r, String nickA, String nickB) {
        MinecraftServer s = r.src.getServer();
        X1.Lugar lugar = X1.lugarDeTeste(s);
        r.info("arena: " + lugar.nome() + " · PvP do servidor: " + (s.isPvpAllowed() ? "ligado" : "DESLIGADO"));
        boolean copias = nickA != null;
        Boneco a = copias ? copia(s, lugar.nivel(), nickA, lugar.s1()) : boneco(lugar.nivel(), "Teste_A", lugar.s1());
        Boneco b = copias ? copia(s, lugar.nivel(), nickB, lugar.s2()) : boneco(lugar.nivel(), "Teste_B", lugar.s2());
        if (a == null || b == null) { r.conferir(false, "não achei o arquivo salvo de " + (a == null ? nickA : nickB)); return; }
        if (copias) r.info("cópias de " + nickA + " (A) e " + nickB + " (B), do arquivo salvo de cada um. Itens próprios = o inventário salvo.");
        ListTag invA = a.getInventory().save(new ListTag()), invB = b.getInventory().save(new ListTag());
        if (!copias) a.getInventory().add(new ItemStack(Items.IRON_SWORD));
        golpe(a, b, false, r, "sem duelo, golpe direto A→B (referência)");

        String[] kits = X1.nomesDosKits();
        try {
            for (int k = -1; k < kits.length; k++) {
                for (boolean hab : new boolean[]{false, true}) {
                    String nome = (k < 0 ? "itens próprios" : "kit " + kits[k]) + ", " + (hab ? "com" : "sem") + " habilidades, vida igual";
                    for (Boneco p : List.of(a, b)) { p.getInventory().clearContent(); p.removeAllEffects(); }
                    if (k < 0 && copias) { a.getInventory().load(invA); b.getInventory().load(invB); }
                    else if (k < 0) { a.getInventory().add(new ItemStack(Items.IRON_SWORD)); b.getInventory().add(new ItemStack(Items.IRON_SWORD)); }
                    try {
                        X1.iniciarTeste(a, b, hab, k, true);
                        a.atualizarEquipamento(); b.atualizarEquipamento();
                        r.linha("— " + nome + " · vida máx A " + fmt(a.getMaxHealth()) + ", B " + fmt(b.getMaxHealth()) + " · mão A: " + a.getMainHandItem().getHoverName().getString(), ChatFormatting.YELLOW);
                        if (k >= 0) {
                            double atA = a.getAttributeValue(Attributes.ATTACK_DAMAGE), atB = b.getAttributeValue(Attributes.ATTACK_DAMAGE);
                            double arA = a.getAttributeValue(Attributes.ARMOR), arB = b.getAttributeValue(Attributes.ARMOR);
                            r.conferir(Math.abs(atA - atB) < 0.05 && Math.abs(arA - arB) < 0.05, "kit igual para os dois: ataque " + fmt(atA) + " x " + fmt(atB) + ", armadura " + fmt(arA) + " x " + fmt(arB));
                        }
                        golpe(a, b, false, r, "golpe direto A→B");
                        // sem rank, o boneco comum não pode usar a espada de ferro com a mão (bloqueio de classe): só com kit ou com cópias
                        if (k >= 0 || copias) {
                            golpe(a, b, true, r, "golpe com a mão A→B");
                            golpe(b, a, true, r, "golpe com a mão B→A");
                        }
                    } finally {
                        X1.encerrarTeste(a, b);
                    }
                }
            }
        } finally {
            for (Boneco p : List.of(a, b)) { p.getInventory().clearContent(); p.discard(); }   // a cópia nunca é salva: o jogador de verdade não perde nada
        }
    }

    // ------------------------------------------------------------------ XP

    static void testeXp(Relatorio r) {
        MinecraftServer s = r.src.getServer();
        Boneco b = bonecoIsolado(s, "Teste_XP");
        DadosJogador d = Progressao.dados(b);
        int dificil = ConfigJogo.nivelDificil();
        double extra = ConfigJogo.xpExtraPorNivel();
        for (int n : new int[]{10, dificil, dificil + 1, dificil + 10}) {
            if (n >= ConfigJogo.nivelMaximo()) continue;
            double alto = n > dificil ? 1 + extra * (n - dificil) : 1;
            long esperado = Math.max(1, Math.round(ConfigJogo.xpBase() * Math.pow(n, ConfigJogo.xpExpoente()) * alto));
            long precisa = Progressao.xpParaProximo(n);
            r.conferir(precisa == esperado, "nível " + n + " pede " + String.format("%,d", precisa) + " de XP (curva: " + String.format("%,d", esperado) + ")");
            d.definir(n, 0);
            Progressao.ganharXp(b, precisa - 1);
            boolean faltaUm = d.nivel() == n && d.xp() == precisa - 1;
            Progressao.ganharXp(b, 1);
            r.conferir(faltaUm && d.nivel() == n + 1 && d.xp() == 0, "nível " + n + ": com 1 de XP a menos fica no " + n + ", com o último sobe para o " + (n + 1) + " (está no " + d.nivel() + ", XP " + d.xp() + ")");
        }
        long a = Progressao.xpParaProximo(dificil), b2 = Progressao.xpParaProximo(dificil + 1);
        r.conferir(b2 > a * 1.2, "depois do nível " + dificil + " fica bem mais difícil: " + String.format("%,d", a) + " → " + String.format("%,d", b2));
        b.discard();
    }

    // ------------------------------------------------------------------ economia

    static void testeEconomia(Relatorio r) {
        MinecraftServer s = r.src.getServer();
        Boneco b = bonecoIsolado(s, "Teste_Economia");
        List<String> reg = new ArrayList<>();
        Registro.TESTE = reg;

        Moedas.dar(b, 1234);
        r.conferir(Moedas.contar(b) == 1234, "receber 12 ouro 3 prata 4 cobre: bolsa com " + Moedas.texto(Moedas.contar(b)));
        r.conferir(reg.stream().anyMatch(x -> x.startsWith("ganho|") && x.endsWith("|1234")), "o registro de equilíbrio anotou o ganho");
        reg.clear();
        boolean pagou = Moedas.cobrar(b, 234);
        r.conferir(pagou && Moedas.contar(b) == 1000, "pagar 2 ouro 3 prata 4 cobre: sobra " + Moedas.texto(Moedas.contar(b)));
        r.conferir(reg.size() == 1 && reg.get(0).startsWith("gasto|") && reg.get(0).endsWith("|234"), "o registro anotou só o gasto (o troco não conta como ganho): " + reg);
        r.conferir(!Moedas.cobrar(b, 5000) && Moedas.contar(b) == 1000, "pagar mais do que tem é recusado e a bolsa fica igual");

        b.getInventory().clearContent();
        for (int i = 0; i < 36; i++) b.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
        long sobra = Moedas.darSemDerrubar(b, 555);
        r.conferir(sobra == 555 && Moedas.contar(b) == 0, "com a mochila cheia, nada cai no chão: não coube " + Moedas.texto(sobra));
        b.getInventory().clearContent();

        WanderingTrader npc = new WanderingTrader(EntityType.WANDERING_TRADER, b.serverLevel());
        npc.setCustomName(Component.literal("Teste"));
        reg.clear();
        MinecraftForge.EVENT_BUS.post(new TradeWithVillagerEvent(b, new MerchantOffer(Moedas.prata(3), new ItemStack(Items.BREAD, 8), 10, 0, 0f), npc));
        r.conferir(reg.contains("compra|Loja: Teste|minecraft:bread|30") && reg.contains("gasto|Loja: Teste||30"), "compra na loja (3 prata por pão) registrada com o item e o preço: " + reg);
        reg.clear();
        MinecraftForge.EVENT_BUS.post(new TradeWithVillagerEvent(b, new MerchantOffer(new ItemStack(Items.WHEAT, 20), Moedas.cobre(5), 10, 0, 0f), npc));
        r.conferir(reg.contains("venda|Loja: Teste|minecraft:wheat|5") && reg.contains("ganho|Loja: Teste||5"), "venda na loja (trigo por 5 cobre) registrada: " + reg);
        reg.clear();
        MinecraftForge.EVENT_BUS.post(new TradeWithVillagerEvent(b, new MerchantOffer(Moedas.ouro(1), Moedas.prata(10), 10, 0, 0f), npc));
        r.conferir(reg.isEmpty(), "câmbio (1 ouro por 10 prata) não conta como gasto nem ganho");
        npc.discard();
        b.discard();
    }

    // ------------------------------------------------------------------ classes e escudos

    private static Item item(String id) {
        Item i = BuiltInRegistries.ITEM.get(new ResourceLocation(id));
        return i == Items.AIR ? null : i;
    }

    static void testeClasses(Relatorio r) {
        MinecraftServer s = r.src.getServer();
        Boneco b = bonecoIsolado(s, "Teste_Classes");
        Boneco alvo = bonecoIsolado(s, "Teste_Alvo");
        r.info("rank do boneco: " + Guilda.rank(b) + " (índice " + Guilda.indice(b) + ")");

        Item arma = null;
        for (String id : new String[]{"minecraft:netherite_sword", "minecraft:diamond_sword", "minecraft:iron_sword"}) {
            Item i = item(id);
            if (i != null && ClassesEquip.classe(new ItemStack(i)) > Guilda.indice(b)) { arma = i; break; }
        }
        if (arma == null) r.conferir(false, "não achei arma com classe acima do rank F");
        else {
            ItemStack s1 = new ItemStack(arma);
            r.conferir(!ClassesEquip.permitido(b, s1), s1.getHoverName().getString() + " (classe " + ClassesEquip.classe(s1) + ") bloqueada no rank " + Guilda.rank(b));
            b.setItemInHand(InteractionHand.MAIN_HAND, s1);
            AttackEntityEvent ev = new AttackEntityEvent(b, alvo);
            MinecraftForge.EVENT_BUS.post(ev);
            r.conferir(ev.isCanceled(), "golpe com essa arma é cancelado");
            try {
                X1.iniciarTeste(b, alvo, false, 0, false);
                r.conferir(ClassesEquip.permitido(b, s1), "no X1 com kit a classe não vale (liberada)");
            } finally { X1.encerrarTeste(b, alvo); }
        }

        // escudo de mod acima do rank: não defende
        ItemStack escudo = ItemStack.EMPTY;
        for (Item i : BuiltInRegistries.ITEM) {
            if (!(i instanceof ShieldItem)) continue;
            ItemStack t = new ItemStack(i);
            if (ClassesEquip.classe(t) > Guilda.indice(b)) { escudo = t; break; }
        }
        if (escudo.isEmpty()) r.info("nenhum escudo com classe acima do rank (pulado)");
        else {
            b.setItemInHand(InteractionHand.OFF_HAND, escudo);
            b.startUsingItem(InteractionHand.OFF_HAND);
            ShieldBlockEvent ev = new ShieldBlockEvent(b, b.damageSources().playerAttack(alvo), 5f);
            MinecraftForge.EVENT_BUS.post(ev);
            r.conferir(ev.isCanceled(), escudo.getHoverName().getString() + " (classe " + ClassesEquip.classe(escudo) + ") não defende no rank " + Guilda.rank(b));
            b.stopUsingItem();
        }
        Item superior = null;
        for (Item i : BuiltInRegistries.ITEM) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(i);
            if (id.getNamespace().equals("superiorshields") && ClassesEquip.classe(new ItemStack(i)) > Guilda.indice(b)) { superior = i; break; }
        }
        if (superior == null) r.info("Superior Shields não encontrado (pulado)");
        else r.conferir(!ClassesEquip.permitido(b, new ItemStack(superior)), new ItemStack(superior).getHoverName().getString() + " (Superior Shields, classe " + ClassesEquip.classe(new ItemStack(superior)) + ") bloqueado no rank " + Guilda.rank(b));

        if (arma != null) {
            Guilda.definirRank(b, ConfigJogo.totalRanks() - 1);
            r.conferir(ClassesEquip.permitido(b, new ItemStack(arma)), "no rank " + Guilda.rank(b) + " a mesma arma é liberada");
        }
        b.discard(); alvo.discard();
    }

    // ------------------------------------------------------------------ Mesa de Triagem

    static void testeMesa(Relatorio r) {
        MinecraftServer s = r.src.getServer();
        String[][] cats = {{"minecraft:diamond_sword", "espadas"}, {"minecraft:iron_ore", "minerios"}, {"minecraft:bread", "comida"},
                {"minecraft:oak_log", "madeira"}, {"minecraft:diamond", "gemas"}, {"minecraft:iron_ingot", "lingotes"}, {"minecraft:bow", "arcos"},
                {"minecraft:trident", "lancas"}, {"minecraft:elytra", "peitorais"}, {"minecraft:shears", "ferramentas"}, {"minecraft:fishing_rod", "ferramentas"},
                {"minecraft:diamond_horse_armor", "montaria"}, {"minecraft:saddle", "montaria"}, {"minecraft:enchanted_book", "livros"}, {"minecraft:book", "livros"}};
        for (String[] c : cats) {
            String cat = TriagemTeste.categoria(new ItemStack(item(c[0])));
            r.conferir(cat.equals(c[1]), c[0] + " vai para \"" + cat + "\" (esperado " + c[1] + ")");
        }
        String[][] placas = {{"Armadura de cavalo", "montaria"}, {"Livros", "livros"}, {"Armaduras", "armaduras"}, {"Livros e Poções", "livros,pocoes"}, {"Diversos", "diversos"}};
        for (String[] pl : placas) {
            java.util.List<String> c = TriagemTeste.placa(pl[0]);
            java.util.List<String> esperado = java.util.Arrays.asList(pl[1].split(","));
            r.conferir(c.size() == esperado.size() && c.containsAll(esperado), "placa \"" + pl[0] + "\" = " + c + " (esperado " + esperado + ")");
        }
        Object[] mapa = TriagemTeste.mapa();
        @SuppressWarnings("unchecked") java.util.Map<String, Integer> porCat = (java.util.Map<String, Integer>) mapa[0];
        @SuppressWarnings("unchecked") java.util.List<String> semCat = (java.util.List<String>) mapa[1];
        r.conferir(!porCat.containsKey("erro"), "todos os itens do jogo têm categoria calculada sem erro");
        r.info("itens por categoria: " + porCat);
        r.info(semCat.size() + " itens de unidade (não empilháveis) sem categoria vão para Diversos" + (semCat.isEmpty() ? "" : ": " + String.join(", ", semCat.subList(0, Math.min(60, semCat.size()))) + (semCat.size() > 60 ? "…" : "")));
        r.conferir(TriagemTeste.armazemComum(), "baú comum conta como baú de guardar");
        r.conferir(!TriagemTeste.armazemComSaque(), "baú de estrutura nunca aberto fica de fora (o tesouro não é gerado)");
        Boolean lootr = TriagemTeste.armazemLootr();
        if (lootr == null) r.info("Lootr não encontrado (pulado)");
        else r.conferir(!lootr, "baú do Lootr (um por jogador) fica de fora");
        r.conferir(!TriagemTeste.armazemEnder(), "baú do Ender fica de fora");

        int[] lote = Terrenos.loteDeTeste();
        if (lote == null) r.info("nenhum terreno comprado (pulado: dentro do terreno)");
        else r.conferir(TriagemTeste.noTerreno(s.overworld(), new BlockPos(lote[0], 64, lote[1])), "dentro de um terreno a mesa funciona");
        r.conferir(!TriagemTeste.noTerreno(s.overworld(), new BlockPos(29_000_000, 64, 29_000_000)), "fora de terreno a mesa não funciona");
        ServerLevel nether = s.getLevel(Level.NETHER);
        if (nether != null && lote != null) r.conferir(!TriagemTeste.noTerreno(nether, new BlockPos(lote[0], 64, lote[1])), "no Nether a mesa não funciona");

        Boneco b = bonecoIsolado(s, "Teste_Mesa");
        b.getInventory().setItem(9, new ItemStack(Items.OAK_LOG, 2));
        int feitas = TriagemTeste.craftar(b, b.blockPosition(), "minecraft:oak_planks", 2);
        int tabuas = b.getInventory().countItem(Items.OAK_PLANKS), toras = b.getInventory().countItem(Items.OAK_LOG);
        r.conferir(feitas == 2 && tabuas == 8 && toras == 0, "craftar 2× tábuas com 2 toras na mochila: fez " + feitas + ", " + tabuas + " tábuas, sobraram " + toras + " toras");
        int semNada = TriagemTeste.craftar(b, b.blockPosition(), "minecraft:diamond_sword", 1);
        r.conferir(semNada == 0 && b.getInventory().countItem(Items.OAK_PLANKS) == 8, "sem ingredientes não crafta nada e não some item");
        b.discard();
    }

    // ------------------------------------------------------------------ terrenos

    static void testeTerrenos(Relatorio r) {
        MinecraftServer s = r.src.getServer();
        int[] lote = Terrenos.loteDeTeste();
        if (lote == null) { r.info("nenhum terreno particular comprado (pulado)"); return; }
        BlockPos pos = new BlockPos(lote[0], 64, lote[1]);
        Boneco estranho = boneco(s.overworld(), "Teste_Estranho", lote[0] + 0.5, 64, lote[1] + 0.5);
        r.conferir(!Terrenos.podeUsar(estranho, pos), "quem não é dono nem liberado não pode usar (baú, porta) no terreno");
        r.conferir(!Terrenos.podeQuebrar(estranho, pos), "quem não é dono nem liberado não pode quebrar no terreno");
        estranho.discard();
        UUID dono = Terrenos.donoNoPonto(pos);
        var perfil = dono == null ? java.util.Optional.<GameProfile>empty() : s.getProfileCache().get(dono);
        if (perfil.isPresent()) {
            Boneco d = copia(s, s.overworld(), perfil.get(), new double[]{lote[0] + 0.5, 64, lote[1] + 0.5});
            if (d != null) {
                r.conferir(Terrenos.podeUsar(d, pos) && Terrenos.podeQuebrar(d, pos), "o dono (" + perfil.get().getName() + ") pode usar e quebrar");
                d.discard();
            }
        }
    }

    // ------------------------------------------------------------------ raio-X

    private static final Attribute[] ATRIBUTOS = {Attributes.MAX_HEALTH, Attributes.ATTACK_DAMAGE, Attributes.ARMOR, Attributes.ARMOR_TOUGHNESS, Attributes.ATTACK_SPEED};
    private static final String[] NOMES_ATR = {"vida", "ataque", "armadura", "dureza", "vel. ataque"};

    private static String valores(Boneco b) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ATRIBUTOS.length; i++) sb.append(NOMES_ATR[i]).append(" ").append(fmt(b.getAttributeValue(ATRIBUTOS[i]))).append(i < ATRIBUTOS.length - 1 ? " · " : "");
        return sb.toString();
    }

    private static int raiox(CommandSourceStack src, String nick) {
        MinecraftServer s = src.getServer();
        Relatorio r = new Relatorio(src);
        r.linha("🔎 Raio-X dos personagens (do arquivo salvo; \"sem equipamento\" = o próprio personagem)", ChatFormatting.GOLD);
        List<GameProfile> perfis = new ArrayList<>();
        if (nick != null) s.getProfileCache().get(nick).ifPresent(perfis::add);
        else {
            Path pasta = s.getWorldPath(LevelResource.PLAYER_DATA_DIR);
            try (var l = Files.list(pasta)) {
                for (Path p : (Iterable<Path>) l::iterator) {
                    String n = p.getFileName().toString();
                    if (!n.endsWith(".dat")) continue;
                    try { s.getProfileCache().get(UUID.fromString(n.substring(0, n.length() - 4))).ifPresent(perfis::add); } catch (IllegalArgumentException ignorado) { }
                }
            } catch (Exception e) { r.conferir(false, "não li a pasta dos jogadores: " + e); }
        }
        if (perfis.isEmpty()) { r.linha("Nenhum jogador encontrado.", ChatFormatting.RED); return 0; }
        perfis.sort(java.util.Comparator.comparing(GameProfile::getName, String.CASE_INSENSITIVE_ORDER));
        for (GameProfile p : perfis) {
            Boneco b = copia(s, s.overworld(), p, null);
            if (b == null) continue;
            try {
                DadosJogador d = Progressao.dados(b);
                r.linha("— " + p.getName() + " (" + br.com.frxcode.frxworld.acesso.Personagens.nome(b) + ") · nível " + d.nivel() + " · rank " + Guilda.rank(b)
                        + " · " + (d.classe() == null || d.classe().isEmpty() ? "sem classe" : d.classe()) + " · " + br.com.frxcode.frxworld.racas.RacasJogador.racaVisivel(b), ChatFormatting.YELLOW);
                r.info("sem equipamento: " + valores(b));
                for (int i = 0; i < ATRIBUTOS.length; i++) {
                    AttributeInstance at = b.getAttribute(ATRIBUTOS[i]);
                    if (at == null || at.getModifiers().isEmpty()) continue;
                    List<String> m = new ArrayList<>();
                    for (AttributeModifier mod : at.getModifiers())
                        m.add(mod.getName() + " " + (mod.getOperation() == AttributeModifier.Operation.ADDITION ? (mod.getAmount() >= 0 ? "+" : "") + fmt(mod.getAmount()) : "×" + fmt(1 + mod.getAmount())));
                    r.info("   " + NOMES_ATR[i] + " (base " + fmt(at.getBaseValue()) + "): " + String.join(", ", m));
                }
                b.atualizarEquipamento();
                r.info("com equipamento: " + valores(b) + " · mão: " + b.getMainHandItem().getHoverName().getString());
            } catch (Exception e) {
                r.linha("   erro lendo " + p.getName() + ": " + e, ChatFormatting.RED);
            } finally {
                b.discard();
            }
        }
        return 1;
    }
}
