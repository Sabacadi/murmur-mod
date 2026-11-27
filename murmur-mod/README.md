# Murmur (Minecraft Java 1.16.5, Forge 36.2.x)

Una esfera palida con un ojo que dice ser tu ayudante.

## Etapas (segun dias de juego desde que aparece)
1. Amistosa (dias 0-1): flota junto a tu hombro, responde a tu chat con consejos. Invulnerable.
2. Inquietante (dia 2+): se queda detras tuyo, susurros, habla sola, conoce datos que no le diste.
3. Mascara caida (dia 4+): crece, se vuelve roja, te persigue, te ciega y te ataca. Ahora se la puede matar.
Los dias se cambian en config/murmur-common.toml.

## Uso
- Huevo generador (pestana "Varios") o /summon murmur:murmur
- Hablale por el chat normal estando a menos de 24 bloques.
- IA: pone tu API key en config/murmur-common.toml (o variable de entorno MURMUR_API_KEY).
  Sirve cualquier API compatible con OpenAI (Groq, OpenAI, OpenRouter, LM Studio, Ollama).
  Sin key usa frases predefinidas.

## Compilar
Requiere JDK 8. Copia src/ y build.gradle dentro del MDK de Forge 1.16.5
(files.minecraftforge.net -> 1.16.5 -> Mdk) para tener el gradle wrapper, y corre:
    ./gradlew build        (el .jar queda en build/libs)
    ./gradlew runClient    (para probar)
