package br.com.frxcode.frxworld.testes;

import br.com.frxcode.frxworld.habilidades.HabilidadeDef;
import br.com.frxcode.frxworld.habilidades.Habilidades;
import br.com.frxcode.frxworld.missoes.MissaoDef;
import br.com.frxcode.frxworld.missoes.Missoes;
import br.com.frxcode.frxworld.moedas.ItemMoeda;
import br.com.frxcode.frxworld.moedas.Moedas;
import br.com.frxcode.frxworld.progressao.ConfigJogo;
import br.com.frxcode.frxworld.progressao.DadosJogador;
import br.com.frxcode.frxworld.progressao.Guilda;
import br.com.frxcode.frxworld.progressao.Progressao;
import br.com.frxcode.frxworld.racas.DefRacas;
import br.com.frxcode.frxworld.racas.RacasJogador;
import br.com.frxcode.frxworld.reinos.Catalogo;
import br.com.frxcode.frxworld.reinos.Lojas;
import br.com.frxcode.frxworld.rede.AcaoMissao;
import br.com.frxcode.frxworld.testes.Testes.Boneco;
import br.com.frxcode.frxworld.testes.Testes.Relatorio;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/** Testes de jogo: habilidades das classes, brechas nas lojas, raças e missões. Ver Testes.java. */
final class TestesJogo {
    private TestesJogo() {}

    private static String fmt(double v) { return Testes.fmt(v); }

    // ------------------------------------------------------------------ habilidades

    /** Lugar de teste para habilidades: mundo normal, já gerado, longe de tudo (X 9500, Z 9500). */
    private static final int HX = 9500, HZ = 9500;

    static void habilidades(Relatorio r) {
        MinecraftServer s = r.src.getServer();
        ServerLevel n = s.overworld();
        for (ServerPlayer p : s.getPlayerList().getPlayers())
            if (p.level() == n && p.distanceToSqr(HX, p.getY(), HZ) < 128 * 128) { r.info("tem jogador perto do lugar de teste (X " + HX + ", Z " + HZ + "): pulado"); return; }
        n.getChunk(HX >> 4, HZ >> 4);   // carrega o lugar
        int y = n.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, HX, HZ) + 1;
        Map<String, HabilidadeDef> cat = Habilidades.catalogo();
        if (cat.isEmpty()) { r.conferir(false, "o catálogo de habilidades está vazio (o painel respondeu?)"); return; }
        r.info(cat.size() + " habilidades · lugar X " + HX + ", Y " + y + ", Z " + HZ);

        Zombie alvo = EntityType.ZOMBIE.create(n);
        if (alvo == null) { r.conferir(false, "não consegui criar o alvo"); return; }
        alvo.moveTo(HX + 0.5, y, HZ + 4.5, 180, 0);
        alvo.setNoAi(true);
        alvo.setSilent(true);
        alvo.setPersistenceRequired();
        alvo.getPersistentData().putBoolean("frx_teste", true);
        var vida = alvo.getAttribute(Attributes.MAX_HEALTH);
        if (vida != null) vida.setBaseValue(2000);
        alvo.setHealth(2000);
        n.addFreshEntity(alvo);

        Boneco b = Testes.boneco(n, "Teste_Habilidades", HX + 0.5, y, HZ + 0.5);
        DadosJogador d = Progressao.dados(b);
        int ok = 0, recusou = 0, erro = 0, feriu = 0;
        Map<String, List<String>> recusadas = new TreeMap<>();
        try {
            for (HabilidadeDef h : cat.values()) {
                d.definirClasse(h.classe());
                d.definir(Math.max(60, h.nivelReq()), 0);
                d.definirRecurso(10_000);
                b.removeAllEffects();
                b.moveTo(HX + 0.5, y, HZ + 0.5, 0, 0);   // olhando para +Z, para o alvo
                b.setYHeadRot(0);
                b.setHealth(b.getMaxHealth());
                alvo.moveTo(HX + 0.5, y, HZ + 4.5, 180, 0);
                alvo.setHealth(2000);
                alvo.removeAllEffects();
                alvo.clearFire();
                alvo.invulnerableTime = 0;
                float antes = alvo.getHealth();
                try {
                    boolean foi = Habilidades.testarHabilidade(b, h);
                    if (foi) ok++;
                    else { recusou++; recusadas.computeIfAbsent(h.classe(), k -> new ArrayList<>()).add(h.nome()); }
                    if (alvo.getHealth() < antes) feriu++;
                } catch (Throwable e) {
                    erro++;
                    r.conferir(false, h.classe() + " · " + h.nome() + " (" + h.codigo() + "): erro " + e);
                    br.com.frxcode.frxworld.FrxWorld.LOG.warn("[TESTE] habilidade {} deu erro", h.codigo(), e);
                }
                limparInvocacoes(n, b);
            }
        } finally {
            limparInvocacoes(n, b);
            Habilidades.esquecerTeste(b);
            alvo.discard();
            b.discard();
        }
        r.conferir(erro == 0, "nenhuma habilidade deu erro (" + ok + " funcionaram, " + recusou + " não se aplicaram aqui, " + erro + " com erro; " + feriu + " feriram o alvo)");
        for (Map.Entry<String, List<String>> e : recusadas.entrySet())
            r.info("não se aplicaram (precisam de arma, forma ou alvo certo): " + Habilidades.nomeClasse(e.getKey()) + ": " + String.join(", ", e.getValue()));
    }

    /** Some com o que o boneco invocou ou soltou perto do lugar de teste. */
    private static void limparInvocacoes(ServerLevel n, Boneco b) {
        UUID id = b.getUUID();
        for (Entity e : n.getEntities((Entity) null, new AABB(HX - 48, n.getMinBuildHeight(), HZ - 48, HX + 48, n.getMaxBuildHeight(), HZ + 48), x -> true)) {
            if (e instanceof net.minecraft.world.entity.player.Player) continue;
            CompoundTag t = e.getPersistentData();
            boolean dele = (t.hasUUID("frx_dono") && id.equals(t.getUUID("frx_dono"))) || id.toString().equals(t.getString("frx_dono"))
                    || (e instanceof OwnableEntity o && id.equals(o.getOwnerUUID()))
                    || (e instanceof net.minecraft.world.entity.projectile.Projectile pr && pr.getOwner() == b)
                    || t.getBoolean(Habilidades.TAG_INVOCADO) && (t.hasUUID("frx_dono") ? id.equals(t.getUUID("frx_dono")) : true) && e.distanceToSqr(HX, e.getY(), HZ) < 24 * 24;
            if (dele) e.discard();
        }
    }

    // ------------------------------------------------------------------ lojas

    private static long valor(ItemStack s) { return !s.isEmpty() && s.getItem() instanceof ItemMoeda m ? (long) m.valor() * s.getCount() : 0; }
    private static String id(Item i) { return BuiltInRegistries.ITEM.getKey(i).toString(); }

    private record Preco(double porUnidade, String onde) {}

    /** Menor preço por unidade que o jogador paga (lojas que vendem) e maior que recebe (comprador). */
    static void lojas(Relatorio r) {
        MinecraftServer s = r.src.getServer();
        for (double desc : new double[]{0, 0.5}) {
            Map<Item, Preco> compra = new HashMap<>(), venda = new HashMap<>();
            List<Object[]> lojas = new ArrayList<>();
            lojas.add(new Object[]{"mercador", Lojas.mercador(desc, 5, "", 999)});
            lojas.add(new Object[]{"pedreiro", Lojas.blocos(desc)});
            lojas.add(new Object[]{"ferreiro básico", Lojas.basicos(false, desc)});
            lojas.add(new Object[]{"armeiro básico", Lojas.basicos(true, desc)});
            for (int nivel : new int[]{1, 10, 20, 30, 40, 50}) {
                lojas.add(new Object[]{"ferreiro nv " + nivel, Lojas.forja(false, nivel, desc)});
                lojas.add(new Object[]{"armeiro nv " + nivel, Lojas.forja(true, nivel, desc)});
            }
            for (Object[] l : lojas) {
                @SuppressWarnings("unchecked") List<MerchantOffer> of = (List<MerchantOffer>) l[1];
                for (MerchantOffer o : of) {
                    long pago = valor(o.getBaseCostA()) + valor(o.getCostB());
                    ItemStack res = o.getResult();
                    if (pago <= 0 || res.isEmpty() || valor(res) > 0) continue;
                    double u = (double) pago / res.getCount();
                    Preco p = compra.get(res.getItem());
                    if (p == null || u < p.porUnidade()) compra.put(res.getItem(), new Preco(u, (String) l[0]));
                }
            }
            // estoque do dia (catálogo inteiro: o pior caso)
            for (Object[] c : new Object[][]{{"cozinheiro", Catalogo.comidas(s)}, {"mercador (estoque)", Catalogo.utilidades(s)}, {"ferreiro (estoque)", Catalogo.armas(s)}, {"armeiro (estoque)", Catalogo.armaduras(s)}}) {
                @SuppressWarnings("unchecked") List<Catalogo.Entrada> l = (List<Catalogo.Entrada>) c[1];
                for (Catalogo.Entrada e : l) {
                    double u = Math.max(1, Math.round(e.preco() * (1 - desc))) / (double) Math.max(1, e.qtd());
                    Preco p = compra.get(e.item());
                    if (p == null || u < p.porUnidade()) compra.put(e.item(), new Preco(u, (String) c[0]));
                }
            }
            for (MerchantOffer o : Lojas.comprador(desc)) {
                ItemStack dado = o.getBaseCostA();
                long recebe = valor(o.getResult());
                if (recebe <= 0 || dado.isEmpty()) continue;
                double u = (double) recebe / dado.getCount();
                Preco p = venda.get(dado.getItem());
                if (p == null || u > p.porUnidade()) venda.put(dado.getItem(), new Preco(u, "comprador"));
            }
            String rot = desc == 0 ? "sem desconto" : "com o desconto máximo (" + Math.round(desc * 100) + "% na compra, +" + Math.round(desc * 100) + "% na venda)";
            r.info(rot + ": " + compra.size() + " itens à venda, " + venda.size() + " que o comprador aceita");

            // 1) comprar e vender o mesmo item
            int brechas = 0;
            for (Map.Entry<Item, Preco> v : venda.entrySet()) {
                Preco c = compra.get(v.getKey());
                if (c != null && c.porUnidade() < v.getValue().porUnidade()) {
                    brechas++;
                    r.conferir(false, rot + ": " + id(v.getKey()) + " custa " + fmt(c.porUnidade()) + " cobre no " + c.onde() + " e o comprador paga " + fmt(v.getValue().porUnidade()));
                }
            }
            // 2) comprar os ingredientes, craftar (ou fundir) e vender o resultado
            List<Recipe<?>> receitas = new ArrayList<>(s.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING));
            receitas.addAll(s.getRecipeManager().getAllRecipesFor(RecipeType.SMELTING));
            for (Recipe<?> rec : receitas) {
                ItemStack res = rec.getResultItem(s.registryAccess());
                if (res.isEmpty()) continue;
                Preco v = venda.get(res.getItem());
                if (v == null) continue;
                double custo = 0;
                boolean da = true;
                for (Ingredient ing : rec.getIngredients()) {
                    if (ing.isEmpty()) continue;
                    double menor = Double.MAX_VALUE;
                    for (ItemStack op : ing.getItems()) { Preco c = compra.get(op.getItem()); if (c != null) menor = Math.min(menor, c.porUnidade()); }
                    if (menor == Double.MAX_VALUE) { da = false; break; }
                    custo += menor;
                }
                if (!da || custo <= 0) continue;
                double recebe = v.porUnidade() * res.getCount();
                if (custo < recebe) {
                    brechas++;
                    r.conferir(false, rot + ": craftar " + id(res.getItem()) + " (" + rec.getId() + ") com ingredientes da loja custa " + fmt(custo) + " cobre e vende por " + fmt(recebe));
                }
            }
            if (brechas == 0) r.conferir(true, rot + ": nenhuma brecha (comprar e vender, nem craftar ou fundir com ingredientes da loja)");
        }
    }

    // ------------------------------------------------------------------ raças

    private static final double VIDA_BASE = 20, ATAQUE_BASE = 1, VELOCIDADE_BASE = 0.1;

    static void racas(Relatorio r) {
        MinecraftServer s = r.src.getServer();
        Boneco b = Testes.bonecoIsolado(s, "Teste_Racas");
        DadosJogador d = Progressao.dados(b);
        try {
            if (DefRacas.TODAS.isEmpty()) { r.conferir(false, "nenhuma raça cadastrada"); return; }
            int ok = 0;
            for (String id : DefRacas.TODAS.keySet()) {
                for (String sec : new String[]{"", id}) {
                    if (!sec.isEmpty() && DefRacas.compat(id, sec) == DefRacas.Compat.PROIBIDA) continue;
                    Map<String, Double> t = RacasJogador.testarRaca(b, id, sec);
                    String nome = DefRacas.nome(id) + (sec.isEmpty() ? "" : " (puro-sangue)");
                    double vidaE = VIDA_BASE + t.getOrDefault("vida", 0.0), atqE = ATAQUE_BASE * (1 + t.getOrDefault("dano", 0.0) / 100),
                            arE = t.getOrDefault("armadura", 0.0), velE = VELOCIDADE_BASE * (1 + t.getOrDefault("velocidade", 0.0) / 100);
                    double vida = b.getAttributeValue(Attributes.MAX_HEALTH), atq = b.getAttributeValue(Attributes.ATTACK_DAMAGE),
                            ar = b.getAttributeValue(Attributes.ARMOR), vel = b.getAttributeValue(Attributes.MOVEMENT_SPEED);
                    boolean bate = Math.abs(vida - Math.max(1, vidaE)) < 0.05 && Math.abs(atq - Math.max(0, atqE)) < 0.05 && (Math.abs(ar - Math.max(0, arE)) < 0.05 || arE > 30) && Math.abs(vel - velE) < 0.002;
                    boolean sano = vidaE >= 6 && atqE > 0 && velE > 0.05;
                    // XP: o bônus da raça entra no ganho
                    double xpBonus = t.getOrDefault("xp", 0.0);
                    d.definir(10, 0);
                    Progressao.ganharXp(b, 1000);
                    long xpE = xpBonus != 0 ? Math.max(1, Math.round(1000 * (1 + xpBonus / 100))) : 1000;
                    boolean xpOk = d.nivel() > 10 || d.xp() == xpE;
                    String resumo = "vida " + fmt(vida) + ", ataque " + fmt(atq) + ", armadura " + fmt(ar) + ", velocidade " + fmt(vel * 1000) + "‰" + (xpBonus != 0 ? ", XP " + (xpBonus > 0 ? "+" : "") + fmt(xpBonus) + "%" : "");
                    if (bate && sano && xpOk) { ok++; continue; }
                    r.conferir(false, nome + ": " + resumo + (bate ? "" : " · NÃO BATE com o configurado (vida " + fmt(vidaE) + ", ataque " + fmt(atqE) + ", armadura " + fmt(arE) + ", velocidade " + fmt(velE * 1000) + "‰)")
                            + (sano ? "" : " · valor estranho (vida, ataque ou velocidade baixos demais)") + (xpOk ? "" : " · XP ganho " + d.xp() + ", esperado " + xpE));
                }
            }
            r.conferir(true, ok + " combinações (cada raça sozinha e puro-sangue) aplicam vida, ataque, armadura, velocidade e XP como o configurado");
        } finally {
            RacasJogador.esquecerTeste(b);
            b.discard();
        }
    }

    // ------------------------------------------------------------------ missões

    static void missoes(Relatorio r) {
        MinecraftServer s = r.src.getServer();
        Map<String, MissaoDef> cat = Missoes.catalogoTeste();
        if (cat.isEmpty()) { r.conferir(false, "o catálogo de missões está vazio (o painel respondeu?)"); return; }

        // 1) catálogo: tudo o que as missões pedem e dão existe no jogo
        int ruins = 0;
        for (MissaoDef m : cat.values()) {
            List<String> prob = new ArrayList<>();
            if (m.quantidade() < 1) prob.add("quantidade " + m.quantidade());
            ResourceLocation alvo = ResourceLocation.tryParse(m.alvo() == null ? "" : m.alvo());
            if (alvo == null) prob.add("alvo vazio");
            else if (m.caca() ? !BuiltInRegistries.ENTITY_TYPE.containsKey(alvo) : !BuiltInRegistries.ITEM.containsKey(alvo)) prob.add((m.caca() ? "criatura" : "item") + " " + m.alvo() + " não existe");
            for (MissaoDef.ItemRecompensa i : m.itens()) {
                if (i.item().startsWith("codex:")) continue;
                ResourceLocation ri = ResourceLocation.tryParse(i.item());
                if (ri == null || !BuiltInRegistries.ITEM.containsKey(ri)) prob.add("recompensa " + i.item() + " não existe");
            }
            if (m.preRequisitoId() != null && !m.preRequisitoId().isEmpty() && !cat.containsKey(m.preRequisitoId())) prob.add("pré-requisito " + m.preRequisitoId() + " não existe");
            if (!prob.isEmpty()) { ruins++; r.conferir(false, "missão \"" + m.titulo() + "\" (" + m.id() + "): " + String.join("; ", prob)); }
        }
        if (ruins == 0) r.conferir(true, "as " + cat.size() + " missões pedem e dão coisas que existem no jogo");

        // 2) aceitar, cumprir, entregar e não receber duas vezes (uma de caça e uma de coleta)
        Boneco b = Testes.bonecoIsolado(s, "Teste_Missoes");
        DadosJogador d = Progressao.dados(b);
        try {
            boolean caca = false, coleta = false;
            for (int rank = 0; rank < ConfigJogo.totalRanks() && !(caca && coleta); rank++) {
                Guilda.definirRank(b, rank);
                d.definir(Math.max(1, ConfigJogo.nivelMaximo() - 1), 0);
                for (MissaoDef m : Missoes.disponiveisTeste(b)) {
                    if (m.caca() ? caca : coleta) continue;
                    if (!m.itens().isEmpty() && m.itens().stream().anyMatch(i -> i.item().startsWith("codex:"))) continue;   // arma única: não gasta
                    boolean feita = umaMissao(r, s, b, d, m);
                    if (m.caca()) caca = feita; else coleta = feita;
                    if (caca && coleta) break;
                }
            }
            if (!caca) r.info("nenhuma missão de caça disponível hoje (pulado)");
            if (!coleta) r.info("nenhuma missão de coleta disponível hoje (pulado)");
        } finally {
            b.discard();
        }
    }

    private static boolean umaMissao(Relatorio r, MinecraftServer s, Boneco b, DadosJogador d, MissaoDef m) {
        String tipo = m.caca() ? "caça" : "coleta";
        b.getInventory().clearContent();
        Missoes.executar(b, m.id(), AcaoMissao.ACEITAR);
        var reg = d.missoes().get(m.id());
        if (!r.conferir(reg != null && !reg.concluida, tipo + " \"" + m.titulo() + "\": aceita")) return true;
        if (m.caca()) {
            EntityType<?> et = BuiltInRegistries.ENTITY_TYPE.get(new ResourceLocation(m.alvo()));
            Entity e = et.create(b.serverLevel());
            if (!(e instanceof LivingEntity vivo)) { r.info("não consegui criar " + m.alvo() + " para a caça"); Missoes.executar(b, m.id(), AcaoMissao.ABANDONAR); return false; }
            for (int i = 0; i < m.quantidade(); i++) Missoes.aoMatar(b, vivo);
            e.discard();
            r.conferir(reg.progresso >= m.quantidade(), tipo + ": matar " + m.quantidade() + "× " + m.alvo() + " conta (" + reg.progresso + "/" + m.quantidade() + ")");
        } else {
            Item it = BuiltInRegistries.ITEM.get(new ResourceLocation(m.alvo()));
            int falta = m.quantidade();
            while (falta > 0) { int lote = Math.min(falta, it.getMaxStackSize()); b.getInventory().add(new ItemStack(it, lote)); falta -= lote; }
        }
        long moedasAntes = Moedas.contar(b);
        int nivelAntes = d.nivel(); long xpAntes = d.xp();
        Missoes.executar(b, m.id(), AcaoMissao.ENTREGAR);
        long ganhou = Moedas.contar(b) - moedasAntes;
        double guilda = Guilda.bonusMissao(b);
        long esperado = Math.round(m.recompensaMoedas() * (1 + guilda));
        boolean xpSubiu = d.nivel() > nivelAntes || d.xp() > xpAntes || m.recompensaXp() == 0 || d.nivel() >= ConfigJogo.nivelMaximo();
        r.conferir(reg.concluida && ganhou == esperado && xpSubiu, tipo + ": entregue, pagou " + Moedas.texto(ganhou) + " (esperado " + Moedas.texto(esperado) + ") e deu XP");
        if (!m.caca()) {
            Item it = BuiltInRegistries.ITEM.get(new ResourceLocation(m.alvo()));
            r.conferir(b.getInventory().countItem(it) == 0, tipo + ": os " + m.quantidade() + " itens pedidos saíram da mochila");
        }
        long depois = Moedas.contar(b);
        Missoes.executar(b, m.id(), AcaoMissao.ENTREGAR);
        r.conferir(Moedas.contar(b) == depois, tipo + ": entregar de novo não paga duas vezes");
        return true;
    }

    /**
     * Fenda: gera 7 masmorras (uma por rank, umas azuis e outras vermelhas) com sementes novas e confere cada uma:
     * todas as câmaras e baús de chave alcançáveis passando pelos selos, selos que realmente fecham o caminho e
     * passagens escondidas fechadas pela parede rachada. Só calcula, não coloca nada no mundo.
     */
    static void fenda(Relatorio r) {
        java.util.Map<String, Integer> desafios = new java.util.TreeMap<>();
        long total = 0;
        for (int rank = 0; rank < 7; rank++) {
            boolean vermelha = rank % 3 == 2;
            long semente = java.util.concurrent.ThreadLocalRandom.current().nextLong();
            long t0 = System.currentTimeMillis();
            br.com.frxcode.frxworld.aventura.FendaGerador.Plano pl = br.com.frxcode.frxworld.aventura.FendaGerador.gerar(semente, rank, vermelha, new net.minecraft.core.BlockPos(30000, 100, 0));
            String erro = br.com.frxcode.frxworld.aventura.FendaGerador.conferir(pl);
            long ms = System.currentTimeMillis() - t0;
            total += ms;
            for (var c : pl.camaras) desafios.merge(c.desafio.name(), 1, Integer::sum);
            r.conferir(erro.isEmpty(), "Fenda Rank " + br.com.frxcode.frxworld.progressao.ConfigJogo.nomeRank(rank) + (vermelha ? " vermelha" : " azul") + " · " + pl.tema.nome()
                    + " · " + pl.camaras.size() + " câmaras · " + pl.blocos.size() + " blocos · " + pl.baus.size() + " baús · " + ms + " ms" + (erro.isEmpty() ? "" : " → " + erro + " (semente " + semente + ")"));
        }
        r.info("Desafios sorteados: " + desafios + " · tempo total " + total + " ms");
    }
}
