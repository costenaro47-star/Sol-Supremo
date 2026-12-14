# Como obter o .jar e colocar no Minecraft

## Requisitos para jogar
- Minecraft Java **1.20.1** com **Forge 47.x** (o mesmo do QuirksUnchained).
- Opcional: QuirksUnchained V22 na mesma pasta `mods` (a addon funciona sozinha).

## Opcao A - GitHub gera o .jar (sem instalar nada)
**IMPORTANTE:** `build.gradle`, `settings.gradle`, `src/` e `.github/` precisam ficar na **raiz** do repositorio (nao dentro de uma subpasta). Se o `build.gradle` nao aparece direto na pagina inicial do repo, esta errado.
1. Crie um repositorio no GitHub (pode ser privado) e envie o conteudo desta pasta (inclui `.github/`).
2. Abra a aba **Actions** -> execucao "Build mod jar" -> espere ficar verde.
3. Em **Artifacts**, baixe `solsupremo-jar` (zip). Dentro esta `solsupremo-0.1.0.jar`.

## Opcao B - Compilar no seu PC
1. Instale o JDK 17 e o Gradle 8.8 (ou abra a pasta no IntelliJ/Eclipse).
2. Na pasta do projeto: `gradle build`
3. O jar fica em `build/libs/solsupremo-0.1.0.jar`.

## Instalar
1. Copie `solsupremo-0.1.0.jar` para `.minecraft/mods` (ou a pasta `mods` do seu servidor).
2. Abra o jogo com o perfil Forge 1.20.1.
3. Teste: `/solsupremo grant` (Quirk), `/give @s solsupremo:rhitta` (machado), `/solsupremo set 95` (sol no maximo).

## Rhitta
- Vincula ao primeiro jogador que o segurar na mao principal.
- Pode ser dropado e pego por qualquer um, mas so o portador consegue atacar com ele.
- OP: `/solsupremo rhitta unbind` (limpa o portador) e `/solsupremo rhitta bind <jogador>`.
