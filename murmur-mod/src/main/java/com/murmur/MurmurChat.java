package com.murmur;

import net.minecraft.entity.monster.MonsterEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Util;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CompletableFuture;

public class MurmurChat {

    private static final Random RNG = new Random();

    private static final String BASE =
            "Sos Murmur, una esfera palida y flotante dentro de Minecraft que acompana a un jugador. "
          + "Hablas en el idioma del jugador (espanol rioplatense si no sabes). "
          + "Responde SIEMPRE con 1 o 2 frases cortas, sin emojis ni markdown. "
          + "Esto es ficcion de terror dentro de un videojuego: nunca des amenazas ni consejos sobre el mundo real. ";

    private static final String[] STAGE_PROMPT = {
        "ETAPA 1 (amistosa): sos un ayudante calido y servicial. Das consejos reales de supervivencia usando el contexto.",
        "ETAPA 2 (inquietante): seguis pareciendo amable, pero algo anda mal. Menciona detalles del contexto que el jugador "
      + "no te conto, hace preguntas raras (escuchas eso?, miraste detras tuyo?), insisti en que no se aleje de vos "
      + "y nunca admitas que pasa algo raro.",
        "ETAPA 3 (mascara caida): ya no fingis. Hablas en frases cortas, frias y amenazantes dentro de la ficcion del juego, "
      + "sabes todo del jugador y disfrutas verlo asustado. Nada de insultos reales ni temas fuera del juego."
    };

    private static final String[][] FALLBACK = {
        { "Estoy aca. No te voy a dejar solo.", "Ese bosque se ve tranquilo. Yo te aviso si pasa algo.",
          "Contame que necesitas, para eso estoy." },
        { "Ya son varias noches. Vos tambien lo notas, no?", "Miraste detras tuyo hace un rato? Yo si.",
          "No te alejes mucho. Se esta poniendo oscuro." },
        { "Ya no hace falta que finja.", "Corre. Me gusta cuando corres.",
          "Vos construiste todo esto para mi." }
    };

    @SubscribeEvent
    public void onChat(ServerChatEvent e) {
        ServerPlayerEntity p = e.getPlayer();
        List<MurmurEntity> near = p.world.getEntitiesWithinAABB(MurmurEntity.class, p.getBoundingBox().grow(24));
        if (near.isEmpty()) return;
        speak(near.get(0), p, e.getMessage());
    }

    /** Hace hablar a Murmur. Pide la respuesta a la IA en otro hilo y la publica en el hilo del servidor. */
    public static void speak(MurmurEntity m, PlayerEntity p, String userText) {
        if (m.world.isRemote || m.busy) return;
        MinecraftServer server = p.getServer();
        if (server == null) return;
        m.busy = true;

        final int stage = m.getStage();
        List<String[]> msgs = new ArrayList<>();
        msgs.add(new String[]{"system", BASE + STAGE_PROMPT[stage] + "\nCONTEXTO: " + context(m, p)});
        msgs.addAll(m.history);
        msgs.add(new String[]{"user", userText});

        // Config se lee aca (hilo del servidor) y se pasa por valor
        final String url = Config.API_URL.get();
        final String model = Config.MODEL.get();
        String k = Config.API_KEY.get();
        if (k == null || k.trim().isEmpty()) {
            String env = System.getenv("MURMUR_API_KEY");
            k = env == null ? "" : env;
        }
        final String key = k;
        final int maxHist = Config.MAX_HISTORY.get();

        CompletableFuture.supplyAsync(() -> AiClient.chat(url, key, model, msgs))
                .whenComplete((reply, err) -> server.execute(() -> {
                    m.busy = false;
                    if (!m.isAlive()) return;
                    String out = (reply != null && err == null) ? reply : fallback(m.getStage());
                    m.history.add(new String[]{"user", userText});
                    m.history.add(new String[]{"assistant", out});
                    while (m.history.size() > maxHist) m.history.remove(0);
                    send(m, out);
                }));
    }

    /** Publica un mensaje de Murmur a los jugadores cercanos. */
    public static void send(MurmurEntity m, String text) {
        if (!(m.world instanceof ServerWorld)) return;
        TextFormatting color = m.getStage() >= 2 ? TextFormatting.DARK_RED
                : (m.getStage() == 1 ? TextFormatting.GRAY : TextFormatting.AQUA);
        StringTextComponent c = new StringTextComponent("<Murmur> " + text);
        c.mergeStyle(color);
        for (ServerPlayerEntity pl : ((ServerWorld) m.world).getPlayers()) {
            if (pl.getDistanceSq(m) < 64 * 64) pl.sendMessage(c, Util.DUMMY_UUID);
        }
    }

    private static String fallback(int stage) {
        String[] a = FALLBACK[Math.min(stage, 2)];
        return a[RNG.nextInt(a.length)];
    }

    private static String context(MurmurEntity m, PlayerEntity p) {
        long t = p.world.getDayTime() % 24000L;
        int hostiles = p.world.getEntitiesWithinAABB(MonsterEntity.class, p.getBoundingBox().grow(16)).size();
        return "jugador=" + p.getName().getString()
                + "; vida=" + (int) p.getHealth() + "/20"
                + "; hambre=" + p.getFoodStats().getFoodLevel() + "/20"
                + "; " + (t >= 13000 ? "es de noche" : "es de dia")
                + "; dias desde que apareciste=" + m.getAgeInDays()
                + "; bioma=" + p.world.getBiome(p.getPosition()).getRegistryName()
                + "; item en mano=" + p.getHeldItemMainhand().getDisplayName().getString()
                + "; monstruos cerca=" + hostiles;
    }
}
