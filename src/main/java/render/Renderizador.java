package render;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL13.*;

import janela.Janela;
import jogo.Jogo;
import jogo.Personagem;
import jogo.Portal;
import jogo.RastroDeLuz;
import modelo.Malha;
import shaders.Shader;
import util.Mat4;
import util.TextureLoader;

/**
 * A ORDEM de desenho de cada frame:
 *   0) céu          (só no mundo novo)     shader "ceu"
 *   1) cena opaca   (chão/morros + ogro + árvores, pedras, moedas)  shader "cena"
 *   2) brilhos      (triângulo + orbes)    shaders "portal" e "brilho", blending aditivo
 *   3) HUD          (tela branca + contador de moedas)              shader "hud"
 */
public class Renderizador {
	Shader shaderCena, shaderBrilho, shaderPortal;
	Malha chao, morros, quad, triangulo;
	Cenario cenario;

	public Camera camera = new Camera();
	Iluminacao iluminacao = new Iluminacao();
	Hud hud;
	Ceu ceu;
	int texturaGrama;

	public Renderizador() {
		shaderCena   = new Shader("./shaders/cenaVertex.txt",   "./shaders/cenaFragment.txt");
		shaderBrilho = new Shader("./shaders/brilhoVertex.txt", "./shaders/brilhoFragment.txt");
		shaderPortal = new Shader("./shaders/portalVertex.txt", "./shaders/portalFragment.txt");

		chao = Malha.criaChao(1000);          // mundo escuro: plano
		morros = Malha.criaGrade(400, 2);     // mundo novo: 400 x 400 m, 1 vértice a cada 2 m
		cenario = new Cenario();
		quad = Malha.criaQuad();
		triangulo = Malha.criaTriangulo();
		hud = new Hud(quad);
		ceu = new Ceu(quad);
		texturaGrama = TextureLoader.loadTexture_from_image("./res/grama/grama.jpg", true); // true = repetir
	}

	public void desenha(Jogo jogo, Janela janela, float dt) {
		camera.atualiza(jogo, dt);

		glClearColor(0, 0, 0, 1);   // mundo escuro: tudo preto
		glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
		glEnable(GL_DEPTH_TEST);
		glDisable(GL_CULL_FACE);
		glDisable(GL_BLEND);

		Mat4 projection = camera.projection(janela.largura, janela.altura);
		Mat4 view = camera.view(jogo.personagem);

		if (jogo.mundoNovo()) ceu.desenha(view, janela.largura / (float) janela.altura);
		desenhaCena(jogo, view, projection);
		desenhaBrilhos(jogo, view, projection);
		hud.desenha(jogo, janela);
	}

	// ------------------------------------------------------------------
	// 1) chão + ogro
	// ------------------------------------------------------------------
	void desenhaCena(Jogo jogo, Mat4 view, Mat4 projection) {
		shaderCena.start();
		shaderCena.setMat4("projection", projection);
		shaderCena.setMat4("view", view);
		shaderCena.setInt("tex", 0);
		shaderCena.setVec3("camPos", camera.x, camera.y, camera.z);
		iluminacao.aplica(shaderCena, jogo);

		// chão (sem animação: interp = 0)
		// "Mapa infinito": o chão é desenhado sempre centrado no ogro. Como a grama
		// e a altura dos morros usam a posição do MUNDO, nada escorrega; a borda
		// fica longe, escondida pela névoa.
		shaderCena.setFloat("interp", 0);
		shaderCena.setInt("ehChao", 1);
		shaderCena.setInt("usaCorVertice", 0);
		shaderCena.setVec3("emissivo", 0, 0, 0);
		// Phong do chão: quase fosco (grama e pedra não brilham muito)
		shaderCena.setFloat("forcaEspecular", 0.06f);
		shaderCena.setFloat("expoente", 8);
		if (jogo.mundoNovo()) {
			// grade "encaixada" de 2 em 2 m: os vértices não deslizam sobre o morro
			float gx = (float) Math.floor(jogo.personagem.x / 2) * 2;
			float gz = (float) Math.floor(jogo.personagem.z / 2) * 2;
			shaderCena.setMat4("model", Mat4.translacao(gx, 0, gz));
			shaderCena.setInt("terreno", 1);                            // levanta os morros
			// grama: 0.25 repetições por metro = 1 foto a cada 4 m
			glActiveTexture(GL_TEXTURE0);
			glBindTexture(GL_TEXTURE_2D, texturaGrama);
			shaderCena.setInt("temTextura", 1);
			shaderCena.setFloat("uvEscala", 0.25f);
			shaderCena.setVec3("corBase", 1, 1, 1);
			morros.desenha();
			shaderCena.setInt("terreno", 0);
		} else {
			shaderCena.setMat4("model", Mat4.translacao(jogo.personagem.x, 0, jogo.personagem.z));
			shaderCena.setInt("terreno", 0);
			shaderCena.setInt("temTextura", 0);                         // pedra escura (sem textura)
			shaderCena.setFloat("uvEscala", 1);
			shaderCena.setVec3("corBase", 0.45f, 0.45f, 0.52f);
			chao.desenha();
		}
		shaderCena.setFloat("uvEscala", 1);

		// ogro (MD2 animado)
		Personagem p = jogo.personagem;
		shaderCena.setMat4("model", p.matrizModel());
		shaderCena.setInt("ehChao", 0);
		shaderCena.setInt("temTextura", 1);
		shaderCena.setVec3("corBase", 1, 1, 1);
		shaderCena.setFloat("revelacao", jogo.revelacao);
		shaderCena.setFloat("alturaMin", p.y + p.modelo.alturaMin);
		shaderCena.setFloat("alturaMax", p.y + p.modelo.alturaMax);
		shaderCena.setFloat("interp", p.animacao.interp);     // mistura dos 2 keyframes
		shaderCena.setFloat("forcaEspecular", 0.35f);        // Phong do ogro: pele com um pouco de brilho
		shaderCena.setFloat("expoente", 20);
		glActiveTexture(GL_TEXTURE0);
		glBindTexture(GL_TEXTURE_2D, p.modelo.textura);
		p.modelo.desenha(p.animacao.frameA, p.animacao.frameB);

		// árvores, arbustos, pedras e moedas
		if (jogo.mundoNovo()) cenario.desenha(shaderCena, jogo);

		shaderCena.stop();
	}

	// ------------------------------------------------------------------
	// 2) coisas que brilham (somam cor na tela)
	// ------------------------------------------------------------------
	void desenhaBrilhos(Jogo jogo, Mat4 view, Mat4 projection) {
		glEnable(GL_BLEND);
		glBlendFunc(GL_ONE, GL_ONE);  // cor final = cor da tela + cor nova
		glDepthMask(false);           // brilho não "tampa" o que está atrás

		Portal portal = jogo.portal;
		if (portal.intensidade > 0.01f) {
			shaderPortal.start();
			shaderPortal.setMat4("projection", projection);
			shaderPortal.setMat4("view", view);
			Mat4 model = Mat4.translacao(portal.x, 0, portal.z);       // triângulo de altura 1
			model.mul(Mat4.escala(portal.altura, portal.altura, portal.altura)); // vira altura 7
			shaderPortal.setMat4("model", model);
			shaderPortal.setFloat("tempo", jogo.tempoTotal);
			shaderPortal.setFloat("intensidade", portal.intensidade);
			shaderPortal.setFloat("abertura", portal.abertura);
			triangulo.desenha();
			shaderPortal.stop();
		}

		if (!jogo.mundoNovo()) {
			shaderBrilho.start();
			shaderBrilho.setMat4("projection", projection);
			shaderBrilho.setMat4("view", view);
			shaderBrilho.setVec3("corBrilho", 1.0f, 0.75f, 0.35f);
			for (RastroDeLuz.Orbe o : jogo.rastro.orbes) {
				if (o.brilho < 0.01f) continue;
				shaderBrilho.setVec3("centro", o.x, o.y, o.z);
				shaderBrilho.setFloat("tamanho", 1.3f);
				shaderBrilho.setFloat("intensidade", o.brilho);
				quad.desenha();
			}
			shaderBrilho.stop();
		}

		glDepthMask(true);
		glDisable(GL_BLEND);
	}
}