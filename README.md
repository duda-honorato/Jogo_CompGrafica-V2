# Jogo de Computação Gráfica — Parte 1: O Mundo Escuro

Java + LWJGL 3 (OpenGL 3.3) com **shaders GLSL**, no estilo dos projetos `Opengl06…09` da aula.
O personagem é o **ogro** (`ogro.md2` + `ogro.jpg`, do trabalho MD2 com shaders), animado por **keyframes interpolados no vertex shader**.

Para trocar de personagem, mude só as 4 constantes no topo de `jogo/Jogo.java` (`ARQUIVO_MD2`, `ARQUIVO_TEXTURA`, `ALTURA`, `ANIM_FINAL`).

## Como rodar
1. Abra a pasta como **projeto Maven**.
   - IntelliJ: *Open* → `pom.xml`.
   - Eclipse: *Import → Existing Maven Project*.
2. Rode **`main.Main`**.
3. A pasta de trabalho tem que ser a **raiz do projeto**, porque os caminhos são relativos (`./shaders/...` e `./res/ogro/...`).
4. O `pom.xml` está com `natives-windows`. Em Linux, troque por `natives-linux`; em Mac, por `natives-macos`.

**Controles:**
- `W/S` ou setas: andar
- `A/D`: girar
- `Shift`: correr
- `Enter`: entrar no triângulo
- `Esc`: sair

## As fases
```
 ESCURO ──(perto do triângulo + ENTER)──► ENTRANDO ──(2,4 s)──► MUNDO_NOVO
 tela preta, ogro sem textura            ele entra, triângulo    céu, grama e sol; a textura
 segue as orbes de luz                   abre, tela fica branca  aparece dos pés à cabeça e ele acena
```

## Mundo novo: morros, cenário, moedas e colisão
- **Morros:** a altura do chão é uma soma de senos (`jogo/Terreno.java`). A **mesma fórmula** está no `cenaVertex.txt`.
  - O shader levanta cada vértice de uma grade de 400 × 400 m (1 vértice a cada 2 m) e calcula a normal pela diferença de altura dos lados.
  - O Java usa a fórmula para pôr o ogro, a câmera e os objetos em cima do morro.
  - Em volta do triângulo o chão é plano (clareira).
- **Cenário gótico:** pinheiros, árvores, arbustos e pedras são feitos **no código** (`modelo/Formas.java`).
  - **Árvores góticas:** tronco torto, galhos finos com a ponta caída e copa volumosa de várias "bolas" irregulares.
  - **Cores:** cada bola de folhas mistura duas cores da paleta (roxo escuro, roxo, verde escuro, verde, preto). Os pinheiros têm cones em degradê.
  - **Variedade:** são 3 formatos de árvore, sorteados por árvore.
  - **Normais:** cor por vértice e normal por face (estilo low poly).
- **Mapa que vai carregando:** o mundo é dividido em quadrados de 24 × 24 m (`jogo/Mundo.java`).
  - Quando o ogro chega perto de um quadrado novo, ele é sorteado na hora.
  - A semente do sorteio é a posição do quadrado, então o mesmo lugar sempre gera as mesmas árvores.
  - Os quadrados já criados ficam guardados: moeda pega continua pega e pedra empurrada fica onde você deixou.
- **Moedas:** giram e flutuam (brilho próprio no shader com `emissivo`). Encostou, pegou. O contador fica no canto de cima (`render/Hud.java`).
- **Colisão** (círculos no chão, `Mundo.resolveColisao`):
  - **árvores e pedras grandes:** não dá para atravessar, o ogro desliza em volta;
  - **pedras soltas** (as mais claras): o ogro **empurra**. Elas rolam e, se baterem em outra coisa, travam e viram obstáculo;
  - **arbustos e moedas:** dá para passar por dentro.

## Organização (por função)
```
src/main/java/
├── main/      Main            ponto de entrada + loop (atualiza -> desenha -> troca buffers)
├── janela/    Janela          janela GLFW + contexto OpenGL
├── entrada/   Teclado         quais teclas estão apertadas
├── jogo/      (LÓGICA — não desenha nada)
│   ├── Jogo           fases e regras
│   ├── Personagem     posição, movimento e qual animação tocar
│   ├── Mundo          chunks com árvores/pedras/moedas, colisão e empurrar
│   ├── Objeto         uma árvore, arbusto, pedra ou moeda
│   ├── Terreno        altura dos morros
│   ├── RastroDeLuz    as orbes do caminho
│   └── Portal         o triângulo (aceso? aberto?)
├── modelo/    (DADOS 3D)
│   ├── ModeloMD2      lê o .md2 + textura e guarda TODOS os frames na GPU
│   ├── AnimacaoMD2    calcula frameA, frameB e interp
│   ├── Formas         árvores, arbusto, pedras e moeda feitos no código
│   └── Malha          chão, grade dos morros, quadrado e triângulo (VAO/VBO)
├── render/    (DESENHO)
│   ├── Renderizador   ordem de desenho: cena -> brilhos -> HUD
│   ├── Camera         3ª pessoa (view + projection)
│   ├── Iluminacao     luzes de cada frame
│   └── Hud            textos e tela branca
├── shaders/   ShaderProgram (da aula) + Shader (uniforms)
└── util/      Mat4 (matrizes à mão), TextureLoader (da aula), TextoHUD (texto -> textura), TextoHUD

shaders/   cena*, brilho*, portal*, hud*   (vertex + fragment de cada um)
res/ogro/  ogro.md2 + ogro.jpg
```

## Como funciona a animação MD2
1. **O que o MD2 guarda:** a malha inteira em cada um dos 199 frames. Os vértices são comprimidos em 1 byte por eixo: `real = byte * escala + translação`.
2. **Na GPU:** o `ModeloMD2` coloca todos os frames num **único VBO**, um atrás do outro.
3. **Qual frame mostrar:** o `AnimacaoMD2` calcula a posição na animação. Por exemplo, `run` vai do frame 40 ao 45, a 12 fps. Num instante qualquer, ela pode estar no frame 42 com `interp = 0,5`, ou seja, na metade do caminho entre o 42 e o 43.
4. **Desenho:** `glVertexAttribPointer` aponta os atributos **0 e 2** (posição e normal) para o **frame A** e os atributos **4 e 5** para o **frame B**.
5. **No vertex shader:** `p = mix(A, B, interp)`, que é o mesmo que `A + (B - A) * interp`.

Animações usadas:
- `stand`: parada
- `run`: andando
- `wavealt`: acena (braços para cima) quando ganha a forma completa

Outras animações do ogro: `attack` 46-53, `jump` 66-71, `flip` 72-83, `salute_alt` 84-94, `bumflop` 95-111, `sniffsniff` 123-134, `cstand` 135-153, `cwalk` 154-159, `deatha` 178-183, entre outras.

**Detalhes de conversão:**
- **Eixos:** o Quake usa **Z para cima**. Na leitura, os eixos são trocados para **Y para cima**.
- **Ordem dos vértices:** os triângulos do MD2 estão no **sentido horário**. A ordem é invertida para o padrão do OpenGL.
- **Normais:** são calculadas pelo produto vetorial em cada frame.

## Iluminação de Phong (usa as normais)
No `cenaFragment.txt`, cada pixel soma três termos:
```
cor = corSuperficie * (AMBIENTE + DIFUSA) + ESPECULAR
AMBIENTE  = luzAmbiente                        (vem de todo lado)
DIFUSA    = Σ corLuz * max(N·L, 0)             (lado virado para a luz fica claro)
ESPECULAR = Σ corLuz * ks * max(R·V, 0)^n      (brilho refletido para a câmera)
```
- `N` = normal, `L` = direção até a luz, `V` = direção até a câmera, `R = reflect(-L, N)`.
- Luzes usadas:
  - o **sol** (direcional);
  - as **orbes**, o **triângulo** e a luz em volta do ogro (pontuais, com atenuação pela distância).
- Cada coisa tem o seu material (`forcaEspecular` = ks e `expoente` = n):

| Material | ks | n |
|---|---|---|
| chão | 0,06 | 8 |
| ogro | 0,35 | 20 |
| folhas e pedras | 0,15 | 12 |
| moeda (metal) | 1,2 | 40 |

## Os shaders
- **cena** (ogro + chão)
  - **Vertex:** interpola os 2 keyframes.
  - **Fragment:** soma as **luzes pontuais**; cada orbe é uma luz.
  - **Forma incompleta:** cinza com contorno brilhante (`1 - dot(N, V)`).
  - **Forma completa:** a textura.
  - `revelacao` sobe uma linha de luz dos pés à cabeça.
- **brilho** (orbes): billboard virado para a câmera. O brilho vem de `exp(-r²)`, com blending aditivo.
- **portal** (triângulo): usa a **coordenada baricêntrica** para achar a borda e animar as ondas com `tempo`.
- **hud**: retângulos direto na tela, para os textos e a tela branca.

**Convenção:** `gl_Position = projection * view * model * vec4(pos, 1)`, com matrizes em coluna-maior (o padrão do OpenGL).

## Relação com o trabalho MD2 + shaders
É a mesma técnica do `md2_shaders` (Md2ShaderRenderer + md2_vertex.txt): todos os frames num VBO, dois `glVertexAttribPointer` com deslocamento e `mix()` no shader. As diferenças:
- aqui cada vértice também tem **normal** (para as luzes);
- o eixo Z→Y é convertido na leitura em vez de usar uma rotação na matriz model.
#   J o g o _ C o m p G r a f i c a - V 2  
 