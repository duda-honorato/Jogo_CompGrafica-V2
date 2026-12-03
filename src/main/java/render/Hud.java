package render;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL13.*;

import java.awt.Color;

import janela.Janela;
import jogo.Jogo;
import modelo.Malha;
import shaders.Shader;
import util.TextoHUD;

/**
 * Desenhado "por cima" da tela, sem câmera:
 *   - contador de moedas (canto de cima, só no mundo novo)
 *   - tela branca da transição
 */
public class Hud {
	Shader shader;
	Malha quad;

	TextoHUD txtMoedas;      // textura com "Moedas: N"
	int moedasNoTexto = -1;  // número que está desenhado na textura atual

	public Hud(Malha quad) {
		this.quad = quad;
		shader = new Shader("./shaders/hudVertex.txt", "./shaders/hudFragment.txt");
	}

	public void desenha(Jogo jogo, Janela janela) {
		glDisable(GL_DEPTH_TEST);
		glEnable(GL_BLEND);
		glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);   // transparência normal
		shader.start();
		shader.setInt("tex", 0);

		// ---------- contador de moedas ----------
		if (jogo.mundoNovo()) {
			int n = jogo.mundo.moedasPegas;
			if (n != moedasNoTexto) {            // só refaz a textura quando o número muda
				if (txtMoedas != null) glDeleteTextures(txtMoedas.textura);
				txtMoedas = new TextoHUD("Moedas: " + n, 34, new Color(255, 215, 90));
				moedasNoTexto = n;
			}
			// canto superior esquerdo (20 px de margem)
			float w = 2f * txtMoedas.largura / janela.largura;
			float h = 2f * txtMoedas.altura / janela.altura;
			float cx = -1 + w / 2 + 40f / janela.largura;
			float cy = 1 - h / 2 - 40f / janela.altura;
			float alpha = Jogo.clamp((jogo.tempoEstado - 2.0f) / 1.0f);   // aparece depois do flash

			glActiveTexture(GL_TEXTURE0);
			glBindTexture(GL_TEXTURE_2D, txtMoedas.textura);
			shader.setInt("temTextura", 1);
			shader.setVec3("corHud", 1, 1, 1);
			shader.setFloat("alpha", alpha);
			shader.setVec2("centro", cx, cy);
			shader.setVec2("tamanho", w, h);
			quad.desenha();
		}

		// ---------- tela branca da transição ----------
		if (jogo.flash > 0.001f) {
			shader.setInt("temTextura", 0);
			shader.setVec3("corHud", 1, 1, 1);
			shader.setFloat("alpha", jogo.flash);
			shader.setVec2("centro", 0, 0);
			shader.setVec2("tamanho", 2, 2);
			quad.desenha();
		}

		shader.stop();
		glDisable(GL_BLEND);
		glEnable(GL_DEPTH_TEST);
	}
}
