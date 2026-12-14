# Sol Supremo (addon para QuirksUnchained) - v0.1.0

Quirk solar inspirada em Escanor. Esta versao contem a **primeira habilidade: a passiva Zenite Solar**.

## O que ja funciona
- **Nivel Solar (NS) 0-100%** pelo horario do mundo (pico ao meio-dia; limite natural 80%, o resto so por habilidades), com clima, caverna, Nether e End.
  Sobe +1/s, cai -5/s.
- **5 tiers**: Brasa, Alvorada, Flamejante, Radiante, Zenite (bonus de dano, recarga, aura de calor, resistencias).
- **Aura de calor** que queima inimigos (aliados, pets e armor stands sao ignorados). Tecla **N** suprime/libera.
- **Fadiga do Crepusculo** ao cair de Radiante para <20% (configuravel).
- **HUD** com barra do NS e marcador da Janela do Meio-Dia (95%).
- **Particulas proprias** douradas (`solar_flame`, `solar_ember`), usadas no Orbe Solar e ao subir de tier (sem efeito continuo de aura).
- **R - Orgulho**: acumula ao lutar; com 25+, libera cura, escudo e defesa. Nao muda o nivel do sol.
- **Z - Avanco Solar**: investida que queima quem estiver no caminho.
- **H - Bateria Solar**: guarda ate 10 min de sol (recarrega sozinha com sol 30%+, cheia em 5 min). Ligada, mantem o sol em 30% mesmo de noite.
- **G - Ultimate O Unico**: exige sol 45%+. 1 min a 100%, depois 30 s de Fadiga. Recarga 15 min.
- **V - Sol Cruel**: segure para carregar, solte para lancar. Explode em area, sem quebrar blocos.
- **X - Espada Divina**: corte de calor em arco a frente.
- **C - Prominencia**: onda de calor ao redor que empurra inimigos.
- **Item** `solsupremo:solar_essence` (clique direito concede a Quirk).
- **Comandos** (OP): `/solsupremo grant|revoke [jogador]`, `/solsupremo set <0-100>`, `/solsupremo reset`, `/solsupremo info`.
- **API** para as proximas habilidades: `SolarApi.damageMultiplier(player)`, `cooldownMultiplier(player)`, `tier(player)`, `isNoonCrown(player)`.

Veja **INSTALAR.md** para gerar o .jar (via GitHub ou no PC) e instalar.

## Compilar
Requer JDK 17 e acesso a rede (Forge/Mojang).
```
gradle wrapper --gradle-version 8.8
./gradlew build          # jar em build/libs/
./gradlew runClient      # testar
```
Teste rapido: `/solsupremo grant`, depois `/solsupremo set 95` e veja o tier Zenite no HUD.

## Notas
- Sons usam eventos do Minecraft como provisorios (trocaveis por .ogg proprios via sounds.json).
- Independente do mod base. Para integrar ao menu de Quirks, coloque o jar do mod base em `libs/` (ver build.gradle).
- Texturas geradas por `tools/gen_assets.py`.
- **Nao foi compilado ainda** (ambiente sem acesso ao Forge): so a sintaxe foi verificada.
