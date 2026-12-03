<div align="center">

# 🌑 O Mundo Escuro

**Jogo 3D de Computação Gráfica — Parte 1**

Um ogro perdido na escuridão segue orbes de luz até um portal triangular.<br>
Ao atravessá-lo, ganha cor, textura e um mundo inteiro para explorar.

![Java](https://img.shields.io/badge/Java-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![OpenGL](https://img.shields.io/badge/OpenGL_3.3-5586A4?style=for-the-badge&logo=opengl&logoColor=white)
![LWJGL](https://img.shields.io/badge/LWJGL_3-1E1E1E?style=for-the-badge)
![GLSL](https://img.shields.io/badge/GLSL-shaders-7B42BC?style=for-the-badge)
![Maven](https://img.shields.io/badge/Maven-C71A36?style=for-the-badge&logo=apachemaven&logoColor=white)

</div>

---

## 📑 Sumário

- [Como rodar](#-como-rodar)
- [Controles](#-controles)
- [As fases do jogo](#-as-fases-do-jogo)
- [O mundo novo](#-o-mundo-novo)
- [Organização do código](#-organização-do-código)
- [Animação MD2](#-animação-md2)
- [Iluminação de Phong](#-iluminação-de-phong)
- [Os shaders](#-os-shaders)
- [Relação com o trabalho MD2 + shaders](#-relação-com-o-trabalho-md2--shaders)

---

## 🚀 Como rodar

1. Abra a pasta como **projeto Maven**
   - **IntelliJ:** *Open* → `pom.xml`
   - **Eclipse:** *Import* → *Existing Maven Project*
2. Rode a classe **`main.Main`**.
3. A pasta de trabalho precisa ser a **raiz do projeto**, porque os caminhos são relativos (`./shaders/...` e `./res/ogro/...`).

> [!NOTE]
> O `pom.xml` vem configurado com `natives-windows`.
> No **Linux**, troque por `natives-linux`. No **Mac**, troque por `natives-macos`.

> [!TIP]
> **Quer outro personagem?** Basta mudar as 4 constantes no topo de `jogo/Jogo.java`:
> `ARQUIVO_MD2`, `ARQUIVO_TEXTURA`, `ALTURA` e `ANIM_FINAL`.

---

## 🎮 Controles

| Tecla | Ação |
|:---:|---|
| <kbd>W</kbd> <kbd>S</kbd> ou <kbd>↑</kbd> <kbd>↓</kbd> | Andar para frente / para trás |
| <kbd>A</kbd> <kbd>D</kbd> | Girar |
| <kbd>Shift</kbd> | Correr |
| <kbd>Enter</kbd> | Entrar no triângulo |
| <kbd>Esc</kbd> | Sair |

---

## 🎬 As fases do jogo

```mermaid
flowchart LR
    A["🌑 <b>ESCURO</b><br/>tela preta<br/>ogro sem textura<br/>segue as orbes de luz"]
    B["🔺 <b>ENTRANDO</b><br/>o ogro entra<br/>o triângulo se abre<br/>a tela fica branca"]
    C["🌄 <b>MUNDO NOVO</b><br/>céu, grama e sol<br/>a textura surge dos pés à cabeça<br/>e ele acena"]
    A -- "perto do triângulo + ENTER" --> B
    B -- "2,4 s" --> C
```

---

## 🌄 O mundo novo

### ⛰️ Morros

A altura do chão é uma **soma de senos** (`jogo/Terreno.java`), e a **mesma fórmula** está no `cenaVertex.txt`:

- **No shader:** cada vértice de uma grade de **400 × 400 m** (1 vértice a cada 2 m) é levantado, e a normal é calculada pela diferença de altura dos vizinhos.
- **No Java:** a fórmula posiciona o ogro, a câmera e os objetos em cima do morro.
- Em volta do triângulo o chão é plano, formando uma **clareira**.

### 🌲 Cenário gótico

Pinheiros, árvores, arbustos e pedras são todos **gerados no código** (`modelo/Formas.java`), em estilo *low poly* (cor por vértice, normal por face).

- **Árvores góticas:** tronco torto, galhos finos com a ponta caída e copa volumosa feita de várias "bolas" irregulares.
- **Paleta:** cada bola de folhas mistura duas cores entre roxo escuro, roxo, verde escuro, verde e preto. Os pinheiros têm cones em degradê.
- **Variedade:** 3 formatos de árvore, sorteados para cada uma.

### 🗺️ Mapa infinito por chunks

O mundo é dividido em quadrados de **24 × 24 m** (`jogo/Mundo.java`):

- Quando o ogro se aproxima de um quadrado novo, o conteúdo dele é **sorteado na hora**.
- A **semente** do sorteio é a posição do quadrado, então o mesmo lugar sempre gera as mesmas árvores.
- Quadrados já criados ficam **guardados**: moeda pega continua pega e pedra empurrada fica onde você deixou.

### 🪙 Moedas

Giram, flutuam e têm **brilho próprio** no shader (`emissivo`). Encostou, pegou. O contador fica no canto superior da tela (`render/Hud.java`).

### 💥 Colisão

Feita com círculos no chão (`Mundo.resolveColisao`):

| Objeto | Comportamento |
|---|---|
| 🌳 Árvores e pedras grandes | Bloqueiam; o ogro desliza em volta |
| 🪨 Pedras soltas (as mais claras) | São **empurradas** e rolam. Se baterem em algo, travam e viram obstáculo |
| 🌿 Arbustos e 🪙 moedas | Dá para passar por dentro |

---

## 🗂️ Organização do código

```text
src/main/java/
├── main/        Main             ponto de entrada + loop (atualiza → desenha → troca buffers)
├── janela/      Janela           janela GLFW + contexto OpenGL
├── entrada/     Teclado          quais teclas estão apertadas
│
├── jogo/        LÓGICA (não desenha nada)
│   ├── Jogo           fases e regras
│   ├── Personagem     posição, movimento e animação atual
│   ├── Mundo          chunks, colisão e empurrar pedras
│   ├── Objeto         uma árvore, arbusto, pedra ou moeda
│   ├── Terreno        altura dos morros
│   ├── RastroDeLuz    as orbes do caminho
│   └── Portal         o triângulo (aceso? aberto?)
│
├── modelo/      DADOS 3D
│   ├── ModeloMD2      lê o .md2 + textura e guarda TODOS os frames na GPU
│   ├── AnimacaoMD2    calcula frameA, frameB e interp
│   ├── Formas         árvores, arbustos, pedras e moeda feitos no código
│   └── Malha          chão, grade dos morros, quadrado e triângulo (VAO/VBO)
│
├── render/      DESENHO
│   ├── Renderizador   ordem de desenho: cena → brilhos → HUD
│   ├── Camera         3ª pessoa (view + projection)
│   ├── Iluminacao     luzes de cada frame
│   └── Hud            textos e tela branca
│
├── shaders/     ShaderProgram (da aula) + Shader (uniforms)
└── util/        Mat4 (matrizes à mão), TextureLoader (da aula), TextoHUD (texto → textura)

shaders/         cena*, brilho*, portal*, hud*   (vertex + fragment de cada um)
res/ogro/        ogro.md2 + ogro.jpg
```

---

## 🧌 Animação MD2

O personagem é o **ogro** (`ogro.md2` + `ogro.jpg`), animado por **keyframes interpolados no vertex shader**.

1. **O que o MD2 guarda:** a malha inteira em cada um dos **199 frames**, com vértices comprimidos em 1 byte por eixo:
   `real = byte × escala + translação`
2. **Na GPU:** o `ModeloMD2` coloca todos os frames em **um único VBO**, um atrás do outro.
3. **Qual frame mostrar:** o `AnimacaoMD2` calcula a posição na animação.
   *Exemplo:* `run` vai do frame 40 ao 45 a 12 fps. Num instante qualquer pode estar no frame 42 com `interp = 0,5`, ou seja, na metade do caminho entre o 42 e o 43.
4. **Desenho:** `glVertexAttribPointer` aponta os atributos **0 e 2** (posição e normal) para o **frame A** e os atributos **4 e 5** para o **frame B**.
5. **No vertex shader:** `p = mix(A, B, interp)`, que é o mesmo que `A + (B − A) × interp`.

### Animações usadas

| Animação | Quando |
|---|---|
| `stand` | Parado |
| `run` | Andando |
| `wavealt` | Acena (braços para cima) ao ganhar a forma completa |

<details>
<summary>Outras animações disponíveis no ogro</summary>

| Animação | Frames |
|---|---|
| `attack` | 46–53 |
| `jump` | 66–71 |
| `flip` | 72–83 |
| `salute_alt` | 84–94 |
| `bumflop` | 95–111 |
| `sniffsniff` | 123–134 |
| `cstand` | 135–153 |
| `cwalk` | 154–159 |
| `deatha` | 178–183 |

</details>

### Detalhes de conversão

- **Eixos:** o Quake usa **Z para cima**; na leitura os eixos são trocados para **Y para cima**.
- **Ordem dos vértices:** os triângulos do MD2 estão no **sentido horário** e são invertidos para o padrão do OpenGL.
- **Normais:** calculadas por **produto vetorial** em cada frame.

---

## 💡 Iluminação de Phong

No `cenaFragment.txt`, cada pixel soma três termos:

```text
cor = corSuperficie × (AMBIENTE + DIFUSA) + ESPECULAR

AMBIENTE  = luzAmbiente                        → vem de todo lado
DIFUSA    = Σ corLuz × max(N·L, 0)             → o lado virado para a luz fica claro
ESPECULAR = Σ corLuz × ks × max(R·V, 0)ⁿ       → brilho refletido para a câmera
```

| Símbolo | Significado |
|:---:|---|
| `N` | normal da superfície |
| `L` | direção até a luz |
| `V` | direção até a câmera |
| `R` | `reflect(-L, N)` |

**Luzes da cena**

- ☀️ **Sol:** luz direcional
- ✨ **Orbes, triângulo e aura do ogro:** luzes pontuais, com atenuação pela distância

**Materiais** (`forcaEspecular` = ks, `expoente` = n)

| Material | ks | n |
|---|:---:|:---:|
| Chão | 0,06 | 8 |
| Ogro | 0,35 | 20 |
| Folhas e pedras | 0,15 | 12 |
| Moeda (metal) | 1,2 | 40 |

---

## 🎨 Os shaders

| Shader | O que faz |
|---|---|
| **cena** (ogro + chão) | **Vertex:** interpola os 2 keyframes.<br>**Fragment:** soma as luzes pontuais (cada orbe é uma luz). Na forma incompleta, o ogro é cinza com contorno brilhante (`1 − dot(N, V)`); na forma completa, aparece a textura. O uniform `revelacao` sobe uma linha de luz dos pés à cabeça. |
| **brilho** (orbes) | Billboard sempre virado para a câmera. O brilho vem de `exp(−r²)`, com *blending* aditivo. |
| **portal** (triângulo) | Usa **coordenadas baricêntricas** para achar a borda e anima ondas com `tempo`. |
| **hud** | Retângulos direto na tela, para os textos e a tela branca. |

> **Convenção:** `gl_Position = projection * view * model * vec4(pos, 1)`, com matrizes em **coluna-maior** (padrão do OpenGL).

---

## 🔗 Relação com o trabalho MD2 + shaders

Usa a mesma técnica do `md2_shaders` (`Md2ShaderRenderer` + `md2_vertex.txt`): todos os frames num VBO, dois `glVertexAttribPointer` com deslocamento e `mix()` no shader.

**O que mudou:**

- cada vértice agora também tem **normal**, para a iluminação;
- a troca de eixo Z → Y é feita **na leitura** do arquivo, em vez de uma rotação na matriz *model*.
