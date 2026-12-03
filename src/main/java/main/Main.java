package main;

import static org.lwjgl.glfw.GLFW.glfwGetTime;

import entrada.Teclado;
import janela.Janela;
import jogo.Jogo;
import render.Renderizador;

/**
 * Ponto de entrada. Monta as peças e roda o loop (o mesmo esquema das aulas):
 *
 *     Jogo.atualiza(dt)  ->  Renderizador.desenha()  ->  troca os buffers
 *
 * Onde está cada coisa (organizado por função):
 *   janela/   Janela          janela GLFW + contexto OpenGL
 *   entrada/  Teclado         teclas apertadas
 *   jogo/     Jogo            fases, regras e arquivos do ogro
 *             Personagem      o ogro: posição, movimento, qual animação tocar
 *             Mundo           árvores, pedras e moedas (gerados por chunks), colisão
 *             Objeto          uma árvore/arbusto/pedra/moeda
 *             Terreno         altura dos morros
 *             RastroDeLuz     as orbes do caminho
 *             Portal          o triângulo
 *   modelo/   ModeloMD2       lê o .md2 e guarda todos os frames na GPU
 *             Formas          árvores, arbusto, pedras e moeda feitos no código
 *             AnimacaoMD2     qual frame A/B e o interp de cada momento
 *             Malha           chão, quadrado e triângulo (VAO/VBO)
 *   render/   Renderizador    ordem de desenho
 *             Camera          câmera em 3ª pessoa (view + projection)
 *             Iluminacao      luzes de cada frame
 *             Hud             tela branca + contador de moedas
 *             Ceu             imagem do céu no mundo novo
 *   shaders/  ShaderProgram   (da aula) + Shader (uniforms)
 *   util/     Mat4            matrizes feitas à mão
 *             TextureLoader   (da aula) imagem -> textura
 *             TextoHUD        frase -> textura (contador)
 */
public class Main {
	public static void main(String[] args) {
		Teclado teclado = new Teclado();
		Janela janela = new Janela(1280, 720, "Mundo Escuro", teclado);
		Jogo jogo = new Jogo(teclado);
		Renderizador renderizador = new Renderizador();

		double ultimo = glfwGetTime();
		while (!janela.deveFechar()) {
			double agora = glfwGetTime();
			float dt = (float) Math.min(0.05, agora - ultimo); // deltaTime (limitado)
			ultimo = agora;

			jogo.atualiza(dt);
			renderizador.desenha(jogo, janela, dt);
			janela.trocaBuffers();
		}
		janela.destroi();
	}
}