package com.murmur;

import net.minecraftforge.common.ForgeConfigSpec;

public class Config {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.ConfigValue<String> API_URL;
    public static final ForgeConfigSpec.ConfigValue<String> API_KEY;
    public static final ForgeConfigSpec.ConfigValue<String> MODEL;
    public static final ForgeConfigSpec.IntValue STAGE1_DAYS;
    public static final ForgeConfigSpec.IntValue STAGE2_DAYS;
    public static final ForgeConfigSpec.IntValue MAX_HISTORY;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.comment("IA (cualquier API compatible con OpenAI: Groq, OpenAI, OpenRouter, LM Studio, Ollama...)").push("ai");
        API_URL = b.comment("Endpoint de chat completions")
                .define("apiUrl", "https://api.groq.com/openai/v1/chat/completions");
        API_KEY = b.comment("Tu API key. Tambien se lee de la variable de entorno MURMUR_API_KEY. Si esta vacia, Murmur usa frases predefinidas.")
                .define("apiKey", "");
        MODEL = b.comment("Modelo a usar")
                .define("model", "llama-3.1-8b-instant");
        MAX_HISTORY = b.comment("Mensajes de memoria de conversacion")
                .defineInRange("maxHistory", 8, 0, 40);
        b.pop();

        b.comment("Terror: dias de juego desde que aparece Murmur hasta cada etapa").push("horror");
        STAGE1_DAYS = b.comment("Dias hasta que empieza a ser inquietante")
                .defineInRange("stage1Days", 2, 0, 1000);
        STAGE2_DAYS = b.comment("Dias hasta que se quita la mascara y se vuelve hostil")
                .defineInRange("stage2Days", 4, 0, 1000);
        b.pop();

        SPEC = b.build();
    }
}
