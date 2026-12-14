# Sol Supremo (addon para QuirksUnchained) - v0.1.0

Quirk solar inspirada em Escanor. Esta versao contem a **primeira habilidade: a passiva Zenite Solar**.

## O que ja funciona
- **Nivel Solar (NS) 0-100%** pelo horario do mundo (pico ao meio-dia), com clima, caverna, Nether e End.
  Sobe +1/s, cai -5/s.
- **5 tiers**: Brasa, Alvorada, Flamejante, Radiante, Zenite (bonus de dano, recarga, aura de calor, resistencias).
- **Aura de calor** que queima inimigos (aliados, pets e armor stands sao ignorados). Tecla **Z** suprime/libera.
- **Fadiga do Crepusculo** ao cair de Radiante para <20% (configuravel).
- **HUD** com barra do NS e marcador da Janela do Meio-Dia (95%).
- **Particulas proprias** douradas (`solar_flame`, `solar_ember`) e anel/coroa conforme o tier.
- **Item** `solsupremo:solar_essence` (clique direito concede a Quirk).
- **Machado Divino: Rhitta** (`solsupremo:rhitta`, aba Combate): item de dano 10, velocidade 1.0, inquebravel. Vinculado ao portador (primeiro que o empunha; so ele consegue usar, mas qualquer um pode dropar/pegar). Com ele na mao principal: todo alvo atingido pega fogo (5 s +1 s por tier solar) e TODOS os seus ataques ficam +25% mais fortes (configuravel em `rhitta`).
- **Comandos** (OP): `/solsupremo grant|revoke [jogador]`, `/solsupremo set <0-100>`, `/solsupremo reset`, `/solsupremo info`.
- **API** para as proximas habilidades: `SolarApi.damageMultiplier(player)`, `cooldownMultiplier(player)`, `tier(player)`, `isNoonCrown(player)`.

Veja **INSTALAR.md** para gerar o .jar (via GitHub ou no PC) e instalar.

## Compilar
Requer JDK 17 e acesso a rede (Forge/Mojang).
```
gradle wrapper --gradle-version 8.1.1
./gradlew build          # jar em build/libs/
./gradlew runClient      # testar
```
Teste rapido: `/solsupremo grant`, depois `/solsupremo set 95` e veja a aura Zenite.

## Notas
- Sons usam eventos do Minecraft como provisorios (trocaveis por .ogg proprios via sounds.json).
- Independente do mod base. Para integrar ao menu de Quirks, coloque o jar do mod base em `libs/` (ver build.gradle).
- Texturas geradas por `tools/gen_assets.py`.
- **Nao foi compilado ainda** (ambiente sem acesso ao Forge): so a sintaxe foi verificada.
